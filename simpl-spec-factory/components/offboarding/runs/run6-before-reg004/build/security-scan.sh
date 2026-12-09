#!/usr/bin/env bash
# Runs Trivy on the work tree and on every image of the stack; writes JSON to $OUT and prints counts.
set -u
cd "$(dirname "$0")"
OUT=${OUT:-/tmp/offb6-trivy/after}
TRIVY=${TRIVY:-/opt/homebrew/bin/trivy}
mkdir -p "$OUT"
count() { python3 - "$1" "$2" <<'PY'
import json, sys, collections
d = json.load(open(sys.argv[1])); c = collections.Counter(); f = collections.Counter()
for r in d.get("Results", []):
    for k in ("Vulnerabilities", "Misconfigurations", "Secrets"):
        for v in r.get(k) or []:
            c[v["Severity"]] += 1
            f[v["Severity"]] += bool(v.get("FixedVersion"))
o = ["CRITICAL", "HIGH", "MEDIUM", "LOW", "UNKNOWN"]
print(f"| {sys.argv[2]} | " + " | ".join(f"{c[s]} ({f[s]})" for s in o) + " |")
PY
}
echo "| target | critical (fixable) | high | medium | low | unknown |"
echo "|---|---|---|---|---|---|"
"$TRIVY" fs --scanners vuln,secret,misconfig --skip-dirs offboarding-fe/node_modules --skip-dirs offboarding-be/target \
  --format json -o "$OUT/fs.json" . >/dev/null 2>&1 && count "$OUT/fs.json" "fs work/"
for i in $(bash stack.sh images 2>/dev/null | sort -u); do
  n=$(echo "$i" | sed 's/@.*//; s#[/:]#_#g')
  "$TRIVY" image --scanners vuln --format json -o "$OUT/$n.json" "$i" >/dev/null 2>&1 && count "$OUT/$n.json" "${i%%@*}"
done
