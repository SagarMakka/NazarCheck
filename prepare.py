"""Rebuild offline indicators using a local copy of Echap's YAML files and PyYAML."""
import sys, yaml, pathlib, hashlib
folder=pathlib.Path(sys.argv[1])
out=set()
for f,category in [('ioc','S'),('watchware','W')]:
 data=(folder/(f+'.yaml')).read_bytes()
 print(f,hashlib.sha256(data).hexdigest())
 for row in yaml.safe_load(data):
  for host in (row.get('c2') or {}).get('domains',[]) or []:
   out.add('\t'.join(('D',host.lower(),category,row['name'])))
  for col,kind in [('packages','P'),('certificates','C')]:
   for key in row.get(col,[]) or []:
    if kind=='C':
     assert len(key)==40
     key=key.upper()
    out.add('\t'.join((kind,key,category,row['name'])))
import json,re
for src,label in [('pegasus','Pegasus'),('malware','Android campaign 2023'),('wintego_helios','Wintego Helios'),('2024-12-16_serbia_novispy_novispy','NoviSpy')]:
 data=(folder/('am_'+src+'.stix2')).read_bytes()
 print(src,hashlib.sha256(data).hexdigest())
 for obj in json.loads(data)['objects']:
  match=re.fullmatch(r"\[([^=]+)='([^']+)'\]",obj.get('pattern',''))
  if not match:continue
  key,val=match.groups()
  kind={'domain-name:value':'D','app:id':'P','app:cert.sha256':'C'}.get(key)
  if kind:
   value=val.upper() if kind=='C' else val.lower()
   assert re.fullmatch('[a-zA-Z0-9_.-]+',value),value
   out.add('\t'.join((kind,value,'T',label)))
for suffix,name in [('parent','Pinardin Parent'),('child','Pinardin Child')]:
 out.add('P\tcom.pinaidea.pinaguardian.'+suffix+'\tW\t'+name)
pathlib.Path('assets/indicators.tsv').write_text('\n'.join(sorted(out))+'\n')
for k in 'PCD':
 print(k,len(set(r.split('\t')[1] for r in out if r[0]==k)))
