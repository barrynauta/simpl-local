#!/usr/bin/env python3
"""Compares two dumps of dump_api.py field by field: upstream before the migration, the build after it.

usage: compare_api.py <upstream.json> <build.json> [out.md]
Per kind of object (request, document, comment, template, ...) and per field path, it counts how many objects have the same value
on both sides, a different value, the field only upstream, or only in the build. Objects are matched by id (reference data by value).
Timestamps are compared as instants (microseconds). Document content is compared by SHA-256 of the decoded bytes.
"""
import base64, collections, datetime, hashlib, json, re, sys

up, bu = json.load(open(sys.argv[1])), json.load(open(sys.argv[2]))
OUT = sys.argv[3] if len(sys.argv) > 3 else None
TS = re.compile(r"^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d+)?(Z|[+-]\d\d:\d\d)$")


def norm(v):
    if isinstance(v, str) and TS.match(v):
        return datetime.datetime.fromisoformat(v.replace("Z", "+00:00")).astimezone(datetime.timezone.utc).isoformat(timespec="microseconds")
    return v


def flat(o, p="", out=None):
    """path -> value; lists of objects with an id become [*] keyed by id, lists of {code} a sorted code list."""
    out = {} if out is None else out
    if isinstance(o, dict):
        for k, v in o.items():
            if k == "content" and isinstance(v, str) and len(v) > 64:
                out[p + "content(sha256)"] = hashlib.sha256(base64.b64decode(v)).hexdigest()
            else:
                flat(v, p + k + ".", out)
    elif isinstance(o, list):
        if o and all(isinstance(x, dict) and "id" in x for x in o):
            for x in o:
                flat(x, p + "[" + str(x["id"]) + "].", out)
            out[p + "#count"] = len(o)
        elif o and all(isinstance(x, dict) and set(x) <= {"code", "enabled", "id"} and "code" in x for x in o):
            out[p + "codes"] = ",".join(sorted(x["code"] for x in o))
        else:
            out[p.rstrip(".")] = json.dumps(o, sort_keys=True)
    else:
        out[p.rstrip(".")] = norm(o)
    return out


ID = re.compile(r"\[[^\]]+\]")
stats = collections.defaultdict(lambda: collections.Counter())
examples = collections.defaultdict(list)
fully = collections.Counter()


def compare(kind, a, b):
    fa, fb = flat(a), flat(b)
    same = True
    for path in sorted(set(fa) | set(fb)):
        key = (kind, ID.sub("[*]", path))
        if path in fa and path in fb:
            r = "same" if fa[path] == fb[path] else "differs"
        else:
            r = "upstream only" if path in fa else "build only"
        stats[key][r] += 1
        if r != "same":
            same = False
            if len(examples[key]) < 2:
                examples[key].append((fa.get(path), fb.get(path)))
    fully[(kind, same)] += 1


def by(lst, k):
    return {x[k]: x for x in (lst or []) if isinstance(x, dict)}


counts = []
for kind, key in (("participantType", "value"), ("onboardingStatus", "value"), ("mimeType", "value")):
    src = {"participantType": "participantTypes", "onboardingStatus": "onboardingStatus", "mimeType": "mimeTypes"}[kind]
    A, B = by(up[src], key), by(bu[src], key)
    counts.append((kind, len(A), len(B), len(set(A) & set(B))))
    for k in set(A) & set(B):
        compare(kind, A[k], B[k])

A, B = by(up["templates"], "id"), by(bu["templates"], "id")
counts.append(("template", len(A), len(B), len(set(A) & set(B))))
for k in set(A) & set(B):
    compare("template", A[k], B[k])

A, B = by(up["requestList"], "id"), by(bu["requestList"], "id")
counts.append(("request (list row)", len(A), len(B), len(set(A) & set(B))))
for k in set(A) & set(B):
    compare("request list row", A[k], B[k])

A, B = by(up["requests"], "id"), by(bu["requests"], "id")
counts.append(("request (detail)", len(A), len(B), len(set(A) & set(B))))
docs_a = docs_b = docs_common = 0
com_a = com_b = com_common = 0
for k in set(A) & set(B):
    a, b = dict(A[k]), dict(B[k])
    da, db = a.pop("_documents", {}), b.pop("_documents", {})
    ca, cb = by(a.pop("comments", []), "id"), by(b.pop("comments", []), "id")
    docs_a += len(da); docs_b += len(db); docs_common += len(set(da) & set(db))
    com_a += len(ca); com_b += len(cb); com_common += len(set(ca) & set(cb))
    # the documents inside the detail are compared as their own kind, not as part of the request
    dla, dlb = by(a.pop("documents", []), "id"), by(b.pop("documents", []), "id")
    a.pop("_status", None); b.pop("_status", None)
    compare("request detail (without documents and comments)", a, b)
    for d in set(dla) & set(dlb):
        compare("document in request detail", dla[d], dlb[d])
    for d in set(da) & set(db):
        compare("document (GET by id)", da[d], db[d])
    for c in set(ca) & set(cb):
        compare("comment", ca[c], cb[c])
counts.append(("document", docs_a, docs_b, docs_common))
counts.append(("comment", com_a, com_b, com_common))

lines = ["| Object | Upstream | Build | Same id on both sides |", "|---|---:|---:|---:|"]
lines += [f"| {k} | {a} | {b} | {c} |" for k, a, b, c in counts]
lines += ["", "| Object | All compared fields equal | Some field differs or is missing |", "|---|---:|---:|"]
kinds = sorted({k for k, _ in fully})
lines += [f"| {k} | {fully[(k, True)]} | {fully[(k, False)]} |" for k in kinds]
lines += ["", "| Object | Field | Same | Differs | Upstream only | Build only | Example (upstream / build) |", "|---|---|---:|---:|---:|---:|---|"]
for (kind, path), c in sorted(stats.items()):
    ex = "; ".join(f"`{str(x)[:60]}` / `{str(y)[:60]}`" for x, y in examples[(kind, path)][:1])
    lines.append(f"| {kind} | `{path}` | {c['same']} | {c['differs']} | {c['upstream only']} | {c['build only']} | {ex} |")
text = "\n".join(lines)
print(text)
if OUT:
    open(OUT, "w").write(text + "\n")
