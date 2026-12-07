"""Simulated neighbours: builds WireMock mappings for one participant, answering exactly what the
neighbour contracts say (every canned answer is validated against its contract before it is sent),
keeps state with WireMock scenarios, and reads the request journals back."""
import itertools
import json
import re
import time
import uuid
from datetime import datetime, timedelta, timezone

import requests

from . import config, contracts, wm

PSTATUS = ["ACTIVE", "OFFBOARDING", "OFFBOARDED"]
JSON_H = {"Content-Type": "application/json"}
PROBLEM_H = {"Content-Type": "application/problem+json"}


def iso(dt=None):
    dt = dt or datetime.now(timezone.utc)
    return dt.strftime("%Y-%m-%dT%H:%M:%SZ")


def instance():
    return "urn:uuid:" + str(uuid.uuid4())


def d4(prefix, typ, status, title, detail):
    return {"type": "urn:problem-type:simpl:%s:%s" % (prefix, typ), "title": title, "status": status,
            "detail": detail, "instance": instance()}


# ---------------------------------------------------------------- agent pool

_fixture_cache = {}
_pool_counter = itertools.count(0)
_fail_counter = itertools.count(0)
_agent_marks = {}


def pool_host(failure=False):
    size = config.AGENT_POOL_SIZE
    normal = size * 2 // 3
    if failure:
        idx = normal + 1 + (next(_fail_counter) % (size - normal))
    else:
        idx = 1 + (next(_pool_counter) % normal)
    return "agent-%02d.example" % idx


def credential_id_of(host):
    if host not in _fixture_cache:
        r = requests.get("%s/test-fixtures/agent-credential-id/%s" % (config.AGENTS_ADMIN_URL, host), timeout=30)
        if r.status_code != 200 or not r.text.strip():
            raise AssertionError("fixture credential id of %s not available: %s %s" % (host, r.status_code, r.text[:100]))
        _fixture_cache[host] = r.text.strip()
    return _fixture_cache[host]


def host_pattern(host):
    return host.replace(".", "\\.") + "(:[0-9]+)?"


def agent_calls(host):
    reqs = wm.agents().find({"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
                             "headers": {"Host": {"matches": host_pattern(host)}}})
    mark = _agent_marks.get(host, 0)
    return [r for r in reqs if r.get("loggedDate", 0) > mark]


def mark_agent(host):
    reqs = wm.agents().find({"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
                             "headers": {"Host": {"matches": host_pattern(host)}}})
    _agent_marks[host] = max([r.get("loggedDate", 0) for r in reqs] or [0])


# ---------------------------------------------------------------- model

class Agent:
    def __init__(self, alias, host, cred_status="VALID"):
        self.alias = alias
        self.host = host
        self.cred_status = cred_status
        self.credential_id = None  # None: the fixture value of the host
        self.answer = {"kind": "none"}

    def cid(self):
        return self.credential_id or credential_id_of(self.host)


class Cred:
    def __init__(self, status, host=None):
        self.id = "zT" + uuid.uuid4().hex[:30]
        self.status = status
        self.initial = status
        self.host = host
        self.fail_suspend = None   # status code the stub answers to PATCH SUSPENDED
        self.fail_revoke = None
        self.external_revoked = False
        self.delay_revoke = None   # milliseconds the stub waits before it answers a revocation (state changes at once)


class User:
    def __init__(self, enabled=True, org=None):
        self.id = str(uuid.uuid4())
        self.enabled = enabled
        self.known = True
        self.put_fail = None
        self.first = "Anna"
        self.last = "Tester"
        self.username = "u" + uuid.uuid4().hex[:8]
        self.email = self.username + "@acme.example"
        self.roles = ["R1", "R2"]
        self.org = org


class Participant:
    def __init__(self, name, rid):
        self.name = name
        self.rid = rid
        self.id = str(uuid.uuid4())
        self.org = "ACME %s %s" % (rid, name)
        self.email = "legal.%s.%s@acme.example" % (rid, name.lower())
        self.status = "ACTIVE"
        self.is_authority = False
        self.roles = ["PROVIDER", "CONSUMER"]
        self.agents = []
        self.creds = []
        self.recorded = []       # users Onboarding recorded
        self.others = []         # users Onboarding did not record
        self.onboarding = ("ok",)
        self.catalogue = ("count", 0)
        self.read_mode = "ok"
        self.put_offboarding = ("ok",)
        self.put_offboarded = ("ok",)
        self.readback_fails = False
        self.gen = 0
        self.dirty = True
        self.exempt = set()
        self.published = False

    # -- helpers
    def agent(self, alias):
        for a in self.agents:
            if a.alias == alias:
                return a
        raise AssertionError("agent %s of %s is not defined" % (alias, self.name))

    def first_host(self):
        return self.agents[0].host if self.agents else None


# ---------------------------------------------------------------- JSON builders

def _check(p, file_key, schema, value, what):
    if what in p.exempt:
        return
    contracts.check(file_key, schema, value, "stub answer " + what)


def participant_json(p, status):
    body = {
        "id": p.id, "organization": p.org,
        "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\nMFUwEwYHKoZIzj0CAQYIKoZIzj0DAQQDPgAEb2Rysur9oTJVtptNNoGsHOMXW30hGAm9\n-----END PUBLIC KEY-----",
        "isAuthority": p.is_authority,
        "creationTimestamp": "2025-01-20T17:32:28Z", "updateTimestamp": iso(),
        "status": status, "statusChangeTimestamp": iso(),
        "participantRoles": list(p.roles),
        "agents": [{"credentialId": a.cid(), "credentialStatus": a.cred_status, "tier2Fqdn": a.host,
                    "registrationTimestamp": "2025-01-21T14:00:00Z"} for a in p.agents],
    }
    if p.email:
        body["applicantEmail"] = p.email
    _check(p, "idp", "ParticipantResponse", body, "participant")
    return body


def credential_json(p, c, status):
    body = {
        "credentialId": c.id, "status": status, "issuanceDate": "2025-01-21T14:00:00Z",
        "expiryDate": "2070-01-23T14:00:00Z", "lastStatusChangeDate": iso(),
        "participant": {"id": p.id, "organization": p.org,
                        "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\nMFUw\n-----END PUBLIC KEY-----",
                        "creationTimestamp": "2025-01-20T17:32:28Z", "updateTimestamp": iso()},
    }
    _check(p, "idp_pub", "CredentialDetailResponse", body, "credential")
    return body


def credentials_page(p, items, page, status):
    chunk = items[page * 100:(page + 1) * 100]
    path = "/participants/%s/credentials?page=%d&pageSize=100" % (p.id, page)
    body = {"self": path, "page": page, "pageSize": 100, "total": len(items),
            "renew": {"requested": False}, "items": chunk}
    _check(p, "idp_pub", "CredentialsPagedResponse", body, "credential list")
    return body


def user_json(u):
    body = {"id": u.id, "username": u.username, "firstName": u.first, "lastName": u.last, "email": u.email,
            "roles": list(u.roles), "enabled": u.enabled, "federated": False}
    contracts.check("ur", "UpdateUserRequest", body, "stub answer user")
    return body


def agent_summary(a, n):
    body = {"agreements": a, "negotiations": n, "countedAt": iso()}
    contracts.check("cm", "ActiveContractSummary", body, "stub answer contract summary")
    return body


# ---------------------------------------------------------------- mapping builders

def _m(rid, request, response, priority=2, scenario=None, req_state=None, new_state=None):
    m = {"id": str(uuid.uuid4()), "priority": priority, "request": request, "response": response,
         "metadata": {"rid": rid}}
    if scenario:
        m["scenarioName"] = scenario
        if req_state:
            m["requiredScenarioState"] = req_state
        if new_state:
            m["newScenarioState"] = new_state
    return m


def _resp(status, body=None, headers=None, delay=None, fault=None):
    r = {"status": status}
    if fault:
        return {"fault": fault}
    if body is not None:
        r["jsonBody"] = body
        r["headers"] = headers or (PROBLEM_H if status >= 400 else JSON_H)
    if delay:
        r["fixedDelayMilliseconds"] = delay
    return r


def _problem_published(status, title):
    return {"type": "urn:problem-type:simpl:" + title.replace(" ", ""), "title": title, "detail": title, "status": status}


def idp_mappings(p):
    rid, pid, g = p.rid, p.id, p.gen
    base = config.IDP
    out = []
    ppath = "%s/participants/%s" % (base, pid)
    sn = "p-%s-%d" % (pid, g)
    s0 = p.status

    def st(name):
        return "Started" if name == s0 else name

    # reads that fail whatever the state
    rm = p.read_mode
    if rm == "notfound":
        out.append(_m(rid, {"method": "GET", "urlPath": ppath}, _resp(404, _problem_published(404, "Not Found")), priority=1))
    elif rm == "unreachable":
        out.append(_m(rid, {"method": "GET", "urlPath": ppath}, _resp(0, fault="CONNECTION_RESET_BY_PEER"), priority=1))
    elif rm.startswith("status:"):
        code = int(rm.split(":")[1])
        body = d4("identityProvider", "dependencyUnavailable", 503, "Dependency unavailable", "unavailable") if code == 503 \
            else _problem_published(code, "Refused")
        out.append(_m(rid, {"method": "GET", "urlPath": ppath}, _resp(code, body), priority=1))
    if rm != "ok":
        return out + _status_put_only(p)

    reach = PSTATUS[PSTATUS.index(s0):]
    for i, cur in enumerate(reach):
        required = st(cur)
        if p.readback_fails and cur == "ACTIVE":
            out.append(_m(rid, {"method": "GET", "urlPath": ppath}, _resp(200, participant_json(p, cur)), 2, sn, required, "r1"))
            out.append(_m(rid, {"method": "GET", "urlPath": ppath}, _resp(0, fault="CONNECTION_RESET_BY_PEER"), 2, sn, "r1"))
            out.append(_m(rid, {"method": "PUT", "urlPath": ppath + "/status"},
                          _resp(503, d4("identityProvider", "dependencyUnavailable", 503, "Dependency unavailable", "unavailable")), 1, sn, "r1"))
        else:
            out.append(_m(rid, {"method": "GET", "urlPath": ppath}, _resp(200, participant_json(p, cur)), 2, sn, required))
        out.append(_m(rid, {"method": "GET", "urlPath": ppath + "/status"},
                      _resp(200, {"id": pid, "status": cur}), 2, sn, required))
        # idempotent PUT of the status it already has
        if cur != "ACTIVE":
            out.append(_m(rid, {"method": "PUT", "urlPath": ppath + "/status",
                                "bodyPatterns": [{"equalToJson": {"status": cur}}]},
                          _resp(200, participant_json(p, cur)), 2, sn, required))
        if i + 1 < len(reach):
            nxt = reach[i + 1]
            mode = p.put_offboarding if nxt == "OFFBOARDING" else p.put_offboarded
            req = {"method": "PUT", "urlPath": ppath + "/status", "bodyPatterns": [{"equalToJson": {"status": nxt}}]}
            kind = mode[0]
            if kind == "ok":
                out.append(_m(rid, req, _resp(200, participant_json(p, nxt)), 2, sn, required, nxt))
            elif kind == "status":
                code = mode[1]
                body = d4("identityProvider", "invalidState" if code == 409 else "dependencyUnavailable", code,
                          "Invalid state" if code == 409 else "Dependency unavailable", "refused")
                out.append(_m(rid, req, _resp(code, body), 1, sn, required))
            elif kind == "delay_apply":
                out.append(_m(rid, req, _resp(200, participant_json(p, nxt), delay=mode[1]), 2, sn, required, nxt))
            # kind 'fail_only' etc. handled above
        # invalid transition: refuse (defence)
    return out


def _status_put_only(p):
    return []


def credentials_all(p, items):
    """One body with every credential (the stub extension of E116 filters by status and pages it itself)."""
    for k in range((len(items) + 99) // 100):
        credentials_page(p, items, k, None)          # each chunk of 100 must be a valid page
    return {"self": "/participants/%s/credentials?page=0&pageSize=100" % p.id, "page": 0, "pageSize": 100,
            "total": len(items), "renew": {"requested": False}, "items": items}


def cred_mappings(p):
    """The test sets the starting status of every credential in one unfiltered list. The stub of the stack
    (E116) keeps the status each PATCH changed and answers lists and reads from it; a failing PATCH or a
    credential revoked by someone else is set here as a mapping of higher priority."""
    rid, pid = p.rid, p.id
    base = config.IDP
    items = [credential_json(p, c, c.initial) for c in p.creds]
    out = [_m(rid, {"method": "GET", "urlPath": "%s/participants/%s/credentials" % (base, pid)},
              _resp(200, credentials_all(p, items)), 3)]
    for c, j in zip(p.creds, items):
        cp = "%s/credentials/%s" % (base, c.id)
        out.append(_m(rid, {"method": "GET", "urlPath": cp}, _resp(200, j), 3))
        if c.fail_suspend:
            out.append(_m(rid, {"method": "PATCH", "urlPath": cp, "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": "SUSPENDED"}}]},
                          _resp(c.fail_suspend, _fail_body(c.fail_suspend)), 1))
        if c.fail_revoke == "hang":
            out.append(_m(rid, {"method": "PATCH", "urlPath": cp, "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": "REVOKED"}}]},
                          _resp(200, credential_json(p, c, "REVOKED"), delay=90000), 1))
        elif c.fail_revoke:
            out.append(_m(rid, {"method": "PATCH", "urlPath": cp, "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": "REVOKED"}}]},
                          _resp(c.fail_revoke, _fail_body(c.fail_revoke)), 1))
        elif c.delay_revoke:
            out.append(_m(rid, {"method": "PATCH", "urlPath": cp, "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": "REVOKED"}}]},
                          _resp(200, credential_json(p, c, "REVOKED"), delay=c.delay_revoke), 3))
        if c.external_revoked:
            out.append(_m(rid, {"method": "GET", "urlPath": cp}, _resp(200, credential_json(p, c, "REVOKED")), 1))
            out.append(_m(rid, {"method": "PATCH", "urlPath": cp}, _resp(200, credential_json(p, c, "REVOKED")), 1))
    return out


def _fail_body(code):
    if code == 503:
        return d4("identityProvider", "dependencyUnavailable", 503, "Dependency unavailable", "unavailable")
    return _problem_published(code, "Refused")


def other_mappings(p):
    rid, pid = p.rid, p.id
    out = []
    # Catalogue
    cp = "%s/participants/%s/activeResourceDescriptionSummary" % (config.CATALOGUE, pid)
    kind = p.catalogue[0]
    if kind == "count":
        body = {"participantId": pid, "active": p.catalogue[1], "countedAt": iso()}
        contracts.check("cat", "ActiveResourceDescriptionSummary", body, "stub answer catalogue")
        out.append(_m(rid, {"method": "GET", "urlPath": cp}, _resp(200, body)))
    elif kind == "status":
        code = p.catalogue[1]
        typ = {409: "invalidState", 503: "dependencyUnavailable", 500: "internalError"}.get(code, "internalError")
        body = {"type": "urn:problem-type:simpl:catalogue:" + typ, "title": typ, "status": code, "detail": typ, "instance": instance()}
        contracts.check("cat", "Problem", body, "stub answer catalogue problem")
        out.append(_m(rid, {"method": "GET", "urlPath": cp}, _resp(code, body)))
    elif kind == "never":
        body = {"participantId": pid, "active": 0, "countedAt": iso()}
        out.append(_m(rid, {"method": "GET", "urlPath": cp}, _resp(200, body, delay=15000)))
    # Onboarding (decision D105)
    op = "%s/participants/%s/tier1Users" % (config.ONBOARDING, pid)
    if p.onboarding[0] == "ok":
        out.append(_m(rid, {"method": "GET", "urlPath": op},
                      _resp(200, {"participantId": pid, "userIds": [u.id for u in p.recorded], "recordedBy": "ONBOARDING"})))
    elif p.onboarding[0] == "status":
        code = p.onboarding[1]
        out.append(_m(rid, {"method": "GET", "urlPath": op}, _resp(code, d4("onboarding", "dependencyUnavailable", code, "Dependency unavailable", "unavailable"))))
    # Users and Roles
    for u in p.recorded + p.others:
        up = "%s/users/%s" % (config.USERSROLES, u.id)
        sn = "u-%s-%d" % (u.id, p.gen)
        if not u.known:
            out.append(_m(rid, {"method": "GET", "urlPath": up}, _resp(404, _problem_published(404, "Not Found")), 1))
            out.append(_m(rid, {"method": "PUT", "urlPath": up}, _resp(404, _problem_published(404, "Not Found")), 1))
            continue
        if u.put_fail:
            out.append(_m(rid, {"method": "PUT", "urlPath": up}, _resp(u.put_fail, _problem_published(u.put_fail, "Failure")), 1))
        for state, enabled in (("Started", u.enabled), ("disabled", False)):
            u2 = User.__new__(User)
            u2.__dict__.update(u.__dict__)
            u2.enabled = enabled
            out.append(_m(rid, {"method": "GET", "urlPath": up}, _resp(200, user_json(u2)), 2, sn, state))
        put = {"method": "PUT", "urlPath": up, "bodyPatterns": [{"matchesJsonPath": {"expression": "$.enabled", "equalTo": "false"}}]}
        out.append(_m(rid, put, {"status": 204}, 2, sn, "Started", "disabled"))
        out.append(_m(rid, put, {"status": 204}, 2, sn, "disabled", "disabled"))
    return out


def agent_mappings(p):
    rid = p.rid
    out = []
    for a in p.agents:
        ans = a.answer
        k = ans["kind"]
        if k == "none":
            continue
        req = {"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
               "headers": {"Host": {"matches": host_pattern(a.host)}}}
        sn = "a-%s-%s-%d" % (a.host, rid, p.gen)
        if k == "summary":
            out.append(_m(rid, req, _resp(200, agent_summary(ans["agreements"], ans["negotiations"]))))
        elif k == "status":
            code = ans["code"]
            typ = {401: "authenticationRequired", 403: "accessDenied", 500: "internalError", 503: "dependencyUnavailable", 504: "dependencyTimeout"}.get(code)
            if typ:
                body = {"type": "urn:problem-type:simpl:contractManager:" + typ, "title": typ, "status": code, "detail": typ, "instance": instance()}
                contracts.check("cm", "Problem", body, "stub answer contract problem")
                out.append(_m(rid, req, _resp(code, body)))
            else:
                out.append(_m(rid, req, {"status": code}))
        elif k == "never":
            out.append(_m(rid, req, _resp(200, agent_summary(0, 0), delay=15000)))
        elif k == "reset":
            out.append(_m(rid, req, {"fault": "CONNECTION_RESET_BY_PEER"}))
        elif k == "bad":
            out.append(_m(rid, req, {"status": 200, "headers": JSON_H, "body": json.dumps(ans["body"])}))
        elif k == "slow":   # valid answer after a delay shorter than the call time limit
            out.append(_m(rid, req, _resp(200, agent_summary(ans["agreements"], ans["negotiations"]), delay=ans["delay"])))
        elif k == "timeout_then":
            out.append(_m(rid, req, _resp(200, agent_summary(0, 0), delay=12000), 2, sn, "Started", "second"))
            out.append(_m(rid, req, _resp(200, agent_summary(ans["agreements"], ans["negotiations"])), 2, sn, "second", "second"))
    return out


def publish(p):
    """Register the neighbour answers for the participant (replaces earlier ones of the same participant)."""
    p.gen += 1
    wm.stubs().remove_by_metadata(p.rid + ":" + p.name)  # no-op on first publish
    maps = idp_mappings(p) + cred_mappings(p) + other_mappings(p)
    amaps = agent_mappings(p)
    for m in maps + amaps:
        m["metadata"] = {"rid": p.rid, "owner": p.rid + ":" + p.name}
    # remove earlier generation of this participant by owner
    wm.stubs().s.post(wm.stubs().base + "/mappings/remove-by-metadata",
                      json={"matchesJsonPath": {"expression": "$.owner", "equalTo": p.rid + ":" + p.name}}, timeout=60)
    wm.agents().s.post(wm.agents().base + "/mappings/remove-by-metadata",
                       json={"matchesJsonPath": {"expression": "$.owner", "equalTo": p.rid + ":" + p.name}}, timeout=60)
    wm.stubs().import_mappings(maps)
    if amaps:
        wm.agents().import_mappings(amaps)
    for a in p.agents:
        mark_agent(a.host)
    p.dirty = False
    p.published = True


def _read_credentials(p):
    """Ask the stub for the status of every credential (probe requests carry X-Test-Probe)."""
    seen = {}
    for st in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
        page = 0
        while True:
            r = requests.get("%s%s/participants/%s/credentials" % (config.STUBS_URL, config.IDP, p.id),
                             params={"status": st, "page": page, "pageSize": 100},
                             headers={"X-Test-Probe": "1"}, timeout=30)
            if r.status_code != 200:
                return False
            j = r.json()
            for i in j.get("items", []):
                seen[i["credentialId"]] = st
            if (page + 1) * 100 >= j.get("total", 0):
                break
            page += 1
    changed = False
    for c in p.creds:
        st = seen.get(c.id)
        if st and c.initial != st:
            c.initial = st
            c.status = st
            changed = True
    return changed


def sync(p):
    """Read the states the service caused in the stub back into the model."""
    if not p.published:
        return
    sc = wm.stubs().scenarios()
    changed = False
    st = sc.get("p-%s-%d" % (p.id, p.gen))
    if st and st != "Started" and st in PSTATUS and st != p.status:
        p.status = st
        changed = True
    if p.creds and _read_credentials(p):
        changed = True
    for u in p.recorded + p.others:
        s = sc.get("u-%s-%d" % (u.id, p.gen))
        if s == "disabled" and u.enabled:
            u.enabled = False
            changed = True
    if changed:
        p.dirty = True


# ---------------------------------------------------------------- journals

def _body(r):
    try:
        return json.loads(r.get("body") or "null")
    except Exception:
        return None


def idp_events(p, since=True):
    evs = []
    for r in wm.stubs().find({"urlPathPattern": "%s/participants/%s(/.*)?" % (config.IDP, p.id)}):
        if wm.header(r, "X-Test-Probe"):
            continue
        path = r["url"].split("?")[0]
        e = {"t": r["loggedDate"], "method": r["method"], "req": r}
        if path.endswith("/status") and r["method"] == "PUT":
            e.update(kind="PUT_STATUS", status=(_body(r) or {}).get("status"))
        elif path.endswith("/status"):
            e.update(kind="GET_STATUS")
        elif "/credentials" in path:
            qs = r["url"].split("?", 1)[1] if "?" in r["url"] else ""
            e.update(kind="LIST", query=dict(x.split("=", 1) for x in qs.split("&") if "=" in x))
        else:
            e.update(kind="GET_P")
        evs.append(e)
    ids = [c.id for c in p.creds]
    if ids:
        pat = "%s/credentials/(%s)" % (config.IDP, "|".join(re.escape(i) for i in ids))
        for r in wm.stubs().find({"urlPathPattern": pat}):
            cid = r["url"].split("?")[0].rsplit("/", 1)[1]
            e = {"t": r["loggedDate"], "method": r["method"], "req": r, "cid": cid}
            if r["method"] == "PATCH":
                b = _body(r) or {}
                e.update(kind="PATCH", status=b.get("status"), reason=b.get("reason"))
            else:
                e.update(kind="GET_CRED")
            evs.append(e)
    evs.sort(key=lambda e: e["t"])
    return evs[getattr(p, "mark", 0):] if since else evs


def ur_events(p, since=True):
    evs = []
    ids = [u.id for u in p.recorded + p.others]
    if ids:
        pat = "%s/users/(%s)" % (config.USERSROLES, "|".join(ids))
        for r in wm.stubs().find({"urlPathPattern": pat}):
            uid = r["url"].split("?")[0].rsplit("/", 1)[1]
            evs.append({"t": r["loggedDate"], "method": r["method"], "uid": uid, "req": r, "body": _body(r)})
    evs.sort(key=lambda e: e["t"])
    return evs[getattr(p, "ur_mark", 0):] if since else evs


def simple_events(url_path):
    return wm.stubs().find({"urlPath": url_path})


def count_prefix(prefix):
    return wm.stubs().count({"urlPathPattern": prefix + ".*"})


PREFIXES = [config.IDP, config.CATALOGUE, config.ONBOARDING, config.USERSROLES]


def snapshot_counts(parts=None):
    """Calls per participant of the scenario (its id in the path, its users, its agent hosts), never global
    counters, so a job or another backend cannot disturb an unrelated scenario."""
    snap = {}
    for p in (parts or {}).values():
        if not p.published:
            continue
        snap["stubs:" + p.id] = wm.stubs().count({"urlPathPattern": ".*" + p.id + ".*"})
        for u in p.recorded + p.others:
            snap["user:" + u.id] = wm.stubs().count({"urlPathPattern": ".*" + u.id + ".*"})
        for ag in p.agents:
            snap["agent:" + ag.host] = len(agent_calls_all(ag.host))
    return snap


def agent_calls_all(host):
    return wm.agents().find({"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
                             "headers": {"Host": {"matches": host_pattern(host)}}})
