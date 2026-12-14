"""Compares the build and upstream API runs scenario by scenario. Usage: python3 compare.py api-build.json api-upstream.json"""
import collections, json, sys


def load(p):
    out = {}
    for f in json.load(open(p)):
        fn = f["location"].split("/")[-1].split(":")[0]
        for s in f.get("elements", []):
            if s.get("type") != "background":
                out[(fn, s["location"])] = s.get("status")
    return out


b, u = load(sys.argv[1]), load(sys.argv[2])
assert b.keys() == u.keys(), "different scenario sets"
c = collections.Counter((b[k], u[k]) for k in b if b[k] != "skipped" or u[k] != "skipped")
print("build, upstream -> scenarios:", dict(c))
per = collections.defaultdict(lambda: [0, 0, 0])
for k in b:
    if b[k] == "skipped" and u[k] == "skipped":
        continue
    per[k[0]][0] += 1
    per[k[0]][1] += b[k] == "passed"
    per[k[0]][2] += u[k] == "passed"
print("| Feature | Scenarios | Build passed | Upstream passed |\n|---|---:|---:|---:|")
for fn in sorted(per, key=lambda x: (x.startswith("reg"), x)):
    print(f"| {fn.replace('.feature', '')} | {per[fn][0]} | {per[fn][1]} | {per[fn][2]} |")
print("upstream passed, build failed:", [k for k in b if u[k] == "passed" and b[k] != "passed"])
