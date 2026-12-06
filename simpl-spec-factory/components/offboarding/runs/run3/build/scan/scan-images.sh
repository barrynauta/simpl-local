#!/bin/sh
# Usage: scan/scan-images.sh <outdir>. Scans every stack image, HIGH and CRITICAL only.
out=$1; mkdir -p "$out"
for img in $(cat scan/images.txt); do
  n=$(echo "$img" | sed 's|[/:@]|_|g' | cut -c1-60)
  /opt/homebrew/bin/trivy image --quiet --severity HIGH,CRITICAL --format json -o "$out/$n.json" "$img"
done
python3 - "$out" <<'PY'
import json,sys,glob
for f in sorted(glob.glob(sys.argv[1]+'/*.json')):
  d=json.load(open(f)); c={'HIGH':0,'CRITICAL':0}; fix=0; rows=set()
  for r in d.get('Results',[]):
    for v in r.get('Vulnerabilities') or []:
      c[v['Severity']]+=1; fix+= bool(v.get('FixedVersion'))
      rows.add((v['PkgName'],v['InstalledVersion'],v.get('FixedVersion',''),r.get('Type','')))
  print(f.split('/')[-1], 'HIGH',c['HIGH'],'CRIT',c['CRITICAL'],'fixable',fix)
  for x in sorted(rows): print('   ',*x)
PY
