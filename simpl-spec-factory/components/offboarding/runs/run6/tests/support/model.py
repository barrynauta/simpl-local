"""The participant model: one object per participant a scenario creates, and the stub mappings built from it.

Stub mappings are per participant id (E102). The Identity Provider stub keeps the participant status and every
credential status the service sets (E113, E116, E124): WireMock scenarios, one per participant (status) and one
per participant (credentials, states are the status letters of all credentials). Failures are separate
priority-1 mappings, so they can be switched off without resetting the kept state.
"""
import copy
import random
import re
import time

import requests

from . import config, contracts
from .util import new_cred_id, new_uuid, RUN_ID
from .wm import WM

STUBS = WM(config.STUBS_URL)
AGENTS = WM(config.AGENTS_ADMIN_URL)
TS = "2026-01-01T00:00:00.000Z"
TS_FUTURE = "2036-01-01T00:00:00.000Z"
PROBE_HEADER = "X-Test-Probe"

_pool_idx = [random.randint(0, len(config.AGENT_POOL) - 1)]
BURNED = set()
_fixture = {}


def alloc_host():
    for _ in range(len(config.AGENT_POOL)):
        h = config.AGENT_POOL[_pool_idx[0] % len(config.AGENT_POOL)]
        _pool_idx[0] += 1
        if h not in BURNED:
            return h
    raise AssertionError("agent host pool exhausted (every host is burned)")


def fixture_cred_id(host):
    if host not in _fixture:
        r = requests.get("%s/test-fixtures/agent-credential-id/%s" % (config.AGENTS_ADMIN_URL, host), timeout=20)
        if r.status_code != 200:
            raise AssertionError("agent credential id fixture for %s answered %s" % (host, r.status_code))
        val = None
        try:
            j = r.json()
            if isinstance(j, dict):
                val = j.get("credentialId") or j.get("id") or next((v for v in j.values() if isinstance(v, str)), None)
            elif isinstance(j, str):
                val = j
        except Exception:
            pass
        _fixture[host] = (val or r.text).strip().strip('"')
    return _fixture[host]


def problem_body(api, type_, status, detail="stub answer"):
    return {"type": "urn:problem-type:simpl:%s:%s" % (api, type_), "title": type_, "status": status,
            "detail": detail, "instance": "urn:uuid:" + new_uuid()}


def resp(status=200, body=None, delay=None, problem=False, fault=None):
    if fault:
        return {"fault": fault}
    r = {"status": status}
    if body is not None:
        r["jsonBody"] = body
        r["headers"] = {"Content-Type": "application/problem+json" if problem else "application/json"}
    if delay:
        r["fixedDelayMilliseconds"] = delay
    return r


def mapping(method, path_regex, response, query=None, body_eq=None, headers=None, priority=5, scenario=None,
            state="Started", new_state=None):
    req = {"method": method, "urlPathPattern": path_regex}
    if query:
        req["queryParameters"] = query
    if body_eq:
        req["bodyPatterns"] = [{"matchesJsonPath": {"expression": k, "equalTo": v}} for k, v in body_eq.items()]
    if headers:
        req["headers"] = headers
    m = {"id": new_uuid(), "priority": priority, "request": req, "response": response}
    if scenario:
        m["scenarioName"] = scenario
        m["requiredScenarioState"] = state
        if new_state:
            m["newScenarioState"] = new_state
    return m


class Cred:
    def __init__(self, name, status="VALID", agent=None, cid=None):
        self.name = name
        self.status = status
        self.agent = agent
        self.id = cid or new_cred_id()
        self.fail = {}          # target status -> http status code, or "hold"
        self.slow = {}          # target status -> milliseconds the (successful) answer is delayed
        self.read_revoked = False


class Agent:
    def __init__(self, alias, host, cm=None, cred_id=None):
        self.alias = alias
        self.host = host
        self.cm = cm            # None: no answer set (the agent host answers 404, D108)
        self.cred_id = cred_id or fixture_cred_id(host)
        self.fqdn_in_idp = host


class User:
    def __init__(self, name, enabled=True, recorded=True):
        self.name = name
        self.id = new_uuid()
        self.enabled = enabled
        self.recorded = recorded
        self.missing = False     # Users and Roles answers 404
        self.fail_put = None
        self.username = "user-" + self.id[:8]
        self.first = "First"
        self.last = "Last"
        self.email = "u-%s@example.org" % self.id[:8]
        self.roles = ["T1UAR_M", "ONBOARDER_M"]

    def body(self, enabled=None):
        return {"id": self.id, "username": self.username, "firstName": self.first, "lastName": self.last,
                "email": self.email, "roles": list(self.roles),
                "enabled": self.enabled if enabled is None else enabled, "federated": False}


class Participant:
    def __init__(self, alias="P", pid=None):
        self.alias = alias
        self.id = pid or new_uuid()
        self.org = "Org %s %s" % (alias, self.id[:6])
        self.email = "legal-%s@acme.example" % self.id[:8]
        self.is_authority = False
        self.roles = ["CONSUMER"]
        self.status = "ACTIVE"
        self.agents = []
        self.creds = []
        self.users = []
        self.catalogue = None      # None: no answer set; dict: see build_catalogue
        self.onboarding = "auto"   # "auto": the recorded users; int: that failure status
        self.onboarding_delay = None
        self.offboarded_delay = None  # ms; holds the PUT status OFFBOARDED answer (store-loss scenario, run 6 fix)  # ms; delays the Onboarding answer, which comes after the first PATCH (run 6 fix)
        self.idp_known = True
        self.read_fail = None      # status code for every read of the participant (and its status)
        self.put_fail = {}         # status -> code or "hold"
        self.readback_fails = False
        self.groups = {}
        self.dirty = set()
        self.installed = False
        self.extra_ids = []
        self.burn_hosts = False

    # ---------------------------------------------------------------- model
    def add_agent(self, alias, cm="ok", host=None, cred_id=None):
        host = host or alloc_host()
        if cm == "ok":
            cm = {"agreements": 0, "negotiations": 0}
        a = Agent(alias, host, cm, cred_id)
        self.agents.append(a)
        self.dirty.add("agents")
        return a

    def agent(self, alias):
        for a in self.agents:
            if a.alias == alias:
                return a
        raise AssertionError("no agent '%s' of %s" % (alias, self.alias))

    def cred(self, name):
        for c in self.creds:
            if c.name == name:
                return c
        raise AssertionError("no credential '%s' of %s" % (name, self.alias))

    def user(self, name):
        for u in self.users:
            if u.name == name:
                return u
        raise AssertionError("no Tier 1 user '%s' of %s" % (name, self.alias))

    def default_creds(self):
        """One VALID credential per agent: the agent's server certificate credential."""
        self.creds = [Cred(a.alias, "VALID", a.alias, a.cred_id) for a in self.agents]

    def set_creds(self, rows):
        """rows: (name, status, agent alias). A credential named like its agent is the agent's certificate one."""
        self.creds = []
        used = set()
        for name, status, alias in rows:
            cid = None
            if alias:
                ag = self.agent(alias)
                if (name == alias or alias not in used) and alias not in used:
                    cid = ag.cred_id
                    used.add(alias)
            self.creds.append(Cred(name, status, alias, cid))

    def agents_body(self):
        out = []
        for a in self.agents:
            latest = None
            for c in self.creds:
                if c.agent == a.alias and c.id == a.cred_id:
                    latest = c
            if latest is None:
                for c in self.creds:
                    if c.agent == a.alias:
                        latest = c
            out.append({"credentialId": a.cred_id, "credentialStatus": latest.status if latest else "VALID",
                        "tier2Fqdn": a.fqdn_in_idp, "registrationTimestamp": TS})
        return out

    def participant_body(self, status):
        b = {"id": self.id, "organization": self.org,
             "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\nMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE\n-----END PUBLIC KEY-----\n",
             "isAuthority": self.is_authority, "status": status, "statusChangeTimestamp": TS,
             "participantRoles": list(self.roles), "agents": self.agents_body(),
             "creationTimestamp": TS, "updateTimestamp": TS}
        if self.email:
            b["applicantEmail"] = self.email
        return contracts.stub_check("idp", "ParticipantResponse", b, "participant " + self.alias)

    def status_body(self, status):
        return contracts.stub_check("idp", "ParticipantStatusResponse", {"id": self.id, "status": status}, "status")

    # ---------------------------------------------------------------- builders
    @property
    def _idp(self):
        return re.escape(config.IDP_BASE)

    def build_idp(self):
        pid = self.id
        sc = "st-" + pid
        ms = []
        if not self.idp_known:
            ms.append(mapping("GET", "%s/participants/%s" % (self._idp, pid),
                              resp(404, problem_body("identityProvider", "resourceNotFound", 404), problem=True)))
            ms.append(mapping("GET", "%s/participants/%s/status" % (self._idp, pid),
                              resp(404, problem_body("identityProvider", "resourceNotFound", 404), problem=True)))
            return ms
        init = self.status
        for state, shown in (("Started", init), ("OFFBOARDING", "OFFBOARDING"), ("OFFBOARDED", "OFFBOARDED")):
            ms.append(mapping("GET", "%s/participants/%s" % (self._idp, pid), resp(200, self.participant_body(shown)),
                              scenario=sc, state=state))
            ms.append(mapping("GET", "%s/participants/%s/status" % (self._idp, pid), resp(200, self.status_body(shown)),
                              scenario=sc, state=state))
        put = "%s/participants/%s/status" % (self._idp, pid)
        ms.append(mapping("PUT", put, resp(200, self.participant_body("OFFBOARDING")), body_eq={"$.status": "OFFBOARDING"},
                          scenario=sc, state="Started", new_state="OFFBOARDING"))
        ms.append(mapping("PUT", put, resp(200, self.participant_body("OFFBOARDING")), body_eq={"$.status": "OFFBOARDING"},
                          scenario=sc, state="OFFBOARDING"))
        for st in ("OFFBOARDING", "Started"):
            if st == "Started" and init != "OFFBOARDING":
                continue
            ms.append(mapping("PUT", put, resp(200, self.participant_body("OFFBOARDED"), delay=self.offboarded_delay),
                              body_eq={"$.status": "OFFBOARDED"}, scenario=sc, state=st, new_state="OFFBOARDED"))
        ms.append(mapping("PUT", put, resp(200, self.participant_body("OFFBOARDED")), body_eq={"$.status": "OFFBOARDED"},
                          scenario=sc, state="OFFBOARDED"))
        # a change made by someone else (the test), allowed from the start state only with the test header
        force = {"X-Test-Force": {"equalTo": "1"}}
        for target in ("OFFBOARDING", "OFFBOARDED"):
            ms.append(mapping("PUT", put, resp(200, self.participant_body(target)), body_eq={"$.status": target}, headers=force,
                              priority=2, scenario=sc, state="Started", new_state=target))
        return ms

    def build_idp_fail(self):
        pid = self.id
        ms = []
        put = "%s/participants/%s/status" % (self._idp, pid)
        if self.read_fail:
            for suffix in ("", "/status"):
                ms.append(mapping("GET", "%s/participants/%s%s" % (self._idp, pid, suffix),
                                  resp(self.read_fail, problem_body("identityProvider", "dependencyUnavailable", self.read_fail),
                                       problem=True), priority=1))
        for st, code in self.put_fail.items():
            if isinstance(code, tuple):      # ("applied", ms): the change is made, the answer comes late
                froms = ["Started"] if st == "OFFBOARDING" else ["OFFBOARDING"] + (["Started"] if self.status == "OFFBOARDING" else [])
                for fr in froms:
                    ms.append(mapping("PUT", put, resp(200, self.participant_body(st), delay=code[1]), body_eq={"$.status": st},
                                      priority=1, scenario="st-" + pid, state=fr, new_state=st))
                continue
            if code == "hold":
                r = resp(200, self.participant_body(st), delay=120000)
            else:
                r = resp(code, problem_body("identityProvider", "invalidState" if code == 409 else "dependencyUnavailable", code),
                         problem=True)
            ms.append(mapping("PUT", put, r, body_eq={"$.status": st}, priority=1))
        if self.readback_fails:
            sc = "rb-" + pid
            ms.append(mapping("PUT", put, resp(500, problem_body("identityProvider", "internalError", 500), problem=True),
                              body_eq={"$.status": "OFFBOARDING"}, priority=1, scenario=sc, state="Started", new_state="put"))
            for suffix in ("", "/status"):
                ms.append(mapping("GET", "%s/participants/%s%s" % (self._idp, pid, suffix),
                                  resp(503, problem_body("identityProvider", "dependencyUnavailable", 503), problem=True),
                                  priority=1, scenario=sc, state="put"))
        return ms

    def cred_item(self, c, status):
        return {"credentialId": c.id, "status": status, "lastStatusChangeDate": TS, "issuanceDate": TS,
                "expiryDate": TS_FUTURE, "content": "-----BEGIN CERTIFICATE-----\nMIIB\n-----END CERTIFICATE-----\n",
                "participant": {"id": self.id, "organization": self.org, "creationTimestamp": TS, "updateTimestamp": TS}}

    def _list_body(self, items):
        b = {"pageSize": 100, "page": 0, "total": len(items), "items": items, "renew": {"requested": False}}
        return contracts.stub_check("idp-pub", "CredentialsPagedResponse", b, "credential list")

    def build_creds(self):
        pid, cs = self.id, self.creds
        full = {"V": "VALID", "S": "SUSPENDED", "R": "REVOKED", "E": "EXPIRED"}
        init = tuple(c.status[0] for c in cs)
        stateful = len(cs) <= 3
        sc = "cr-" + pid
        states = {init}
        trans = {}
        if stateful:
            todo = [init]
            while todo:
                s = todo.pop()
                for i, ch in enumerate(s):
                    nxt = []
                    if ch == "V":
                        nxt.append(("SUSPENDED", "S"))
                        nxt.append(("REVOKED", "R"))
                    elif ch == "S":
                        nxt.append(("REVOKED", "R"))
                    for tgt, letter in nxt:
                        t = s[:i] + (letter,) + s[i + 1:]
                        trans[(s, i, tgt)] = t
                        if t not in states:
                            states.add(t)
                            todo.append(t)

        def name(s):
            return "Started" if s == init else "".join(s)

        ms = []
        lp = "%s/participants/%s/credentials" % (self._idp, pid)
        for s in states:
            for letter, st in full.items():
                if not stateful and letter == "S":
                    items = [self.cred_item(c, st) for i, c in enumerate(cs) if s[i] in "VS"]   # the view after the suspension
                elif not stateful and letter == "V":
                    items = [self.cred_item(c, st) for i, c in enumerate(cs) if s[i] == "V"]
                else:
                    items = [self.cred_item(c, st) for i, c in enumerate(cs) if s[i] == letter]
                if len(items) <= 100:
                    ms.append(mapping("GET", lp, resp(200, self._list_body(items)), query={"status": {"equalTo": st}},
                                      scenario=sc, state=name(s)))
                else:
                    pages = [items[k:k + 100] for k in range(0, len(items), 100)]
                    for pg, chunk in enumerate(pages):
                        body = self._list_body(chunk)
                        body["page"] = pg
                        q = {"status": {"equalTo": st}, "page": {"equalTo": str(pg)}}
                        ms.append(mapping("GET", lp, resp(200, body), query=q, scenario=sc, state=name(s)))
                        if pg == 0:
                            ms.append(mapping("GET", lp, resp(200, body), query={"status": {"equalTo": st}, "page": {"absent": True}},
                                              scenario=sc, state=name(s)))
            allbody = self._list_body([self.cred_item(c, full[s[i]]) for i, c in enumerate(cs)])
            ms.append(mapping("GET", lp, resp(200, allbody), query={"status": {"absent": True}}, scenario=sc, state=name(s)))
            for i, c in enumerate(cs):
                shown = "SUSPENDED" if (not stateful and s[i] == "V") else full[s[i]]
                one = contracts.stub_check("idp-pub", "CredentialResponse", self.cred_item(c, shown), "credential")
                ms.append(mapping("GET", "%s/credentials/%s" % (self._idp, c.id), resp(200, one), scenario=sc, state=name(s)))
                for tgt in ("SUSPENDED", "REVOKED"):
                    t = trans.get((s, i, tgt))
                    if t is not None:
                        newc = self.cred_item(c, tgt)
                        ms.append(mapping("PATCH", "%s/credentials/%s" % (self._idp, c.id), resp(200, newc, delay=c.slow.get(tgt)),
                                          body_eq={"$.status": tgt}, scenario=sc, state=name(s), new_state=name(t)))
                    else:
                        ms.append(mapping("PATCH", "%s/credentials/%s" % (self._idp, c.id), resp(200, self.cred_item(c, full[s[i]])),
                                          body_eq={"$.status": tgt}, scenario=sc, state=name(s)))
        if not stateful:
            # no kept state: every PATCH answers success (used for stopped attempts with many agents, and the paging case)
            pass
        return ms

    def build_creds_fail(self):
        ms = []
        for c in self.creds:
            for tgt, code in c.fail.items():
                path = "%s/credentials/%s" % (self._idp, c.id)
                if tgt == "READ":      # the read of the credential before its revocation (D136)
                    ms.append(mapping("GET", path, resp(code, problem_body("identityProvider", "dependencyUnavailable", code),
                                                        problem=True), priority=1))
                    continue
                if code == "hold":
                    r = resp(200, self.cred_item(c, tgt), delay=120000)
                else:
                    r = resp(code, problem_body("identityProvider", "dependencyUnavailable", code), problem=True)
                ms.append(mapping("PATCH", path, r, body_eq={"$.status": tgt}, priority=1))
            if c.read_revoked:
                r = resp(200, self.cred_item(c, "REVOKED"))
                r["headers"]["X-Stub-Fixed"] = "1"  # the stateful extension leaves this answer alone (run 6 fix)
                ms.append(mapping("GET", "%s/credentials/%s" % (self._idp, c.id), r, priority=1))
        return ms

    def build_catalogue(self):
        c = self.catalogue
        if c is None:
            return []
        path = "%s/participants/%s/activeResourceDescriptionSummary" % (re.escape(config.CATALOGUE_BASE), self.id)
        if "active" in c and not c.get("bad"):
            body = contracts.stub_check("catalogue", "ActiveResourceDescriptionSummary",
                                        {"participantId": self.id, "active": c["active"], "countedAt": TS}, "catalogue")
            r = resp(200, body, delay=c.get("delay"))
        elif c.get("bad"):
            r = resp(200, {"participantId": self.id, "active": -1, "countedAt": TS})
        elif c.get("fault"):
            r = resp(fault=c["fault"])
        elif c.get("delay"):
            r = resp(200, {"participantId": self.id, "active": 0, "countedAt": TS}, delay=c["delay"])
        else:
            st = c["status"]
            typ = {409: "invalidState", 503: "dependencyUnavailable", 500: "internalError", 401: "authenticationRequired",
                   403: "accessDenied", 404: "invalidState"}.get(st, "internalError")
            r = resp(st, problem_body("catalogue", typ, st), problem=True)
        return [mapping("GET", path, r)]

    def build_onboarding(self):
        path = "/onboarding(/v1)?(/v1)?/participants/%s/tier1Users" % self.id
        if self.onboarding == "auto":
            body = {"participantId": self.id, "userIds": [u.id for u in self.users if u.recorded], "recordedBy": "ONBOARDING"}
            return [mapping("GET", path, resp(200, body, delay=self.onboarding_delay))]
        return [mapping("GET", path, resp(self.onboarding, problem_body("onboarding", "dependencyUnavailable", self.onboarding),
                                          problem=True))]

    def _upath(self, u):
        return "%s(/tier1/v2)?(/v1)?/users/%s" % (re.escape(config.USERSROLES_BASE), u.id)

    def build_users(self):
        ms = []
        for u in self.users:
            sc = "us-" + u.id
            if u.missing:
                for m in ("GET", "PUT"):
                    ms.append(mapping(m, self._upath(u), resp(404, problem_body("usersRoles", "resourceNotFound", 404), problem=True)))
                continue
            for state, en in (("Started", u.enabled), ("disabled", False)):
                body = contracts_user(u.body(en))
                ms.append(mapping("GET", self._upath(u), resp(200, body), scenario=sc, state=state))
            ms.append(mapping("PUT", self._upath(u), resp(204), body_eq={"$.enabled": "false"}, scenario=sc, state="Started",
                              new_state="disabled"))
            ms.append(mapping("PUT", self._upath(u), resp(204), body_eq={"$.enabled": "false"}, scenario=sc, state="disabled"))
        return ms

    def build_users_fail(self):
        ms = []
        for u in self.users:
            if u.fail_put:
                ms.append(mapping("PUT", self._upath(u), resp(u.fail_put, problem_body("usersRoles", "dependencyUnavailable", u.fail_put),
                                                              problem=True), priority=1))
        return ms

    def build_agents(self):
        ms = []
        for a in self.agents:
            if a.cm is None:
                continue
            ms.extend(agent_mappings(a.host, a.cm))
        return ms

    # ---------------------------------------------------------------- install / sync
    STATEFUL = ("idp", "creds", "users")

    def _builders(self):
        return {"idp": (STUBS, self.build_idp), "idp.fail": (STUBS, self.build_idp_fail),
                "creds": (STUBS, self.build_creds), "creds.fail": (STUBS, self.build_creds_fail),
                "catalogue": (STUBS, self.build_catalogue), "onb": (STUBS, self.build_onboarding),
                "users": (STUBS, self.build_users), "users.fail": (STUBS, self.build_users_fail),
                "agents": (AGENTS, self.build_agents)}

    def _push(self, group):
        wm, fn = self._builders()[group]
        old = self.groups.get(group)
        if old:
            old[0].remove(old[1])
        ms = fn()
        for m in ms:
            m["metadata"] = {"owner": self.id}
        wm.add(ms)
        self.groups[group] = (wm, [m["id"] for m in ms])

    def sync(self):
        if not self.installed:
            for g in self._builders():
                self._push(g)
            self.installed = True
            self.dirty.clear()
            return
        for g in list(self.dirty):
            if g in self.STATEFUL:
                continue
            self._push(g)
        self.dirty.clear()

    def touch(self, *groups):
        self.dirty.update(groups)

    def cleanup(self):
        if any(wm is STUBS for wm, _ in self.groups.values()):
            if not STUBS.remove_by_owner(self.id):
                for g, (wm, ids) in list(self.groups.items()):
                    if wm is STUBS:
                        wm.remove(ids)
        for g, (wm, ids) in list(self.groups.items()):
            if wm is AGENTS:
                wm.remove(ids)
        # Also by owner: a mapping not recorded in a group stayed behind on a pooled agent host and answered for the
        # next participant that got the host (run 6 fix, x_ui.feature:321 setup got COMPLETED instead of STOPPED).
        if any(wm is AGENTS for wm, _ in self.groups.values()):
            AGENTS.remove_by_owner(self.id)
        self.groups = {}
        for h in ([a.host for a in self.agents] if self.burn_hosts else []):
            BURNED.add(h)

    # ---------------------------------------------------------------- journals
    def ids_regex(self):
        ids = [self.id] + [c.id for c in self.creds] + [u.id for u in self.users]
        return "(" + "|".join(re.escape(i) for i in ids) + ")"

    def calls(self, service, since=None, writes_only=False):
        if service == "idp":
            es = STUBS.find(r"%s/.*%s.*" % (re.escape(config.IDP_BASE), self.ids_regex()))
        elif service == "catalogue":
            es = STUBS.find(r"%s/.*%s.*" % (re.escape(config.CATALOGUE_BASE), self.id))
        elif service == "onboarding":
            es = STUBS.find(r"/onboarding.*%s.*" % self.id)
        elif service == "users":
            if not self.users:
                return []
            es = STUBS.find(r"%s.*(%s).*" % (re.escape(config.USERSROLES_BASE), "|".join(u.id for u in self.users)))
        elif service == "agents":
            hosts = {a.host for a in self.agents}
            es = [e for e in AGENTS.find(r".*activeContractSummary.*")
                  if (e["h"].get("host") or "").split(":")[0] in hosts]
        else:
            raise AssertionError("unknown service " + service)
        out = []
        for e in es:
            if e["h"].get(PROBE_HEADER.lower()):
                continue
            if since is not None and e["loggedDate"] <= since:
                continue
            if writes_only and e.get("method", "GET").upper() == "GET":
                continue
            out.append(e)
        return out

    def force_status(self, status):
        """Someone else sets the status in the Identity Provider (the call is marked as a test probe)."""
        self.sync()
        r = requests.put("%s%s/participants/%s/status" % (config.STUBS_URL, config.IDP_BASE, self.id), json={"status": status},
                         headers={PROBE_HEADER: "1", "X-Test-Force": "1"}, timeout=20)
        if r.status_code != 200:
            raise AssertionError("could not set %s to %s in the stub: %s" % (self.alias, status, r.status_code))

    def stub_status(self):
        self.sync()
        r = requests.get("%s%s/participants/%s/status" % (config.STUBS_URL, config.IDP_BASE, self.id),
                         headers={PROBE_HEADER: "1"}, timeout=20)
        if r.status_code != 200:
            raise AssertionError("the Identity Provider stub does not answer the status of %s: %s" % (self.alias, r.status_code))
        return r.json()["status"]

    def stub_cred_status(self, cred):
        self.sync()
        r = requests.get("%s%s/credentials/%s" % (config.STUBS_URL, config.IDP_BASE, cred.id),
                         headers={PROBE_HEADER: "1"}, timeout=20)
        if r.status_code != 200:
            raise AssertionError("the Identity Provider stub does not answer credential %s: %s" % (cred.name, r.status_code))
        return r.json()["status"]

    def stub_user_enabled(self, u):
        self.sync()
        r = requests.get("%s%s/users/%s" % (config.STUBS_URL, config.USERSROLES_BASE, u.id),
                         headers={PROBE_HEADER: "1"}, timeout=20)
        if r.status_code != 200:
            raise AssertionError("Users and Roles stub does not answer user %s: %s" % (u.name, r.status_code))
        return r.json()["enabled"]


def contracts_user(body):
    """The published User schema lists the writeOnly password as required; an answer never carries it."""
    d = copy.deepcopy(contracts.doc("users")["components"]["schemas"]["User"])
    d["required"] = [r for r in d.get("required", []) if r != "password"]
    import jsonschema
    s = dict(d)
    s["components"] = contracts.doc("users")["components"]
    errs = list(jsonschema.Draft7Validator(s).iter_errors(body))
    if errs and config.VALIDATE_STUBS:
        raise AssertionError("stub answer user breaks the Users and Roles contract: " + errs[0].message)
    return body


def agent_path():
    return r"(/contract)?/v1/activeContractSummary"


def agent_mappings(host, cm):
    hdr = {"Host": {"matches": re.escape(host) + r"(:[0-9]+)?"}}
    ok = lambda a, n: contracts.stub_check("cm", "ActiveContractSummary", {"agreements": a, "negotiations": n, "countedAt": TS}, "agent")
    if "fault" in cm:
        return [mapping("GET", agent_path(), resp(fault=cm["fault"]), headers=hdr)]
    if cm.get("first_timeout"):
        sc = "ag-%s-%s" % (host, new_uuid()[:8])
        return [mapping("GET", agent_path(), resp(200, ok(cm["agreements"], cm["negotiations"]), delay=15000), headers=hdr,
                        scenario=sc, state="Started", new_state="second"),
                mapping("GET", agent_path(), resp(200, ok(cm["agreements"], cm["negotiations"])), headers=hdr,
                        scenario=sc, state="second")]
    if "status" in cm:
        st = cm["status"]
        typ = {500: "internalError", 504: "dependencyTimeout", 503: "dependencyUnavailable", 401: "authenticationRequired",
               403: "accessDenied", 502: "dependencyUnavailable"}.get(st, "internalError")
        return [mapping("GET", agent_path(), resp(st, problem_body("contractManager", typ, st), problem=True), headers=hdr)]
    if "bad" in cm:
        bad = {"missing_negotiations": {"agreements": 0, "countedAt": TS},
               "negative": {"agreements": -1, "negotiations": 0, "countedAt": TS},
               "wrong_type": {"agreements": "none", "negotiations": 0, "countedAt": TS}}[cm["bad"]]
        return [mapping("GET", agent_path(), resp(200, bad), headers=hdr)]
    return [mapping("GET", agent_path(), resp(200, ok(cm["agreements"], cm["negotiations"]), delay=cm.get("delay")), headers=hdr)]
