#!/usr/bin/env python3
"""Download published file corpora without changing bytes. Only manifests are redistributed.
First preparation records archive/member hashes in data/corpora.lock.json; later runs verify them.
"""
import argparse
from datetime import datetime,timezone
import hashlib
import io
import json
from pathlib import Path
import tarfile
import urllib.request

ROOT=Path(__file__).resolve().parents[1]
SOURCES=[
 {'id':'Canterbury','archive':'cantrbry.tar.gz','year':1997,'description':'Published mixed text, source, spreadsheet, executable and fax benchmark files'},
 {'id':'Calgary','archive':'calgary.tar.gz','year':1987,'description':'Historical published text, source, binary and image compression benchmark'},
 {'id':'Large','archive':'large.tar.gz','year':None,'description':'Published large-file collection: bible, E.coli and world; archive contents are verified below'},
]
SOURCE_PAGE='https://corpus.canterbury.ac.nz/descriptions/'
p=argparse.ArgumentParser(description=__doc__)
p.add_argument('--cache',type=Path,default=ROOT/'.benchmark-data')
p.add_argument('--initialize-lock',action='store_true',help='Only for first preparation; refuses to replace an existing lock')
a=p.parse_args();a.cache=a.cache.resolve();a.cache.mkdir(parents=True,exist_ok=True)
lockpath=ROOT/'data/corpora.lock.json'
if a.initialize_lock and lockpath.exists():p.error('Lock already exists; never silently replace it.')
if not lockpath.exists() and not a.initialize_lock:p.error('Missing lock; use --initialize-lock once and inspect the source manifest.')
old=json.loads(lockpath.read_text()) if lockpath.exists() else None
records=[];corpora=[];seen={};duplicates=[]
for source in SOURCES:
    url='https://corpus.canterbury.ac.nz/resources/'+source['archive']
    archive=a.cache/source['archive']
    if not archive.exists():
        print('Downloading '+url,flush=True)
        req=urllib.request.Request(url,headers={'User-Agent':'DT002-reproducible-benchmark/1.0'})
        temporary=archive.with_suffix('.download')
        try:
            with urllib.request.urlopen(req,timeout=60) as response,temporary.open('wb') as out:
                while True:
                    block=response.read(1024*1024)
                    if not block:break
                    out.write(block)
            temporary.replace(archive)
        finally:
            if temporary.exists():temporary.unlink()
    archive_bytes=archive.read_bytes();digest=hashlib.sha256(archive_bytes).hexdigest()
    if old:
        expected=next(c for c in old['corpora'] if c['id']==source['id'])
        if digest!=expected['archive_sha256']:raise ValueError('Archive changed from lock: '+url)
    count=0;total=0
    with tarfile.open(fileobj=io.BytesIO(archive_bytes),mode='r:gz') as tar:
        for member in sorted(tar.getmembers(),key=lambda m:m.name):
            if not member.isfile():continue
            relative=Path(member.name)
            if relative.is_absolute() or '..' in relative.parts:raise ValueError('Unsafe archive member')
            if member.size>20*1024*1024:raise ValueError('Corpus member exceeds application limit; do not truncate silently')
            content=tar.extractfile(member).read();count+=1;total+=len(content)
            sha=hashlib.sha256(content).hexdigest()
            filename=relative.name
            if not filename or any(c in filename for c in '\t\n\r'):raise ValueError('Unsafe member filename')
            file_id=source['id']+'/'+filename
            if sha in seen:
                duplicates.append({'file':file_id,'duplicate_of':seen[sha],'sha256':sha});continue
            seen[sha]=file_id
            destination=a.cache/'files'/source['id']/filename;destination.parent.mkdir(parents=True,exist_ok=True)
            destination.write_bytes(content)
            records.append({'id':file_id,'corpus':source['id'],'name':filename,'archive_member':member.name,
                'size_bytes':len(content),'sha256':sha,'relative_path':'files/'+source['id']+'/'+filename})
    corpora.append(dict(source,url=url,source_page=SOURCE_PAGE,archive_sha256=digest,archive_size_bytes=len(archive_bytes),
        published_member_count=count,published_total_bytes=total))
    print(source['id']+': '+str(count)+' original files, '+str(total)+' bytes',flush=True)
manifest={'schema':1,'prepared_utc':datetime.now(timezone.utc).isoformat(),'corpora':corpora,'files':records,
    'quality':{'before_count':sum(c['published_member_count'] for c in corpora),'after_count':len(records),'empty_files':sum(r['size_bytes']==0 for r in records),'global_duplicates_removed':duplicates},
    'transformations':'Bytes unchanged; no text normalization, resampling, truncation or generated payloads. Exact global SHA-256 deduplication only.',
    'usage':'Downloaded from publisher corpus site for local academic benchmarking. No new license is asserted; original archives/files are not included in submission ZIP.',
    'split':'No model training or label balancing. All 8 configurations receive the same bytes; all 3 JVMs use identical corpus files. Seeds shuffle operation order only.'}
if old:
    assert manifest['files']==old['files'],'Member metadata differs from lock'
    assert manifest['corpora']==old['corpora'],'Corpus metadata differs from lock'
else:
    lockpath.parent.mkdir(exist_ok=True);lockpath.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(a.cache/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
# Simple, unambiguous runtime input index. The Java reader checks each file SHA-256 before timing.
with (a.cache/'inputs.tsv').open('w') as f:
    f.write('Corpus\tFile\tPath\tSize_Bytes\tSHA256\n')
    for r in records:f.write('\t'.join([r['corpus'],r['name'],str(a.cache/r['relative_path']),str(r['size_bytes']),r['sha256']])+'\n')
print('Verified input index: '+str(a.cache/'inputs.tsv'))
