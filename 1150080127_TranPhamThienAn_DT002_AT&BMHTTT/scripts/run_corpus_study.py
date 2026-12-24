#!/usr/bin/env python3
"""Reproduce the real-corpus study in three independent, sequential JVMs."""
import argparse
from datetime import datetime,timezone
import hashlib,json,os,platform,shutil,subprocess,sys
from pathlib import Path
import xml.etree.ElementTree as E
ROOT=Path(__file__).resolve().parents[1]
p=argparse.ArgumentParser();p.add_argument('--output',type=Path);p.add_argument('--repetitions',type=int,default=5);p.add_argument('--browser',action='store_true');a=p.parse_args()
if a.repetitions<3:p.error('At least three repetitions')
out=(a.output or ROOT/'artifacts'/('corpus-'+datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%SZ'))).resolve()
if out.exists() and any(out.iterdir()):p.error('Use a new output folder, preserving previous observations')
out.mkdir(parents=True,exist_ok=True)
env=os.environ.copy()
if sys.platform=='darwin':
 env['JAVA_HOME']=subprocess.check_output(['/usr/libexec/java_home','-v','21'],text=True).strip();env['PATH']=str(Path(env['JAVA_HOME'])/'bin')+os.pathsep+env['PATH']
def run(command,name):
 print('Running '+name,flush=True)
 with (out/name).open('w') as f:subprocess.run(command,cwd=ROOT,env=env,stdout=f,stderr=subprocess.STDOUT,check=True)
run([sys.executable,'scripts/prepare_real_corpora.py'],'corpus-preparation.log')
run([sys.executable,'scripts/verify_data.py'],'nist-integrity.log')
run(['mvn','clean','test','dependency:build-classpath','-Dmdep.outputFile=target/final-classpath.txt'],'junit.log')
(out/'junit').mkdir();counts={k:0 for k in ['tests','failures','errors','skipped']}
for file in (ROOT/'target/surefire-reports').glob('TEST-*.xml'):
 r=E.parse(file).getroot()
 for k in counts:counts[k]+=int(r.get(k,0))
 shutil.copy2(file,out/'junit'/file.name)
assert not counts['failures'] and not counts['errors']
command=[sys.executable,'scripts/check_final.py','--output',str(out/'http-verification.json')]
if a.browser:command+=['--screenshots',str(out/'screenshots')]
run(command,'http-verification.log')
shutil.copy2(ROOT/'data/corpora.lock.json',out/'corpora-manifest.json')
cp=str(ROOT/'target/classes')+os.pathsep+(ROOT/'target/final-classpath.txt').read_text().strip()
for i,seed in enumerate([11,22,33],1):
 proc='jvm'+str(i)
 command=['java','-Xms128m','-Xmx1024m','-cp',cp,'vn.edu.atbm.mssv1150080127.experiment.CorpusBenchmark',str(ROOT/'.benchmark-data/inputs.tsv'),str(out),proc,str(seed),str(a.repetitions)]
 if sys.platform=='darwin':command=['/usr/bin/time','-l']+command
 run(command,'benchmark-'+proc+'.log')
run(['java','-cp',cp,'vn.edu.atbm.mssv1150080127.experiment.CorpusSecurity',str(ROOT/'.benchmark-data/inputs.tsv'),str(out/'security.csv')],'security.log')
for name,cmd in [('java',['java','-version']),('maven',['mvn','-version']),('openssl',['openssl','version'])]:run(cmd,'environment-'+name+'.txt')
manifest=json.loads((out/'corpora-manifest.json').read_text());n=len(manifest['files'])
meta={'created_utc':datetime.now(timezone.utc).isoformat(),'junit':counts,'jvms':3,'order_seeds':[11,22,33],'repetitions':a.repetitions,'corpus_files':n,
 'algorithms':['AES_GCM','CHACHA20_POLY1305'],'expected_primitive_rows':n*2*3*a.repetitions,'expected_package_rows':n*8*3*a.repetitions,
 'input_policy':'Same original files in every JVM/configuration; seeds change ordering only','scope':'Two raw AEADs and 2x2 GZIP/PSS package variants on three published file corpora',
 'host':platform.platform(),'browser_requested':a.browser,'limitations':['Single macOS host, not reproduction of STM32 hardware timings','Exploratory CI based on only 3 JVM means','No training, predictive scores, ROC/PR, or learned explanations','Historical corpora, not representative of every modern workload']}
(out/'verification.json').write_text(json.dumps(meta,ensure_ascii=False,indent=2)+'\n')
print('Evidence: '+str(out))
