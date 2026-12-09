#!/usr/bin/env python3
"""Authority initialisation, the same eight calls as the chart job (authority-iaa-chart v1.9.25
charts/templates/init-authority/job.yaml:128-400, enabled there by development.enableAutomaticInitialization).
Plain HTTP to the internal service URLs, no token. Idempotent: HEAD /keypairs/active answers 2xx once initialised.
Env: AP, IDP (internal base URLs), CSR_CN, CSR_C, CSR_O, CSR_OU."""
import json, os, sys, time, urllib.request, urllib.error

AP = os.environ.get("AP", "http://authentication-provider-be:8080")
IDP = os.environ.get("IDP", "http://identity-provider-be:8080")
CN = os.environ.get("CSR_CN", "tls.authority.auth.simpl.test")   # job.yaml:27-28, here the same name as simpl.certificate.san
C, O, OU = os.environ.get("CSR_C", "IT"), os.environ.get("CSR_O", "Authority"), os.environ.get("CSR_OU", "Organizational Unit")   # job.yaml:29-34

def call(method, url, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, method=method, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            raw = r.read().decode()
            return r.status, (json.loads(raw) if raw.strip().startswith(("{", "[")) else raw)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()

def need(step, res):
    code, body = res
    print(f"[{step}] {code} {str(body)[:300]}", flush=True)
    if not 200 <= code < 300:
        sys.exit(f"step failed: {step}")
    return body

def wait_up(name, url):
    for _ in range(120):
        try:
            with urllib.request.urlopen(url + "/actuator/health/liveness", timeout=5) as r:
                if b"UP" in r.read(): return
        except Exception: pass
        time.sleep(5)
    sys.exit(f"{name} not up")

wait_up("authentication-provider", AP); wait_up("identity-provider", IDP)
code, _ = call("HEAD", AP + "/tier1/v2/keypairs/active")
if 200 <= code < 300:
    print("authority already initialised"); sys.exit(0)
kp = need("1 keypair", call("POST", AP + "/tier1/v2/keypairs", {"name": "initialization-authority"}))
need("2 dataspace", call("PUT", AP + "/tier1/v2/identity/dataspace", {"name": "initialization-authority", "contactEmail": "initialization@email.com"}))
csr = need("3 csr", call("POST", f"{AP}/tier1/v2/keypairs/{kp['id']}/csr", {"commonName": CN, "country": C, "organization": O, "organizationalUnit": OU}))
part = need("4 participant", call("POST", IDP + "/tier1/v2/participants", {"organization": O, "isAuthority": True}))
pid = part["id"]
need("5 upload csr", call("PUT", f"{IDP}/tier1/v2/participants/{pid}/csr", csr))
cred = need("6 credential", call("POST", f"{IDP}/tier1/v2/participants/{pid}/credentials", {"reason": "initialization-authority"}))
# The AP checks the new credential through the OCSP responder behind the Tier 1 gateway. Right after a cold start EJBCA answers UNKNOWN for a
# certificate it issued seconds ago (seen 8 Dec on a clean start: 400 "status is UNKNOWN"), so this step is retried (D31).
for attempt in range(1, 21):
    code, body = call("POST", AP + "/tier1/v2/credentials", {"reason": "initialization-authority", "content": cred["content"]})
    print(f"[7 install credential] attempt {attempt}: {code} {str(body)[:200]}", flush=True)
    if 200 <= code < 300: break
    if code != 400: sys.exit("step failed: 7 install credential")
    time.sleep(15)
else:
    sys.exit("step failed: 7 install credential (still UNKNOWN after 5 minutes)")
print("authority initialised, participant", pid)
