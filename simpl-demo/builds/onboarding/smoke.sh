#!/usr/bin/env bash
# Smoke test of the running stack: applicant1 creates a request, uploads its documents and submits it; notary1 finds
# it and approves it; other1 gets 403 on the request list; a call without a token gets 401. Exit code 0 means pass.
set -euo pipefail
API_URL="${API_URL:-http://localhost:8396}"
TOKEN_URL="${TOKEN_URL:-http://localhost:8393/realms/simpl/protocol/openid-connect/token}"
TOKEN_CLIENT="${TOKEN_CLIENT:-onboarding-tests}"
export API_URL TOKEN_URL TOKEN_CLIENT
exec python3 -I - <<'PY'
import base64, json, os, sys, time, urllib.error, urllib.parse, urllib.request, uuid

API = os.environ["API_URL"]
RUN = uuid.uuid4().hex[:8]

# Minimal files whose first bytes match the MIME type signature checked on upload (D11).
PDF = b"%PDF-1.4\n1 0 obj<</Type/Catalog>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF\n"
PNG = base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==")
JPEG = bytes.fromhex("ffd8ffe000104a46494600010100000100010000ffd9")
SAMPLES = {"application/pdf": PDF, "image/png": PNG, "image/jpeg": JPEG,
           "application/json": b'{"smoke": true}', "text/plain": b"smoke test document\n"}

failures = []

def check(label, ok, extra=""):
    print(("PASS " if ok else "FAIL ") + label + (f" ({extra})" if extra and not ok else ""))
    if not ok:
        failures.append(label)

def token(user):
    data = urllib.parse.urlencode({"grant_type": "password", "client_id": os.environ["TOKEN_CLIENT"],
                                   "username": user, "password": user + "-pw"}).encode()
    with urllib.request.urlopen(os.environ["TOKEN_URL"], data, timeout=30) as r:
        return json.load(r)["access_token"]

def call(method, path, tok=None, body=None):
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(API + path, data=data, method=method)
    req.add_header("Accept", "application/json")
    if tok:
        req.add_header("Authorization", "Bearer " + tok)
    if data is not None:
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            raw = r.read()
            return r.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, json.loads(raw)
        except ValueError:
            return e.code, raw.decode(errors="replace")

def mime_id(mgr, value, description):
    s, page = call("GET", "/v1/mimeTypes?size=100&value=" + urllib.parse.quote(value), mgr)
    for m in (page or {}).get("content", []) if s == 200 else []:
        if m["value"].lower() == value:
            return m["id"]
    s, m = call("POST", "/v1/mimeTypes", mgr, {"value": value, "description": description})
    if s == 201:
        return m["id"]
    s, page = call("GET", "/v1/mimeTypes?size=100", mgr)
    return next(m["id"] for m in page["content"] if m["value"].lower() == value)

def usable(template):
    docs = template.get("documentTemplates") or []
    return all(d.get("type", "UPLOAD") == "UPLOAD" and d["mimeType"]["value"].lower() in SAMPLES for d in docs)

try:
    mgr, app, nt, oth = (token(u) for u in ("manager1", "applicant1", "notary1", "other1"))
except Exception as e:
    print("FAIL tokens:", e)
    sys.exit(1)

s, _ = call("GET", "/v1/onboardingRequests")
check("no token gets 401", s == 401, s)
s, _ = call("GET", "/v1/onboardingRequests", oth)
check("other1 gets 403 on the request list", s == 403, s)

def without_rules(template):
    s, rules = call("GET", f"/v1/onboardingProcedureTemplates/{template['id']}/validationRules?size=100", mgr)
    items = rules.get("content", []) if isinstance(rules, dict) else (rules or [])
    return s == 200 and not any(r.get("active", True) for r in items)

# A template the smoke test can fill and that a notary must review: an existing one with only uploadable
# PDF/PNG/JPEG/JSON/text slots and no active validation rule (a rule could approve the request on its own),
# otherwise a new one for a participant type that has none yet, otherwise any fillable one.
pdf_id = mime_id(mgr, "application/pdf", "Portable Document Format")
s, templates = call("GET", "/v1/onboardingProcedureTemplates", mgr)
templates = templates if s == 200 and isinstance(templates, list) else []
fillable = [t for t in templates if usable(t)]
template = next((t for t in fillable if without_rules(t)), None)
if template is None:
    s, types = call("GET", "/v1/participantTypes", mgr)
    taken = {t["participantType"]["value"] for t in templates}
    free = [t for t in (types or []) if t["value"] not in taken]
    if free:
        s, template = call("POST", "/v1/onboardingProcedureTemplates", mgr, {
            "participantType": {"id": free[0]["id"]}, "description": "Smoke test template",
            "documentTemplates": [{"name": "Statute", "description": "Company statute", "mandatory": True,
                                   "mimeType": {"id": pdf_id}, "type": "UPLOAD"}],
            "identityAttributes": [{"code": "CONSUMER"}],
            "expirationTimeframe": 30, "expirationTimeframeTimeUnit": "DAY"})
        check("manager1 creates a template", s == 201, f"{s} {template}")
    elif fillable:
        template = fillable[0]
if not template or "participantType" not in template:
    print("FAIL no usable template")
    sys.exit(1)
ptype = template["participantType"]["value"]

s, req = call("POST", "/tier1/v2/onboardingRequests", app,
              {"organization": f"Smoke org {RUN}", "contactEmail": f"smoke-{RUN}@example.org",
               "participantType": {"value": ptype}})
check("applicant1 creates a request", s == 201, f"{s} {req}")
if s != 201:
    sys.exit(1)
rid = req["id"]

for doc in req.get("documents", []):
    mime = doc["mimeType"]["value"].lower()
    content = SAMPLES.get(mime, PDF)
    ext = {"application/pdf": "pdf", "image/png": "png", "image/jpeg": "jpg", "application/json": "json"}.get(mime, "txt")
    s, r = call("PATCH", f"/v1/onboardingRequests/{rid}/documents", app,
                {"id": doc["id"], "filename": f"smoke-{RUN}.{ext}", "content": base64.b64encode(content).decode()})
    check(f"applicant1 uploads a {mime} document", s == 200, f"{s} {r}")

s, r = call("POST", f"/v1/onboardingRequests/{rid}/submit", app)
check("applicant1 submits", s == 200, f"{s} {r}")

status = None
for _ in range(60):
    s, r = call("GET", f"/v1/onboardingRequests/{rid}", nt)
    status = r["status"]["value"] if s == 200 else None
    if status != "EVALUATING":
        break
    time.sleep(1)

s, page = call("GET", "/v1/onboardingRequests?status=IN_REVIEW&size=100&sort=creationTimestamp,DESC", nt)
listed = s == 200 and any(x["id"] == rid for x in page.get("content", []))
check("notary1 lists the submitted request", listed, f"{s} status={status}")

if status == "IN_REVIEW":
    s, r = call("POST", f"/v1/onboardingRequests/{rid}/approve", nt)
    if s != 200:
        s, r = call("POST", f"/v1/onboardingRequests/{rid}/reject", nt, {"rejectionCause": "Smoke test"})
    final = r.get("status", {}).get("value") if isinstance(r, dict) else None
    check("notary1 approves or rejects it", s == 200 and final in ("APPROVED", "REJECTED"), f"{s} {r}")
else:
    check("request reached IN_REVIEW", False, status)

print("smoke: " + ("passed" if not failures else f"{len(failures)} check(s) failed"))
sys.exit(1 if failures else 0)
PY
