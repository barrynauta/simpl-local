"""Test data and stub mappings for one participant (decisions D103, E102, E112, E113, E116, E124).

Every scenario builds its own participants with fresh UUIDs and sets the stub answers through the WireMock
admin API. State the criteria read back (participant status, credential status, Tier 1 account state) is kept
with WireMock scenarios that belong to this participant only, so the stub answers the changed value after the
call that changes it, and a later participant that reuses an agent host (and so its credential id) gets the
credential fresh (E124: the newest mapping wins). Every canned answer is validated against the neighbour's
schema before it is handed over (lesson of Off-boarding run 1).
"""
import datetime
import itertools
import random
import re
import uuid
from collections import Counter

import requests

from . import config as C
from . import schemas as S

B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
PUBKEY = ("-----BEGIN PUBLIC KEY-----\nMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEb2Rysur9oTJVtptNNoGsHOMXW30hGAm9Fiyb"
          "DpmsXsdrW1zsxSu+bBCBM8wUpemGx5H2Eb2p247dxam1Aw==\n-----END PUBLIC KEY-----")
CREATED = "2025-01-20T17:32:28Z"
STATUSES = ("VALID", "SUSPENDED", "REVOKED", "EXPIRED")
P_STD, P_PAGE, P_OVERRIDE = 5, 3, 1


def now_iso():
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def fake_credential_id():
    return "z" + "".join(random.choice(B58) for _ in range(46))


# ------------------------------------------------------------------------------------------------------
# agent host pool (E112): one host per agent of a test participant; a host whose breaker a scenario
# may have opened, or that answered failures, is not handed out again while clean hosts are left.
# ------------------------------------------------------------------------------------------------------
class HostPool:
    def __init__(self, hosts):
        self.hosts = list(hosts)
        random.shuffle(self.hosts)
        self.uses = Counter()
        self.burned = set()
        self.tainted = set()

    def take(self, exclude=()):
        cands = [h for h in self.hosts if h not in self.burned and h not in exclude]
        if not cands:
            raise AssertionError("the agent host pool is exhausted (all hosts burned by breaker scenarios)")
        clean = [h for h in cands if h not in self.tainted]
        pool = clean or cands
        host = min(pool, key=lambda h: self.uses[h])
        self.uses[host] += 1
        return host

    def burn(self, host):
        self.burned.add(host)

    def taint(self, host):
        self.tainted.add(host)


POOL = HostPool(C.AGENT_POOL)
_fixture_ids = {}


def agent_credential_id(host):
    """credentialId of an agent host's server certificate, from the fixture of E112 (D119)."""
    if host not in _fixture_ids:
        url = f"{C.AGENTS_ADMIN_URL}/test-fixtures/agent-credential-id/{host}"
        resp = requests.get(url, timeout=10)
        if resp.status_code != 200 or not resp.text.strip():
            raise AssertionError(f"fixture {url} answered {resp.status_code}: {resp.text[:200]}")
        _fixture_ids[host] = resp.text.strip()
    return _fixture_ids[host]


# ------------------------------------------------------------------------------------------------------
class Agent:
    def __init__(self, alias, host, cred_status="VALID", cred_id=None):
        self.alias = alias
        self.host = host
        self.cred_status = cred_status
        self.cred_id = cred_id
        self.behaviour = {"kind": "none"}


class Cred:
    def __init__(self, name, status, cid=None, agent=None):
        self.name = name
        self.status = status
        self.cid = cid or fake_credential_id()
        self.agent = agent
        self.suspend = "ok"
        self.revoke = "ok"
        self.read = "ok"


class TUser:
    def __init__(self, name):
        self.name = name
        self.uid = str(uuid.uuid4())
        self.enabled = True
        self.known = True
        self.update = "ok"


class Participant:
    def __init__(self, name):
        self.name = name
        self.pid = str(uuid.uuid4())
        self.organization = "ACME Corp"
        self.email = "legal@acme.example"
        self.is_authority = False
        self.status = "ACTIVE"
        self.roles = ["CONSUMER"]
        self.agents = []
        self.creds = []
        self.users = []
        self.exists = True
        self.read = "ok"
        self.mark = "ok"
        self.offboarded = "ok"
        self.onboarding = "ok"
        self.catalogue = {"kind": "count", "active": 0}

    # helpers -------------------------------------------------------------------------------------------
    def agent(self, alias):
        for a in self.agents:
            if a.alias == alias:
                return a
        raise AssertionError(f"participant {self.name} has no agent {alias!r}")

    def cred(self, name):
        for c in self.creds:
            if c.name == name:
                return c
        raise AssertionError(f"participant {self.name} has no credential {name!r}")

    def user(self, name):
        for u in self.users:
            if u.name == name:
                return u
        raise AssertionError(f"participant {self.name} has no recorded Tier 1 user {name!r}")

    def cred_by_id(self, cid):
        for c in self.creds:
            if c.cid == cid:
                return c
        return None


# ------------------------------------------------------------------------------------------------------
# bodies
# ------------------------------------------------------------------------------------------------------
def _json_resp(status, body, ctype="application/json", delay=None, headers=None):
    r = {"status": status, "headers": {"Content-Type": ctype}}
    if body is not None:
        r["jsonBody"] = body
    if delay:
        r["fixedDelayMilliseconds"] = int(delay)
    if headers:
        r["headers"].update(headers)
    return r


def idp_problem(kind, status):
    body = {"type": f"urn:problem-type:simpl:identityProvider:{kind}", "title": kind,
            "status": status, "detail": f"stub answer {kind}", "instance": f"urn:uuid:{uuid.uuid4()}"}
    S.check("idp", "#/components/schemas/D4Problem", body, "Identity Provider stub problem")
    return body


def cm_problem(kind, status):
    body = {"type": f"urn:problem-type:simpl:contractManager:{kind}", "title": kind, "status": status,
            "detail": f"stub answer {kind}", "instance": f"urn:uuid:{uuid.uuid4()}"}
    S.check("contract", "#/components/schemas/Problem", body, "Contract Manager stub problem")
    return body


def cat_problem(kind, status):
    body = {"type": f"urn:problem-type:simpl:catalogue:{kind}", "title": kind, "status": status,
            "detail": f"stub answer {kind}", "instance": f"urn:uuid:{uuid.uuid4()}"}
    S.check("catalogue", "#/components/schemas/Problem", body, "Catalogue stub problem")
    return body


def participant_json(p, status):
    body = {
        "id": p.pid, "organization": p.organization, "tierOnePublicKey": PUBKEY,
        "isAuthority": p.is_authority, "creationTimestamp": CREATED, "updateTimestamp": now_iso(),
        "status": status, "statusChangeTimestamp": now_iso(), "participantRoles": list(p.roles),
        "agents": [{"credentialId": a.cred_id, "credentialStatus": a.cred_status, "tier2Fqdn": a.host,
                    "registrationTimestamp": "2025-01-21T14:00:00Z"} for a in p.agents],
    }
    if p.email:
        body["applicantEmail"] = p.email
    S.check("idp", "#/components/schemas/ParticipantResponse", body, "getParticipant stub answer")
    return body


def status_json(p, status):
    body = {"id": p.pid, "status": status}
    S.check("idp", "#/components/schemas/ParticipantStatusResponse", body, "getParticipantStatus stub answer")
    return body


_CRED_PTR = None
_LIST_PTR = None


def cred_json(p, c, status):
    global _CRED_PTR
    body = {"status": status, "lastStatusChangeDate": now_iso(), "issuanceDate": "2025-01-21T14:00:00Z",
            "expiryDate": "2027-01-21T14:00:00Z", "credentialId": c.cid,
            "participant": {"id": p.pid, "organization": p.organization,
                            "creationTimestamp": CREATED, "updateTimestamp": CREATED}}
    if _CRED_PTR is None:
        _CRED_PTR = S.response_schema_pointer("idp_published", "/credentials/{credentialId}", "get", 200)
    S.check("idp_published", _CRED_PTR, body, "credential stub answer")
    return body


def list_json(p, items, page=0):
    global _LIST_PTR
    body = {"page": page, "pageSize": 100, "total": len(items), "items": items,
            "renew": {"requested": False}}
    if _LIST_PTR is None:
        _LIST_PTR = S.response_schema_pointer(
            "idp_published", "/participants/{participantId}/credentials", "get", 200)
    S.check("idp_published", _LIST_PTR, body, "credential list stub answer")
    return body


def user_json(u, enabled):
    body = {"id": u.uid, "username": f"{u.name.lower()}-{u.uid[:8]}", "firstName": f"First{u.name}",
            "lastName": f"Last{u.name}", "email": f"{u.name.lower()}-{u.uid[:8]}@acme.example",
            "roles": ["R1", "R2"], "enabled": enabled}
    ptr = S.response_schema_pointer("usersroles", "/users/{userId}", "get", 200)
    S.check("usersroles", ptr, body, "getUserById stub answer")
    return body


def summary_json(agreements, negotiations):
    body = {"agreements": agreements, "negotiations": negotiations, "countedAt": now_iso()}
    S.check("contract", "#/components/schemas/ActiveContractSummary", body, "activeContractSummary stub answer")
    return body


def catalogue_json(p, active):
    body = {"participantId": p.pid, "active": active, "countedAt": now_iso()}
    S.check("catalogue", "#/components/schemas/ActiveResourceDescriptionSummary", body,
            "activeResourceDescriptionSummary stub answer")
    return body


def tier1users_json(p):
    body = {"participantId": p.pid, "userIds": [u.uid for u in p.users], "recordedBy": "ONBOARDING"}
    # D105: {participantId, userIds: [string], recordedBy: ONBOARDING | BACKFILL}; no OpenAPI file exists
    assert set(body) == {"participantId", "userIds", "recordedBy"}
    assert body["recordedBy"] in ("ONBOARDING", "BACKFILL")
    return body


# ------------------------------------------------------------------------------------------------------
# mappings
# ------------------------------------------------------------------------------------------------------
class Mappings:
    """Mappings for the two WireMock containers, with labels for overrides a step removes later."""

    def __init__(self):
        self.stubs = []
        self.agents = []
        self.labels = {}

    def add(self, target, mapping, label=None):
        mapping.setdefault("id", str(uuid.uuid4()))
        (self.stubs if target == "stubs" else self.agents).append(mapping)
        if label:
            self.labels.setdefault(label, []).append((target, mapping["id"]))
        return mapping


def _m(method, request, response, priority=P_STD, scenario=None, state=None, new_state=None):
    m = {"request": dict(request, method=method), "response": response, "priority": priority}
    if scenario:
        m["scenarioName"] = scenario
        if state is not None:
            m["requiredScenarioState"] = state
        if new_state is not None:
            m["newScenarioState"] = new_state
    return m


def _status_body(status):
    return {"matchesJsonPath": {"expression": "$.status", "equalTo": status}}


def idp_mappings(p, mp):
    base = C.IDP_BASE
    ppath = f"{base}/participants/{p.pid}"
    if not p.exists:
        for path in (ppath, f"{ppath}/status", f"{ppath}/credentials"):
            mp.add("stubs", _m("GET", {"urlPath": path}, _json_resp(404, idp_problem("resourceNotFound", 404),
                                                                    "application/problem+json")))
        return
    reach = {"ACTIVE": ["ACTIVE", "OFFBOARDING", "OFFBOARDED"], "OFFBOARDING": ["OFFBOARDING", "OFFBOARDED"],
             "OFFBOARDED": ["OFFBOARDED"]}[p.status]
    scen = f"st-{p.pid}"

    def sname(s):
        return "Started" if s == p.status else s

    for s in reach:
        mp.add("stubs", _m("GET", {"urlPath": ppath}, _json_resp(200, participant_json(p, s)),
                           scenario=scen, state=sname(s)))
        mp.add("stubs", _m("GET", {"urlPath": f"{ppath}/status"}, _json_resp(200, status_json(p, s)),
                           scenario=scen, state=sname(s)))
    put = {"urlPath": f"{ppath}/status"}
    # PUT OFFBOARDING
    if p.status == "ACTIVE":
        req = dict(put, bodyPatterns=[_status_body("OFFBOARDING")])
        if p.mark in ("ok", "503"):
            mp.add("stubs", _m("PUT", req, _json_resp(200, participant_json(p, "OFFBOARDING")),
                               scenario=scen, state="Started", new_state="OFFBOARDING"))
        elif p.mark == "timeout-applies":
            mp.add("stubs", _m("PUT", req, _json_resp(200, participant_json(p, "OFFBOARDING"), delay=12000),
                               scenario=scen, state="Started", new_state="OFFBOARDING"))
        elif p.mark == "500-readback-fails":
            mp.add("stubs", _m("PUT", req, _json_resp(500, idp_problem("internalError", 500),
                                                      "application/problem+json"),
                               scenario=scen, state="Started", new_state="markFailed"))
            mp.add("stubs", _m("PUT", req, _json_resp(500, idp_problem("internalError", 500),
                                                      "application/problem+json"),
                               scenario=scen, state="markFailed"))
            mp.add("stubs", _m("GET", {"urlPath": ppath}, _json_resp(200, participant_json(p, "ACTIVE")),
                               scenario=scen, state="markFailed"))
            mp.add("stubs", _m("GET", {"urlPath": f"{ppath}/status"}, _json_resp(200, status_json(p, "ACTIVE")),
                               scenario=scen, state="markFailed"))
            for path in (ppath, f"{ppath}/status"):
                mp.add("stubs", _m("GET", {"urlPath": path},
                                   _json_resp(503, idp_problem("dependencyUnavailable", 503),
                                              "application/problem+json"),
                                   priority=P_OVERRIDE, scenario=scen, state="markFailed"), label="readback-fail")
        if p.mark == "503":
            mp.add("stubs", _m("PUT", req, _json_resp(503, idp_problem("dependencyUnavailable", 503),
                                                      "application/problem+json"), priority=P_OVERRIDE),
                   label="mark-fail")
    if "OFFBOARDING" in reach:
        req = dict(put, bodyPatterns=[_status_body("OFFBOARDING")])
        mp.add("stubs", _m("PUT", req, _json_resp(200, participant_json(p, "OFFBOARDING")),
                           scenario=scen, state=sname("OFFBOARDING")))
        req2 = dict(put, bodyPatterns=[_status_body("OFFBOARDED")])
        delay = None
        if p.offboarded.startswith("delay:"):
            delay = int(p.offboarded.split(":")[1])
        mp.add("stubs", _m("PUT", req2, _json_resp(200, participant_json(p, "OFFBOARDED"), delay=delay),
                           scenario=scen, state=sname("OFFBOARDING"), new_state="OFFBOARDED"))
        if p.offboarded == "503":
            mp.add("stubs", _m("PUT", req2, _json_resp(503, idp_problem("dependencyUnavailable", 503),
                                                       "application/problem+json"), priority=P_OVERRIDE),
                   label="offboarded-fail")
        elif p.offboarded == "409":
            mp.add("stubs", _m("PUT", req2, _json_resp(409, idp_problem("invalidState", 409),
                                                       "application/problem+json"), priority=P_OVERRIDE),
                   label="offboarded-fail")
    if p.status == "ACTIVE":
        req2 = dict(put, bodyPatterns=[_status_body("OFFBOARDED")])
        mp.add("stubs", _m("PUT", req2, _json_resp(409, idp_problem("invalidState", 409),
                                                   "application/problem+json"), scenario=scen, state="Started"))
    req = dict(put, bodyPatterns=[_status_body("OFFBOARDED")])
    mp.add("stubs", _m("PUT", req, _json_resp(200, participant_json(p, "OFFBOARDED")),
                       scenario=scen, state=sname("OFFBOARDED")))
    req = dict(put, bodyPatterns=[_status_body("OFFBOARDING")])
    mp.add("stubs", _m("PUT", req, _json_resp(409, idp_problem("invalidState", 409), "application/problem+json"),
                       scenario=scen, state=sname("OFFBOARDED")))
    # read failures of the participant (before any change)
    if p.read != "ok":
        if p.read == "unreachable":
            resp = {"fault": "CONNECTION_RESET_BY_PEER"}
        elif p.read in ("401", "403"):
            code = int(p.read)
            resp = _json_resp(code, idp_problem("authenticationRequired" if code == 401 else "accessDenied", code),
                              "application/problem+json")
        else:
            resp = _json_resp(int(p.read), idp_problem("dependencyUnavailable", int(p.read)),
                              "application/problem+json")
        for path in (ppath, f"{ppath}/status"):
            mp.add("stubs", _m("GET", {"urlPath": path}, resp, priority=P_OVERRIDE), label="read-fail")
    credential_mappings(p, mp)


def status_override(p, mp, status):
    """The Identity Provider now shows P with another status (set by someone else in the meantime)."""
    ppath = f"{C.IDP_BASE}/participants/{p.pid}"
    mp.add("stubs", _m("GET", {"urlPath": ppath}, _json_resp(200, participant_json(p, status)),
                       priority=P_OVERRIDE), label="status-override")
    mp.add("stubs", _m("GET", {"urlPath": f"{ppath}/status"}, _json_resp(200, status_json(p, status)),
                       priority=P_OVERRIDE), label="status-override")


def _cred_state_name(states, initial):
    if tuple(states) == tuple(initial):
        return "Started"
    return "|".join(f"{i}{s[0]}" for i, s in enumerate(states))


def credential_mappings(p, mp):
    base = C.IDP_BASE
    lpath = f"{base}/participants/{p.pid}/credentials"
    mp.add("stubs", _m("GET", {"urlPath": lpath, "queryParameters": {"page": {"matches": "[1-9][0-9]*"}}},
                       _json_resp(200, list_json(p, [], 1)), priority=P_PAGE))
    movable = [c for c in p.creds if c.status in ("VALID", "SUSPENDED")]
    if len(movable) > 4:
        return _static_credential_mappings(p, mp)
    scen = f"cr-{p.pid}"
    opts = []
    for c in p.creds:
        opts.append({"VALID": ["VALID", "SUSPENDED", "REVOKED"], "SUSPENDED": ["SUSPENDED", "REVOKED"]}
                    .get(c.status, [c.status]))
    initial = tuple(c.status for c in p.creds)
    for st in itertools.product(*opts) if p.creds else [()]:
        name = _cred_state_name(st, initial)
        for x in STATUSES:
            items = [cred_json(p, c, s) for c, s in zip(p.creds, st) if s == x]
            mp.add("stubs", _m("GET", {"urlPath": lpath, "queryParameters": {"status": {"equalTo": x}}},
                               _json_resp(200, list_json(p, items)), scenario=scen, state=name))
        all_items = [cred_json(p, c, s) for c, s in zip(p.creds, st)]
        mp.add("stubs", _m("GET", {"urlPath": lpath, "queryParameters": {"status": {"absent": True}}},
                           _json_resp(200, list_json(p, all_items)), scenario=scen, state=name))
        for i, (c, s) in enumerate(zip(p.creds, st)):
            cpath = f"{base}/credentials/{c.cid}"
            mp.add("stubs", _m("GET", {"urlPath": cpath}, _json_resp(200, cred_json(p, c, s)),
                               scenario=scen, state=name))
            for target in ("SUSPENDED", "REVOKED"):
                req = {"urlPath": cpath, "bodyPatterns": [_status_body(target)]}
                if s in ("VALID", "SUSPENDED") and not (s == "SUSPENDED" and target == "SUSPENDED"):
                    new = list(st)
                    new[i] = target
                    mp.add("stubs", _m("PATCH", req, _json_resp(200, cred_json(p, c, target)), scenario=scen,
                                       state=name, new_state=_cred_state_name(new, initial)))
                elif s == target:
                    mp.add("stubs", _m("PATCH", req, _json_resp(200, cred_json(p, c, s)), scenario=scen,
                                       state=name))
                else:
                    mp.add("stubs", _m("PATCH", req, _json_resp(409, idp_problem("invalidState", 409),
                                                                "application/problem+json"),
                                       scenario=scen, state=name))
    _credential_overrides(p, mp)


def _static_credential_mappings(p, mp):
    """Many credentials (OFFB-9/AC10, D149): the VALID list as set up, the SUSPENDED list as after the
    suspension, pages of 100. Each credential reads SUSPENDED before its revocation."""
    base = C.IDP_BASE
    lpath = f"{base}/participants/{p.pid}/credentials"
    valid = [c for c in p.creds if c.status == "VALID"]
    susp = [c for c in p.creds if c.status in ("VALID", "SUSPENDED")]
    for x, cs, shown in (("VALID", valid, "VALID"), ("SUSPENDED", susp, "SUSPENDED")):
        pages = [cs[i:i + 100] for i in range(0, max(len(cs), 1), 100)] or [[]]
        if len(cs) % 100 == 0:
            pages.append([])
        for n, chunk in enumerate(pages):
            body = list_json(p, [cred_json(p, c, shown) for c in chunk], n)
            qp = {"status": {"equalTo": x}, "page": {"equalTo": str(n)}}
            mp.add("stubs", _m("GET", {"urlPath": lpath, "queryParameters": qp}, _json_resp(200, body),
                               priority=P_PAGE - 1))
            if n == 0:
                qp = {"status": {"equalTo": x}, "page": {"absent": True}}
                mp.add("stubs", _m("GET", {"urlPath": lpath, "queryParameters": qp}, _json_resp(200, body),
                                   priority=P_PAGE - 1))
    for x in ("REVOKED", "EXPIRED"):
        items = [cred_json(p, c, x) for c in p.creds if c.status == x]
        mp.add("stubs", _m("GET", {"urlPath": lpath, "queryParameters": {"status": {"equalTo": x}}},
                           _json_resp(200, list_json(p, items))))
    for c in susp:
        cpath = f"{base}/credentials/{c.cid}"
        mp.add("stubs", _m("GET", {"urlPath": cpath}, _json_resp(200, cred_json(p, c, "SUSPENDED"))))
        for target in ("SUSPENDED", "REVOKED"):
            mp.add("stubs", _m("PATCH", {"urlPath": cpath, "bodyPatterns": [_status_body(target)]},
                               _json_resp(200, cred_json(p, c, target))))
    _credential_overrides(p, mp)


def _credential_overrides(p, mp):
    base = C.IDP_BASE
    for c in p.creds:
        cpath = f"{base}/credentials/{c.cid}"
        if c.suspend == "fail":
            mp.add("stubs", _m("PATCH", {"urlPath": cpath, "bodyPatterns": [_status_body("SUSPENDED")]},
                               _json_resp(503, idp_problem("dependencyUnavailable", 503), "application/problem+json"),
                               priority=P_OVERRIDE), label=f"suspend-fail:{c.name}")
        if c.revoke != "ok":
            req = {"urlPath": cpath, "bodyPatterns": [_status_body("REVOKED")]}
            if c.revoke == "fail":
                resp = _json_resp(503, idp_problem("dependencyUnavailable", 503), "application/problem+json")
            elif c.revoke in ("401", "403"):
                code = int(c.revoke)
                resp = _json_resp(code, {"type": "about:blank", "title": "refused", "status": code,
                                         "detail": "stub refusal", "instance": f"urn:uuid:{uuid.uuid4()}"},
                                  "application/problem+json")
            elif c.revoke == "hang":
                resp = _json_resp(200, cred_json(p, c, "REVOKED"), delay=75000)
            else:
                raise AssertionError(f"unknown revoke behaviour {c.revoke}")
            mp.add("stubs", _m("PATCH", req, resp, priority=P_OVERRIDE), label=f"revoke-fail:{c.name}")
        if c.read == "fail":
            mp.add("stubs", _m("GET", {"urlPath": cpath},
                               _json_resp(503, idp_problem("dependencyUnavailable", 503), "application/problem+json"),
                               priority=P_OVERRIDE), label=f"read-fail:{c.name}")
        elif c.read == "revoked":
            mp.add("stubs", _m("GET", {"urlPath": cpath}, _json_resp(200, cred_json(p, c, "REVOKED")),
                               priority=P_OVERRIDE), label=f"read-revoked:{c.name}")


def catalogue_mappings(p, mp):
    cat = p.catalogue
    if cat["kind"] == "none":
        return
    req = {"urlPathPattern": re.escape(C.CATALOGUE_BASE) + f"(/v1)?/participants/{p.pid}/activeResourceDescriptionSummary"}
    if cat["kind"] == "count":
        resp = _json_resp(200, catalogue_json(p, cat["active"]), delay=cat.get("delay"))
    elif cat["kind"] == "status":
        code = cat["status"]
        kind = {409: "invalidState", 500: "internalError", 503: "dependencyUnavailable"}.get(code, "internalError")
        resp = _json_resp(code, cat_problem(kind, code), "application/problem+json")
    elif cat["kind"] == "hang":
        resp = _json_resp(200, catalogue_json(p, 0), delay=cat["ms"])
    else:
        raise AssertionError(f"unknown catalogue behaviour {cat}")
    mp.add("stubs", _m("GET", req, resp), label="catalogue")


def onboarding_mappings(p, mp):
    req = {"urlPathPattern": re.escape(C.ONBOARDING_BASE) + f"(/v1)?/participants/{p.pid}/tier1Users"}
    mp.add("stubs", _m("GET", req, _json_resp(200, tier1users_json(p))))
    if p.onboarding != "ok":
        code = int(p.onboarding)
        mp.add("stubs", _m("GET", req, _json_resp(code, {"type": "urn:problem-type:simpl:onboarding:dependencyUnavailable",
                                                         "title": "Dependency unavailable", "status": code,
                                                         "detail": "stub", "instance": f"urn:uuid:{uuid.uuid4()}"},
                                                  "application/problem+json"), priority=P_OVERRIDE),
               label="onboarding-fail")


def users_mappings(p, mp, extra_users=()):
    for u in list(p.users) + list(extra_users):
        req_path = re.escape(C.USERSROLES_BASE) + f"(/tier1/v2|/v1)?/users/{u.uid}"
        scen = f"u-{u.uid}"
        if not u.known:
            for method in ("GET", "PUT"):
                mp.add("stubs", _m(method, {"urlPathPattern": req_path},
                                   _json_resp(404, {"type": "about:blank", "title": "Not Found", "status": 404,
                                                    "detail": "user not found", "instance": f"urn:uuid:{uuid.uuid4()}"},
                                              "application/problem+json")))
            continue
        mp.add("stubs", _m("GET", {"urlPathPattern": req_path}, _json_resp(200, user_json(u, u.enabled)),
                           scenario=scen, state="Started"))
        mp.add("stubs", _m("GET", {"urlPathPattern": req_path}, _json_resp(200, user_json(u, False)),
                           scenario=scen, state="disabled"))
        mp.add("stubs", _m("PUT", {"urlPathPattern": req_path}, {"status": 204}, scenario=scen, state="Started",
                           new_state="disabled"))
        mp.add("stubs", _m("PUT", {"urlPathPattern": req_path}, {"status": 204}, scenario=scen, state="disabled"))
        if u.update == "fail":
            mp.add("stubs", _m("PUT", {"urlPathPattern": req_path},
                               _json_resp(503, {"type": "about:blank", "title": "Service Unavailable", "status": 503,
                                                "detail": "stub", "instance": f"urn:uuid:{uuid.uuid4()}"},
                                          "application/problem+json"), priority=P_OVERRIDE),
                   label=f"user-fail:{u.name}")


def agent_request(host):
    return {"urlPathPattern": "(/contract)?/v1/activeContractSummary",
            "headers": {"Host": {"matches": re.escape(host) + "(:[0-9]+)?"}}}


def agent_mappings(p, mp, a, run_id=""):
    b = a.behaviour
    req = agent_request(a.host)
    kind = b["kind"]
    if kind == "none":
        return
    if kind == "summary":
        mp.add("agents", _m("GET", req, _json_resp(200, summary_json(b["agreements"], b["negotiations"]),
                                                   delay=b.get("delay"))), label=f"agent:{a.alias}")
    elif kind == "status":
        code = b["status"]
        kind_name = {401: "authenticationRequired", 403: "accessDenied", 500: "internalError",
                     502: "dependencyUnavailable", 503: "dependencyUnavailable", 504: "dependencyTimeout"}.get(
            code, "internalError")
        if code == 400:
            body = {"type": "about:blank", "title": "Bad Request", "status": 400, "detail": "stub",
                    "instance": f"urn:uuid:{uuid.uuid4()}"}
        else:
            body = cm_problem(kind_name, code)
        mp.add("agents", _m("GET", req, _json_resp(code, body, "application/problem+json")), label=f"agent:{a.alias}")
        POOL.taint(a.host)
    elif kind == "hang":
        mp.add("agents", _m("GET", req, _json_resp(200, summary_json(0, 0), delay=b["ms"])), label=f"agent:{a.alias}")
        POOL.taint(a.host)
    elif kind == "fault":
        mp.add("agents", _m("GET", req, {"fault": b["fault"]}), label=f"agent:{a.alias}")
        POOL.taint(a.host)
    elif kind == "body":
        # deliberately not a valid ActiveContractSummary (OFFB-7/AC7)
        mp.add("agents", _m("GET", req, _json_resp(200, b["body"])), label=f"agent:{a.alias}")
        POOL.taint(a.host)
    elif kind == "timeout-then-ok":
        scen = f"ag-{a.host}-{run_id}-{uuid.uuid4().hex[:6]}"
        mp.add("agents", _m("GET", req, _json_resp(200, summary_json(0, 0), delay=b.get("ms", 12000)),
                            scenario=scen, state="Started", new_state="second"), label=f"agent:{a.alias}")
        mp.add("agents", _m("GET", req, _json_resp(200, summary_json(0, 0)), scenario=scen, state="second"),
               label=f"agent:{a.alias}")
        POOL.taint(a.host)
    else:
        raise AssertionError(f"unknown agent behaviour {b}")


def build(p, run_id=""):
    """All mappings of participant p."""
    for a in p.agents:
        if a.cred_id is None:
            a.cred_id = agent_credential_id(a.host) if a.host in C.AGENT_POOL else fake_credential_id()
    # the agent's latest credential is one of P's credentials (unless the scenario listed them itself)
    for c in p.creds:
        if getattr(c, "link", None) is not None:
            c.cid = c.link.cred_id
    mp = Mappings()
    idp_mappings(p, mp)
    catalogue_mappings(p, mp)
    onboarding_mappings(p, mp)
    users_mappings(p, mp)
    for a in p.agents:
        agent_mappings(p, mp, a, run_id)
    return mp
