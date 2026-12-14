#!/usr/bin/env python3
"""Reads everything the onboarding API serves into one JSON file, the same way for upstream and for the build.

usage: dump_api.py <base url, e.g. http://localhost:52101> <out.json>
Tokens come from the environment: MT (notary m.t), EJ (manager e.j). Calls go straight to the backend (debug port), as the
smoke tests do. Reads: participant types, statuses, MIME types, templates (detail, identity attributes, validation rules),
every request (all pages as the notary, detail, identity attributes, every document by id with its content).
"""
import json, os, sys, urllib.request, urllib.error

BASE, OUT = sys.argv[1].rstrip("/"), sys.argv[2]
MT, EJ = os.environ["MT"], os.environ["EJ"]


def get(path, tok=None):
    req = urllib.request.Request(BASE + path, headers={"Accept": "application/json", **({"Authorization": "Bearer " + tok} if tok else {})})
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            raw = r.read()
            return r.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, raw.decode(errors="replace")[:500]


def items(body):
    if isinstance(body, list):
        return body
    if isinstance(body, dict):
        for k in ("content", "items"):
            if isinstance(body.get(k), list):
                return body[k]
    return []


out = {"base": BASE, "calls": {}}
def keep(name, path, tok=None):
    c, b = get(path, tok)
    out["calls"][name] = c
    return b

out["participantTypes"] = keep("participantTypes", "/v1/participantTypes", EJ)
out["onboardingStatus"] = keep("onboardingStatus", "/v1/onboardingStatus", EJ)
out["mimeTypes"] = items(keep("mimeTypes", "/v1/mimeTypes?size=100&page=0", EJ))
tpls = items(keep("templates", "/v1/onboardingProcedureTemplates", EJ))
out["templates"] = []
for t in tpls:
    tid = t["id"]
    d = keep("template " + tid, f"/v1/onboardingProcedureTemplates/{tid}", EJ)
    d = d if isinstance(d, dict) else {"id": tid, "_error": d}
    d["_identityAttributes"] = keep("template ia " + tid, f"/v1/onboardingProcedureTemplates/{tid}/identityAttributes", EJ)
    d["_validationRules"] = keep("template rules " + tid, f"/v1/onboardingProcedureTemplates/{tid}/validationRules", EJ)
    out["templates"].append(d)

reqs, page = [], 0
while True:
    b = keep(f"requests page {page}", f"/v1/onboardingRequests?size=100&page={page}", MT)
    batch = items(b)
    reqs += batch
    if len(batch) < 100 or page > 200:
        break
    page += 1
out["requestList"] = reqs
out["requests"] = []
for r in reqs:
    rid = r["id"]
    c, d = get(f"/v1/onboardingRequests/{rid}", MT)
    d = d if isinstance(d, dict) else {"id": rid, "_error": d}
    d["_status"] = c
    d["_identityAttributes"] = get(f"/v1/onboardingRequests/{rid}/identityAttributes", MT)[1]
    docs = {}
    for doc in d.get("documents") or []:
        dc, db = get(f"/v1/onboardingRequests/{rid}/documents/{doc['id']}", MT)
        docs[doc["id"]] = {"_status": dc, **(db if isinstance(db, dict) else {"_error": db})}
    d["_documents"] = docs
    out["requests"].append(d)

json.dump(out, open(OUT, "w"), indent=1, sort_keys=True)
print(f"{BASE}: {len(out['participantTypes'] or [])} participant types, {len(out['onboardingStatus'] or [])} statuses, "
      f"{len(out['mimeTypes'])} MIME types, {len(out['templates'])} templates, {len(out['requests'])} requests, "
      f"{sum(len(r['_documents']) for r in out['requests'])} documents, {sum(len(r.get('comments') or []) for r in out['requests'])} comments")
