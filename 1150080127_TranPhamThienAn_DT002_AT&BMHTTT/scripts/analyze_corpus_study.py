#!/usr/bin/env python3
"""Separate JVM variability from paired file-bootstrap workload uncertainty."""
import argparse,csv,json,math,random,re,statistics as st
from collections import defaultdict
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('folder',type=Path);a=p.parse_args();folder=a.folder
meta=json.loads((folder/'verification.json').read_text());manifest=json.loads((folder/'corpora-manifest.json').read_text())

def load(pattern):
 rows=[]
 for file in sorted(folder.glob(pattern)):
  with file.open() as f:rows.extend(csv.DictReader(f))
 return rows

def save(name,records):
 with (folder/name).open('w') as f:
  w=csv.DictWriter(f,fieldnames=list(records[0]));w.writeheader();w.writerows(records)

primitive=load('primitive-jvm*.csv');packages=load('package-jvm*.csv')
assert len(primitive)==meta['expected_primitive_rows'] and len(packages)==meta['expected_package_rows']
assert all(r['Correct']=='true' for r in primitive+packages)
for rows in [primitive,packages]:
 keys=[tuple(r[k] for k in ['Process','Corpus','File','Algorithm','Run']+(['GZIP','PSS'] if 'GZIP' in r else [])) for r in rows]
 assert len(keys)==len(set(keys))
 expected={r['corpus']+'/'+r['name']:r['sha256'] for r in manifest['files']}
 assert all(r['Input_SHA256']==expected[r['Corpus']+'/'+r['File']] for r in rows)
save('primitive.csv',primitive);save('package.csv',packages)

def summarize(rows,scope,metric_names,variant_fields):
 # First average repeated operations for each fixed file in a JVM.
 files=defaultdict(list)
 for r in rows:files[tuple(r[k] for k in ['Process','Corpus','File','Algorithm']+variant_fields)].append(r)
 per_file=[]
 for key,samples in sorted(files.items()):
  rec=dict(zip(['Process','Corpus','File','Algorithm']+variant_fields,key));rec['Size_Bytes']=int(samples[0]['Size_Bytes']);rec['N']=len(samples)
  assert len(samples)==meta['repetitions']
  for m in metric_names:rec[m]=st.mean(float(r[m]) for r in samples)
  if scope=='package':rec['PackageSize_Bytes']=st.mean(int(r['PackageSize_Bytes']) for r in samples)
  per_file.append(rec)
 save(scope+'-file-means.csv',per_file)
 grouped=defaultdict(list)
 for r in per_file:grouped[tuple(r[k] for k in ['Corpus','Algorithm']+variant_fields)].append(r)
 summary=[]
 for key,samples in sorted(grouped.items()):
  rec=dict(zip(['Corpus','Algorithm']+variant_fields,key));rec['Files']=len({r['File'] for r in samples});rec['JVMs']=3
  by_process=defaultdict(list)
  for r in samples:by_process[r['Process']].append(r)
  assert len(by_process)==3
  rec['Payload_Bytes']=sum(r['Size_Bytes'] for r in next(iter(by_process.values())))
  for m in metric_names:
   # Per-JVM total for one pass through all retained files in the corpus.
   totals=[sum(r[m] for r in values) for values in by_process.values()]
   mean,sd=st.mean(totals),st.stdev(totals);half=4.302652729911275*sd/math.sqrt(3)
   rec[m+'_Total_Mean']=mean;rec[m+'_Total_SD_JVM']=sd;rec[m+'_Total_CI95_Low']=mean-half;rec[m+'_Total_CI95_High']=mean+half
  if scope=='primitive':
   rec['Encrypt_MiB_s']=rec['Payload_Bytes']/1048576/(rec['Encrypt_ms_Total_Mean']/1000)
   rec['Decrypt_MiB_s']=rec['Payload_Bytes']/1048576/(rec['Decrypt_ms_Total_Mean']/1000)
  else:rec['PackageSize_Total']=sum(r['PackageSize_Bytes'] for r in samples)/3
  summary.append(rec)
 save('summary-'+scope+'.csv',summary)
 return per_file,summary
rawfiles,rawsummary=summarize(primitive,'primitive',['Encrypt_ms','Decrypt_ms','CPU_ms','Allocated_Bytes'],[])
pkgfiles,pkgsummary=summarize(packages,'package',['Pack_ms','Sign_ms','Verify_ms','Unpack_ms','Send_ms','Receive_ms','CPU_ms','Allocated_Bytes'],['GZIP','PSS'])
# Paired bootstrap resamples real file identities, retaining AES/ChaCha pairs; not 5 repeats as independent files.
paired=[]
for corpus in ['Canterbury','Calgary','Large']:
 names=sorted({r['File'] for r in rawfiles if r['Corpus']==corpus})
 times={}
 for algorithm in meta['algorithms']:
  times[algorithm]=[st.mean(r['Encrypt_ms'] for r in rawfiles if r['Corpus']==corpus and r['File']==name and r['Algorithm']==algorithm) for name in names]
 aes,chacha=times['AES_GCM'],times['CHACHA20_POLY1305'];rng=random.Random(42)
 boot=[]
 for _ in range(2000):
  indices=[rng.randrange(len(names)) for _ in names]
  boot.append(sum(aes[i] for i in indices)/sum(chacha[i] for i in indices))
 boot.sort();ratio=sum(aes)/sum(chacha)
 paired.append({'Corpus':corpus,'Paired_Files':len(names),'Bootstrap_Replicates':2000,'Bootstrap_Seed':42,'AES_over_ChaCha_Encrypt_Time':ratio,
  'CI95_Low':boot[49],'CI95_High':boot[1949],'Interpretation':'Above 1: ChaCha faster; below 1: AES faster. File-resampling workload CI, not a cross-machine guarantee.'})
save('paired-bootstrap.csv',paired)
# Component ablation at fixed algorithm/corpus. Sum per-file means to one pass per JVM.
lookup={(r['Process'],r['Corpus'],r['File'],r['Algorithm'],r['GZIP'],r['PSS']):r for r in pkgfiles};ablation=[]
for corpus in ['Canterbury','Calgary','Large']:
 names=sorted({r['File'] for r in pkgfiles if r['Corpus']==corpus})
 for alg in meta['algorithms']:
  for factor,base,target in [('PSS_no_gzip',('false','false'),('false','true')),('GZIP_signed',('false','true'),('true','true'))]:
   r={'Corpus':corpus,'Algorithm':alg,'Factor':factor,'JVMs':3}
   for metric in ['Send_ms','Receive_ms','Allocated_Bytes']:
    differences=[]
    for proc in ['jvm1','jvm2','jvm3']:
     differences.append(sum(lookup[(proc,corpus,name,alg,*target)][metric]-lookup[(proc,corpus,name,alg,*base)][metric] for name in names))
    mean,sd=st.mean(differences),st.stdev(differences);half=4.302652729911275*sd/math.sqrt(3)
    r[metric+'_Delta_Total']=mean;r[metric+'_CI95_Low']=mean-half;r[metric+'_CI95_High']=mean+half
   ablation.append(r)
save('ablation.csv',ablation)
with (folder/'security.csv').open() as f:security=list(csv.DictReader(f))
assert security and all(r['Pass']=='true' for r in security)
resources=[]
for file in sorted(folder.glob('benchmark-jvm*.log')):
 match=re.search(r'(\d+)\s+maximum resident set size',file.read_text())
 resources.append({'Process':file.stem.replace('benchmark-',''),'Peak_RSS_Bytes':int(match.group(1)) if match else -1,'Scope':'Whole JVM including startup and warmup; not per-mode retained memory'})
save('resources.csv',resources)
# Native PPT charts use these same data tables; PNGs are convenient evidence previews.
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
plt.rcParams.update({'font.family':'DejaVu Sans','axes.spines.top':False,'axes.spines.right':False,'font.size':10})
charts=folder/'charts';charts.mkdir(exist_ok=True)
corpora=['Canterbury','Calgary','Large'];colors=['#333333','#999999']
fig,ax=plt.subplots(figsize=(9,4))
for j,alg in enumerate(meta['algorithms']):
 vals=[next(r for r in rawsummary if r['Corpus']==c and r['Algorithm']==alg)['Encrypt_MiB_s'] for c in corpora]
 ax.bar([i+(j-.5)*.32 for i in range(3)],vals,.32,label=alg,color=colors[j])
ax.set_xticks(range(3),corpora);ax.set_ylabel('Payload MiB/s');ax.set_title('Raw AEAD throughput: complete corpus bytes / total encryption time');ax.legend();fig.tight_layout();fig.savefig(charts/'aead-throughput.png',dpi=170);plt.close(fig)
fig,ax=plt.subplots(figsize=(9,4))
for alg,color in zip(meta['algorithms'],colors):
 pairs=[]
 for file_id in sorted({(r['Corpus'],r['File']) for r in rawfiles}):
  matches=[r for r in rawfiles if (r['Corpus'],r['File'])==file_id and r['Algorithm']==alg]
  pairs.append((matches[0]['Size_Bytes']/1024,st.mean(r['Encrypt_ms'] for r in matches)))
 ax.scatter([p[0] for p in pairs],[p[1] for p in pairs],label=alg,color=color,s=22)
ax.set_xscale('log');ax.set_yscale('log');ax.set_xlabel('Original file size (KiB)');ax.set_ylabel('Encryption time (ms)');ax.set_title('31 unchanged public files; mean of 3 JVMs per point');ax.legend();fig.tight_layout();fig.savefig(charts/'file-size-latency.png',dpi=170);plt.close(fig)
fig,ax=plt.subplots(figsize=(9,4))
before=[c['published_member_count'] for c in manifest['corpora']];after=[sum(r['corpus']==c for r in manifest['files']) for c in corpora]
ax.bar([i-.17 for i in range(3)],before,.34,label='Downloaded files',color='#333333');ax.bar([i+.17 for i in range(3)],after,.34,label='After global SHA-256 dedup',color='#aaaaaa');ax.set_xticks(range(3),corpora);ax.set_ylabel('Files');ax.legend();fig.tight_layout();fig.savefig(charts/'data-quality.png',dpi=170);plt.close(fig)
result={'primitive_observations':len(primitive),'package_observations':len(packages),'correct_roundtrips':len(primitive)+len(packages),'security_cases':len(security),'security_expected_outcomes':len(security),
 'public_files_before':manifest['quality']['before_count'],'public_files_after':manifest['quality']['after_count'],'removed_duplicate':manifest['quality']['global_duplicates_removed'],
 'ci_jvm':'t interval of three per-JVM whole-corpus totals, df=2, exploratory',
 'ci_bootstrap':'paired resampling of file identities (2000 draws, seed42), not independence of timing repeats',
 'scope':'No hardware equivalence to the papers, no predictive model, no SOTA superiority claim'}
(folder/'analysis.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
print(json.dumps(result,ensure_ascii=False,indent=2))
