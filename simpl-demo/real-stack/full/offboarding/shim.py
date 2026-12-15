#!/usr/bin/env python3
"""Off-boarding shim (phase 5, plan 5.3): glue between the Off-boarding service (run 5 build) and the REAL R4.1 neighbours. Not Simpl code, same status as glue/registry.py of simpl-real.
It serves the neighbour contracts that R4.1 does not have (FULL-STACK-PLAN.md 5.2) by mapping them onto what the real components answer, and passes everything else through.

  /idp/tier1/v2/participants[/{id}]            I3, list: the REAL Identity Provider answer plus status (own table), participantRoles (REAL Security Attributes Provider attributes
                                                through the mapping table of ARCHITECTURE.md section 5), agents (tier2Fqdn = CN of the installed CSR, credentialId and status from the REAL credential lists)
  /idp/tier1/v2/participants/{id}/status       I4 (PUT), I9 (GET): own table keyed by the REAL participant id, ACTIVE when the REAL Identity Provider knows the participant
  /idp/tier1/v2/participants/{id}/credentials  I5 pass-through to the REAL Identity Provider (list with status filter, create)
  /idp/tier1/v2/credentials/{id}               I6 pass-through (GET, PATCH SUSPENDED or REVOKED: the REAL IdP revokes the certificate at EJBCA)
  /catalogue/v1/participants/{id}/activeResourceDescriptionSummary   I8: count in the REAL federated catalogue (issuers and statuses filters, catalogue-be v1.1.1 t2-fc-openapi.yaml:391,411)
  /onboarding/v1/participants/{id}/tier1Users  I14: the participant's Tier 1 account AT THE GOVERNANCE AUTHORITY: the applicant's user in the authority Keycloak realm
                                                'onboarding', found by the participant's applicantEmail (backfill F5 of the design). Never the participant's own agent (OFFB-10: "on the
                                                governance authority agent"; review 15 Dec 2026: the earlier shim searched the provider agent's Users and Roles, which the authority does not control)
  /usersroles/users/{id}                       I13: GET and PUT on that account. R4.1 has no Users and Roles for the onboarding realm, so the shim uses the Keycloak admin API
                                                of the authority (D15); a PUT changes only `enabled`, everything else of the account stays as it is
Everything is logged to stdout, one line per request. The shim has no authentication: it is only on the compose network (no published port, no proxy route).
"""
import json, os, re, sqlite3, sys, threading, time, urllib.error, urllib.parse, urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

IDP = os.environ.get("IDP_URL", "http://identity-provider-be:8080")
SAP = os.environ.get("SAP_URL", "http://security-attributes-provider-be:8080")
FC = os.environ.get("FC_URL", "http://federated-catalogue:8081")
KC = os.environ.get("KC_URL", "http://keycloak:8080")                  # the authority Keycloak (admin API, compose network only)
KC_REALM = os.environ.get("KC_ONBOARDING_REALM", "onboarding")          # realm of the applicants' Tier 1 logins at the authority
KC_ADMIN = (os.environ.get("KC_ADMIN_USER", "admin"), os.environ.get("KC_ADMIN_PASSWORD", "admin"))
ISSUERS = dict(p.split("=", 1) for p in os.environ.get("ISSUER_MAP", "prov=did:demo:stub-issuer").split(",") if p)   # agent tag -> issuer id of its self-descriptions (stub VC issuer, D12)
DB = os.environ.get("DB", "/data/shim.db")
# ARCHITECTURE.md section 5 "Participant roles from identity attributes": the table is configuration. R4.1 attribute codes added (D62); anything not listed gives both roles.
ROLE_MAP = {"DATA_PROVIDER": "PROVIDER", "SERVICE_PROVIDER": "PROVIDER", "APPLICATION_PROVIDER": "PROVIDER", "INFRASTRUCTURE_PROVIDER": "PROVIDER",
            "DATA_PROVIDER_PUBLISHER": "PROVIDER", "APP_PROVIDER_PUBLISHER": "PROVIDER", "INFRA_PROVIDER_PUBLISHER": "PROVIDER",
            "DATA_CONSUMER": "CONSUMER", "CONSUMER": "CONSUMER", "DATA_SEARCHER": "CONSUMER", "CATALOGUE_SEARCHER": "CONSUMER"}
STATUSES = ("ACTIVE", "OFFBOARDING", "OFFBOARDED")
lock = threading.Lock()
db = sqlite3.connect(DB, check_same_thread=False)
db.execute("create table if not exists participant_status (id text primary key, status text not null, changed text not null)")
db.commit()
faults = {"mark": False, "readback": False}    # test hooks (POST /__shim/fault): mark = PUT status applies the status and answers 503, readback = GET status answers 503 (D134 probe)
log_lines = []

def now(): return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
def log(*a):
    line = now() + " " + " ".join(str(x) for x in a); print(line, flush=True)
    log_lines.append(line); del log_lines[:-500]

def http(method, url, body=None, headers=None, timeout=20):
    h = {"Accept": "application/json"}; h.update(headers or {})
    data = None
    if body is not None:
        data = body if isinstance(body, bytes) else json.dumps(body).encode(); h.setdefault("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(urllib.request.Request(url, data=data, headers=h, method=method), timeout=timeout) as r:
            return r.status, r.read()
    except urllib.error.HTTPError as e:
        return e.code, e.read()
    except Exception as e:
        return 599, str(e).encode()

def jget(url):
    s, b = http("GET", url)
    try: return s, json.loads(b) if b else None
    except Exception: return s, None

def get_status(pid):
    with lock:
        r = db.execute("select status, changed from participant_status where id=?", (pid,)).fetchone()
    return (r[0], r[1]) if r else ("ACTIVE", None)
def put_status(pid, status):
    with lock:
        db.execute("insert into participant_status(id,status,changed) values(?,?,?) on conflict(id) do update set status=excluded.status, changed=excluded.changed", (pid, status, now())); db.commit()

def real_participant(pid):
    s, j = jget(f"{IDP}/tier1/v2/participants/{pid}")
    return (j if s == 200 else None), s

# The REAL credentialId (identity-provider-be 3.0.5) is 'z' + base58btc(SHA-384 of the leaf certificate DER), found by testing against a real credential (PHASE-5-LOG.md, finding 1).
# The Off-boarding build binds the Tier 2 server certificate to the participant with another function (CredentialIdFunction, D119: 'z' + base58btc(0x12 0x20 + SHA-256 of the
# DER SubjectPublicKeyInfo)). So the `agents[].credentialId` that the shim hands over is the build's id of the same certificate; the credential calls use the real ids (D65).
B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
def _tlv(b, i):
    tag = b[i]; l = b[i + 1]; i += 2
    if l & 0x80: n = l & 0x7f; l = int.from_bytes(b[i:i + n], "big"); i += n
    return tag, i, l      # tag, start of content, length
def build_credential_id(pem):
    import base64, hashlib
    first = pem.split("-----END CERTIFICATE-----")[0]            # the content is the chain, the leaf comes first
    der = base64.b64decode("".join(x for x in first.splitlines() if x and not x.startswith("-----")))
    _, c, _l = _tlv(der, 0)                 # Certificate
    _, t, _l = _tlv(der, c)                 # tbsCertificate
    i = t
    tag, s0, l = _tlv(der, i)
    if tag == 0xa0: i = s0 + l              # [0] version
    for _ in range(5):                      # serial, signature, issuer, validity, subject
        _t, s0, l = _tlv(der, i); i = s0 + l
    _t, s0, l = _tlv(der, i)                # subjectPublicKeyInfo
    spki = der[i:s0 + l]
    mh = b"\x12\x20" + hashlib.sha256(spki).digest()
    n = int.from_bytes(mh, "big"); out = ""
    while n: n, r = divmod(n, 58); out = B58[r] + out
    return "z" + out

def credentials(pid):
    """All credentials of the participant from the REAL IdP (one list per status), the CN of the installed CSR, newest first."""
    items, cn = [], None
    for st in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
        page = 0
        while page < 20:
            s, j = jget(f"{IDP}/tier1/v2/participants/{pid}/credentials?status={st}&page={page}&pageSize=100")
            if s != 200 or not j: break
            cn = cn or (j.get("installedCSR") or {}).get("commonName")
            for it in j.get("items", []): items.append({"credentialId": it["credentialId"], "status": it.get("status", st), "issued": it.get("issuanceDate", ""), "content": it.get("content", "")})
            if len(j.get("items", [])) < 100: break
            page += 1
    items.sort(key=lambda c: c["issued"], reverse=True)
    return items, cn

def agent_tag(cn):
    m = re.match(r"^tls\.participant\.([a-z0-9-]+)\.simpl\.test$", cn or "")
    return m.group(1) if m else None

def roles_of(pid):
    s, j = jget(f"{SAP}/tier1/v2/participants/{pid}/identityAttributes")
    codes = [a.get("code") for a in (j if isinstance(j, list) else (j or {}).get("items", []))] if s == 200 and j is not None else []
    roles = set()
    for c in codes:
        r = ROLE_MAP.get(c)
        if r: roles.add(r)
        else: roles.update(("PROVIDER", "CONSUMER"))      # an attribute not in the table adds both roles (A4)
    if not roles: roles = {"PROVIDER", "CONSUMER"}
    return sorted(roles), codes

def participant_view(pid):
    p, s = real_participant(pid)
    if p is None: return None, s
    st, changed = get_status(pid)
    creds, cn = credentials(pid)
    roles, _ = roles_of(pid)
    p = dict(p); p.pop("credential", None)
    p["status"] = st; p["statusChangeTimestamp"] = changed or p.get("creationTimestamp"); p["participantRoles"] = roles
    p["agents"] = [{"tier2Fqdn": cn, "credentialId": build_credential_id(creds[0]["content"]) if creds[0].get("content") else creds[0]["credentialId"], "credentialStatus": creds[0]["status"]}] if creds and cn else []
    return p, 200

def participants_page(q):
    ps = int(q.get("pageSize", ["10"])[0]); pg = int(q.get("page", ["0"])[0]); want = [s for v in q.get("statuses", []) for s in v.split(",") if s]
    allp, page = [], 0
    while page < 50:
        s, j = jget(f"{IDP}/tier1/v2/participants?page={page}&pageSize=100")
        if s != 200 or not j: break
        allp += j.get("items", [])
        if len(j.get("items", [])) < 100: break
        page += 1
    allp.sort(key=lambda p: p.get("creationTimestamp", ""), reverse=True)
    out = []
    for p in allp:
        st, changed = get_status(p["id"]); p = dict(p); p["status"] = st; p["statusChangeTimestamp"] = changed or p.get("creationTimestamp")
        if not want or st in want: out.append(p)
    return {"items": out[pg * ps:(pg + 1) * ps], "total": len(out), "page": pg, "pageSize": ps}

def problem(status, ptype, detail):
    return status, {"type": "urn:problem-type:simpl:" + ptype, "title": detail, "status": status, "detail": detail}

def active_summary(pid):
    p, s = real_participant(pid)
    if p is None: return problem(404, "resourceNotFound", "participant unknown")
    _, cn = credentials(pid)
    issuer = ISSUERS.get(agent_tag(cn) or "")
    if not issuer: return problem(409, "invalidState", "participant id cannot be translated to an issuer id")
    s, j = jget(f"{FC}/self-descriptions?statuses=ACTIVE&issuers={urllib.parse.quote(issuer)}&withMeta=false&withContent=false&limit=1")
    if s != 200 or j is None: return problem(503, "dependencyUnavailable", f"federated catalogue answered {s}")
    return 200, {"participantId": pid, "active": int(j.get("totalCount", 0)), "countedAt": now()}

def kc_token():
    d = urllib.parse.urlencode({"client_id": "admin-cli", "username": KC_ADMIN[0], "password": KC_ADMIN[1], "grant_type": "password"}).encode()
    s, b = http("POST", f"{KC}/realms/master/protocol/openid-connect/token", d, {"Content-Type": "application/x-www-form-urlencoded"})
    return json.loads(b)["access_token"] if s == 200 else None

def kc(method, path, body=None):
    tok = kc_token()
    if not tok: return 503, None
    s, b = http(method, f"{KC}/admin/realms/{KC_REALM}{path}", body, {"Authorization": "Bearer " + tok})
    try: return s, json.loads(b) if b else None
    except Exception: return s, None

def tier1_users(pid):
    p, s = real_participant(pid)
    if p is None: return problem(404, "resourceNotFound", "participant unknown")
    email = p.get("applicantEmail")
    if not email: return 200, {"userIds": []}
    s, j = kc("GET", f"/users?email={urllib.parse.quote(email)}&exact=true")
    if s != 200 or j is None: return problem(503, "dependencyUnavailable", f"authority keycloak answered {s}")
    return 200, {"userIds": [u["id"] for u in j if u.get("email", "").lower() == email.lower()]}

def as_ur_user(u):
    # the Users and Roles user shape the Off-boarding service expects (I13); roles are not managed here and are passed back unchanged
    return {"id": u["id"], "username": u.get("username"), "email": u.get("email"), "firstName": u.get("firstName"),
            "lastName": u.get("lastName"), "enabled": bool(u.get("enabled")), "roles": []}

def user_call(method, uid, body):
    if method == "GET":
        s, u = kc("GET", f"/users/{uid}")
        return (200, json.dumps(as_ur_user(u)).encode()) if s == 200 and u else (s if s in (404, 503) else 502, b"")
    if method == "PUT":
        try: want = json.loads(body or b"{}")
        except Exception: return 400, b""
        if "enabled" not in want: return 400, b""
        s, _ = kc("PUT", f"/users/{uid}", {"enabled": bool(want["enabled"])})   # partial update: only enabled changes
        return (204, b"") if s in (200, 204) else (s if s in (404, 503) else 502, b"")
    return 405, b""

class H(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    def log_message(self, *a): pass
    def send(self, status, body=b"", ctype="application/json"):
        if not isinstance(body, bytes): body = json.dumps(body).encode()
        self.send_response(status); self.send_header("Content-Type", ctype); self.send_header("Content-Length", str(len(body))); self.end_headers(); self.wfile.write(body)
        log(self.command, self.path.split("?")[0], status)
    def body(self):
        # chunked bodies too: Off-boarding run 7 (Spring RestClient) sends PUT bodies with Transfer-Encoding: chunked and no Content-Length (11 Dec 2026)
        if "chunked" in (self.headers.get("Transfer-Encoding") or "").lower():
            out = b""
            while True:
                size = int(self.rfile.readline().split(b";")[0].strip() or b"0", 16)
                if size == 0:
                    while self.rfile.readline().strip(): pass
                    return out or None
                out += self.rfile.read(size); self.rfile.readline()
        n = int(self.headers.get("Content-Length") or 0); return self.rfile.read(n) if n else None
    def handle_any(self):
        u = urllib.parse.urlparse(self.path); q = urllib.parse.parse_qs(u.query); p = u.path.rstrip("/"); m = self.command; b = self.body()
        if p == "/healthz": return self.send(200, b"ok", "text/plain")
        if p == "/__shim/log": return self.send(200, "\n".join(log_lines).encode(), "text/plain")
        if p == "/__shim/fault" and m == "POST":
            faults.update({k: bool(v) for k, v in json.loads(b or b"{}").items() if k in faults}); return self.send(200, faults)
        if p == "/__shim/statuses":
            with lock: rows = db.execute("select id,status,changed from participant_status").fetchall()
            return self.send(200, [{"id": r[0], "status": r[1], "changed": r[2]} for r in rows])
        base = "/idp/tier1/v2"
        if p == base + "/participants" and m == "GET": return self.send(200, participants_page(q))
        mm = re.match(r"^" + base + r"/participants/([^/]+)$", p)
        if mm and m == "GET":
            v, s = participant_view(mm.group(1)); return self.send(200, v) if v else self.send(*problem(404 if s == 404 else 503, "resourceNotFound" if s == 404 else "dependencyUnavailable", "participant read answered %s" % s))
        mm = re.match(r"^" + base + r"/participants/([^/]+)/status$", p)
        if mm:
            pid = mm.group(1); pp, s = real_participant(pid)
            if pp is None: return self.send(*problem(404 if s == 404 else 503, "resourceNotFound" if s == 404 else "dependencyUnavailable", "participant read answered %s" % s))
            if m == "GET":
                if faults["readback"]: return self.send(*problem(503, "dependencyUnavailable", "fault injected: status read"))
                return self.send(200, {"status": get_status(pid)[0]})
            if m == "PUT":
                try: st = json.loads(b or b"{}").get("status")
                except Exception: st = None
                if st not in STATUSES: return self.send(*problem(400, "badRequest", "status must be one of " + ",".join(STATUSES)))
                if pp.get("isAuthority") and st != "ACTIVE": return self.send(*problem(409, "invalidState", "the governance authority cannot change status"))
                put_status(pid, st)
                if faults["mark"]: return self.send(*problem(503, "dependencyUnavailable", "fault injected: status written, answer lost"))
                return self.send(200, {"status": st})
        if p.startswith(base + "/participants/") or p.startswith(base + "/credentials"):      # pass-through to the REAL Identity Provider
            real = IDP + "/tier1/v2" + p[len(base):] + (("?" + u.query) if u.query else "")
            s, rb = http(m, real, b, {"Authorization": self.headers["Authorization"]} if self.headers.get("Authorization") else None)
            if s >= 400: log("  real IdP answered", s, rb[:300].decode(errors="replace"))
            return self.send(s, rb)
        mm = re.match(r"^/catalogue/v1/participants/([^/]+)/activeResourceDescriptionSummary$", p)
        if mm and m == "GET": return self.send(*active_summary(mm.group(1)))
        mm = re.match(r"^/onboarding/v1/participants/([^/]+)/tier1Users$", p)
        if mm and m == "GET": return self.send(*tier1_users(mm.group(1)))
        mm = re.match(r"^/usersroles/users/([^/]+)$", p)
        if mm and m in ("GET", "PUT"):
            s, rb = user_call(m, mm.group(1), b); return self.send(s, rb)
        return self.send(*problem(404, "resourceNotFound", "no such shim route"))
    do_GET = do_PUT = do_POST = do_PATCH = do_DELETE = handle_any

if __name__ == "__main__":
    log("shim up; IdP", IDP, "SAP", SAP, "FC", FC, "Keycloak", KC, KC_REALM, "issuers", ISSUERS)
    ThreadingHTTPServer(("0.0.0.0", 8080), H).serve_forever()
