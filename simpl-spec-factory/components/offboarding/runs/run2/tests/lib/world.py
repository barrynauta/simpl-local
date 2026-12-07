"""A participant of a scenario and the neighbour answers around it, posted as WireMock mappings.

The Identity Provider stub keeps the participant status and the credential status the service sets
(WireMock scenarios, one per participant and per credential), as decision E113 asks for the participant.
Everything else answers what the scenario set. Every canned answer is validated against its contract."""
import itertools, json, random, re, uuid
from datetime import datetime, timezone
from . import config, contracts
from .wire import stubs, agents, agent_credential_id

NOW = lambda: datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
STARTED = "Started"
PROBLEM_CT = {"Content-Type": "application/problem+json"}
JSON_CT = {"Content-Type": "application/json"}

class HostPool:
    """agent-01.example to agent-60.example (decision E112). Hosts rotate from a random start, so a repeat run
    does not meet the circuit breaker a previous run opened. Hosts for breaker scenarios come from the tail."""
    def __init__(self):
        self.start = random.randrange(0, 50)
        self.n = 0
        self.tail = 0

    def next(self):
        h = f"agent-{(self.start + self.n) % 50 + 1:02d}.example"
        self.n += 1
        return h

    def breaker_host(self):
        h = f"agent-{51 + (self.tail + self.start) % 10:02d}.example"
        self.tail += 1
        return h

POOL = HostPool()

class Agent:
    def __init__(self, host, cred_status="VALID"):
        self.host = host
        self.cred_status = cred_status
        self.credential_id = None          # None: the fixture value of the host
        self.contract = {"kind": "counts", "agreements": 0, "negotiations": 0}   # kind: counts|none|status|delay|fault|malformed|negative|flaky
        self.host_for_cred = host

    def cid(self):
        return self.credential_id or agent_credential_id(self.host)

class Cred:
    def __init__(self, status):
        self.cid = "c" + uuid.uuid4().hex
        self.status = status
        self.get_status = None            # what getCredential answers first; default = status
        self.suspend = None               # None | "503"
        self.revoke = None                # None | "503" | "401" | "403" | "delay" | "500"

class UserSpec:
    def __init__(self, uid, enabled=True):
        self.uid = uid
        self.enabled = enabled
        self.get = None                   # None | "404" | "503"
        self.put = None                   # None | "503"
        self.roles = ["R1", "R2"]
        self.first = "Ann"; self.last = "Doe"; self.email = f"u{uid[:6]}@acme.example"; self.name = f"user{uid[:6]}"

class World:
    def __init__(self, rid, status="ACTIVE", roles=("PROVIDER", "CONSUMER")):
        self.rid = rid
        self.pid = str(uuid.uuid4())
        self.org = f"ACME {rid}"
        self.email = f"legal-{rid}@acme.example"
        self.roles = list(roles)
        self.status = status
        self.is_authority = False
        self.agents = []
        self.creds = []
        self.onboarding = {"mode": "ok", "ids": []}
        self.users = {}
        self.catalogue = {"mode": "count", "n": 0}
        self.idp_get = None               # None | "503" | "401" | "403" | "404"
        self.put_offboarding = None       # None | "503" | "503_readback" | "applied_timeout"
        self.put_offboarded = None        # None | "503" | "409" | "delay"
        self.list_mode = None             # None | "503"
        self.gen = 0
        self.owner = f"{rid}-{self.pid[:8]}"
        self.applied = False
        self.agent_applied = set()
        self.cred_ids_used = set()

    # ---------------------------------------------------------------- model helpers
    def add_agent(self, cred_status="VALID", host=None, breaker=False):
        a = Agent(host or (POOL.breaker_host() if breaker else POOL.next()), cred_status)
        self.agents.append(a)
        return a

    def add_creds(self, status, n=1):
        out = [Cred(status) for _ in range(n)]
        self.creds += out
        return out

    def add_user(self, enabled=True):
        u = UserSpec(str(uuid.uuid4()), enabled)
        self.users[u.uid] = u
        self.onboarding["ids"].append(u.uid)
        return u

    # ---------------------------------------------------------------- bodies
    def participant_body(self, status):
        b = {"id": self.pid, "organization": self.org, "tierOnePublicKey": "MIIB-test-key",
             "isAuthority": self.is_authority, "creationTimestamp": "2026-01-01T10:00:00Z",
             "updateTimestamp": "2026-01-01T10:00:00Z", "status": status,
             "statusChangeTimestamp": "2026-12-01T10:00:00Z", "participantRoles": self.roles,
             "agents": [{"credentialId": a.cid(), "credentialStatus": a.cred_status, "tier2Fqdn": a.host,
                         "registrationTimestamp": "2026-01-02T10:00:00Z"} for a in self.agents]}
        if self.email:
            b["applicantEmail"] = self.email
        return contracts.check("idp_changes", "ParticipantResponse", b)

    def cred_body(self, c, status):
        b = {"credentialId": c.cid, "status": status, "lastStatusChangeDate": "2026-12-01T10:00:00Z",
             "issuanceDate": "2026-01-02T10:00:00Z", "expiryDate": "2027-01-02T10:00:00Z",
             "participant": {"id": self.pid, "organization": self.org, "creationTimestamp": "2026-01-01T10:00:00Z",
                             "updateTimestamp": "2026-01-01T10:00:00Z"}}
        return contracts.check("idp_published", "CredentialDetailResponse", b)

    def list_page(self, status, page, size=100):
        items = [c for c in self.creds if c.status == status]
        chunk = items[page * size:(page + 1) * size]
        b = {"page": page, "pageSize": size, "total": len(items), "renew": {"requested": False},
             "items": [self.cred_body(c, status) for c in chunk]}
        return contracts.check("idp_published", "CredentialsPagedResponse", b)

    @staticmethod
    def problem(kind, status, ns="identityProvider"):
        titles = {"internalError": "Internal error", "dependencyUnavailable": "Dependency unavailable",
                  "invalidState": "Invalid state", "authenticationRequired": "Authentication required",
                  "accessDenied": "Access denied", "resourceNotFound": "Resource not found",
                  "dependencyTimeout": "Dependency timeout"}
        return {"type": f"urn:problem-type:simpl:{ns}:{kind}", "title": titles.get(kind, kind), "status": status,
                "detail": "stub answer", "instance": "urn:uuid:" + str(uuid.uuid4())}

    # ---------------------------------------------------------------- mapping helpers
    def _m(self, method, path=None, pattern=None, status=200, body=None, headers=None, prio=5, scenario=None,
           required=None, new=None, delay=None, fault=None, query=None, body_patterns=None, req_headers=None):
        req = {"method": method}
        if pattern:
            req["urlPathPattern"] = pattern
        else:
            req["urlPath"] = path
        if query:
            req["queryParameters"] = query
        if body_patterns:
            req["bodyPatterns"] = body_patterns
        if req_headers:
            req["headers"] = req_headers
        resp = {"status": status}
        if fault:
            resp = {"fault": fault}
        else:
            if body is not None:
                resp["body"] = body if isinstance(body, str) else json.dumps(body)
                resp["headers"] = headers or JSON_CT
            if delay:
                resp["fixedDelayMilliseconds"] = delay
        m = {"priority": prio, "request": req, "response": resp, "metadata": {"owner": self.owner}}
        if scenario:
            m["scenarioName"] = scenario
            if required:
                m["requiredScenarioState"] = required
            if new:
                m["newScenarioState"] = new
        return m

    def _add(self, m, wire=None):
        if wire is None and getattr(self, '_buf', None) is not None:
            self._buf.append(m)
        else:
            (wire or stubs).add(m)

    @staticmethod
    def _p(prefix, rest):
        return re.escape(prefix) + r"(?:/[^/]+)?" + rest

    # ---------------------------------------------------------------- apply
    def apply(self):
        """(Re)posts every mapping of the participant. A new apply replaces the previous one and starts the
        stateful stubs again from the status set on the world."""
        self.remove()
        self.gen += 1
        self.applied = True
        self._buf = []
        pid = self.pid
        base = f"{config.IDP_PREFIX}/participants/{pid}"
        sc = f"p-{pid}-{self.gen}"
        statuses = {STARTED: self.status, "OFFBOARDING": "OFFBOARDING", "OFFBOARDED": "OFFBOARDED"}
        # --- participant read
        if self.idp_get:
            code = int(self.idp_get)
            kind = {503: "dependencyUnavailable", 401: "authenticationRequired", 403: "accessDenied", 404: "resourceNotFound"}[code]
            self._add(self._m("GET", base, status=code, body=self.problem(kind, code), headers=PROBLEM_CT, prio=1))
        else:
            for st, shown in statuses.items():
                self._add(self._m("GET", base, body=self.participant_body(shown), scenario=sc, required=st))
                self._add(self._m("GET", base + "/status", body={"id": pid, "status": shown}, scenario=sc, required=st))
            self._add(self._m("GET", base, status=503, body=self.problem("dependencyUnavailable", 503), headers=PROBLEM_CT,
                              scenario=sc, required="BROKEN", prio=2))
            self._add(self._m("GET", base + "/status", status=503, body=self.problem("dependencyUnavailable", 503),
                              headers=PROBLEM_CT, scenario=sc, required="BROKEN", prio=2))
        # --- status changes
        for st in (STARTED, "OFFBOARDING", "OFFBOARDED"):
            bp = [{"equalToJson": {"status": "OFFBOARDING"}, "ignoreExtraElements": True}]
            if self.put_offboarding == "503":
                self._add(self._m("PUT", base + "/status", status=503, body=self.problem("dependencyUnavailable", 503),
                                  headers=PROBLEM_CT, body_patterns=bp, scenario=sc, required=st, prio=1))
            elif self.put_offboarding == "503_readback":
                self._add(self._m("PUT", base + "/status", status=503, body=self.problem("dependencyUnavailable", 503),
                                  headers=PROBLEM_CT, body_patterns=bp, scenario=sc, required=st, new="BROKEN", prio=1))
            elif self.put_offboarding == "applied_timeout" and st == STARTED:
                self._add(self._m("PUT", base + "/status", body=self.participant_body("OFFBOARDING"), body_patterns=bp,
                                  scenario=sc, required=st, new="OFFBOARDING", delay=14000, prio=1))
            self._add(self._m("PUT", base + "/status", body=self.participant_body("OFFBOARDING"), body_patterns=bp,
                              scenario=sc, required=st, new="OFFBOARDING"))
            bp2 = [{"equalToJson": {"status": "OFFBOARDED"}, "ignoreExtraElements": True}]
            if self.put_offboarded == "503":
                self._add(self._m("PUT", base + "/status", status=503, body=self.problem("dependencyUnavailable", 503),
                                  headers=PROBLEM_CT, body_patterns=bp2, scenario=sc, required=st, prio=1))
            elif self.put_offboarded == "409":
                self._add(self._m("PUT", base + "/status", status=409, body=self.problem("invalidState", 409),
                                  headers=PROBLEM_CT, body_patterns=bp2, scenario=sc, required=st, prio=1))
            elif self.put_offboarded == "delay":
                self._add(self._m("PUT", base + "/status", body=self.participant_body("OFFBOARDED"), body_patterns=bp2,
                                  scenario=sc, required=st, new="OFFBOARDED", delay=25000, prio=1))
            self._add(self._m("PUT", base + "/status", body=self.participant_body("OFFBOARDED"), body_patterns=bp2,
                              scenario=sc, required=st, new="OFFBOARDED"))
        # --- credential lists (every status; pages of 100)
        lp = f"{config.IDP_PREFIX}/participants/{pid}/credentials"
        for s in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
            if self.list_mode == "503":
                self._add(self._m("GET", lp, status=503, body=self.problem("dependencyUnavailable", 503), headers=PROBLEM_CT,
                                  query={"status": {"equalTo": s}}, prio=1))
                continue
            total = len([c for c in self.creds if c.status == s])
            pages = max(1, -(-total // 100))
            for pg in range(pages + 1):
                self._add(self._m("GET", lp, body=self.list_page(s, pg), query={"status": {"equalTo": s}, "page": {"equalTo": str(pg)}}, prio=3))
            self._add(self._m("GET", lp, body=self.list_page(s, 0), query={"status": {"equalTo": s}}, prio=4))
        # a list read without a status filter answers all credentials, for tolerance
        allitems = {"page": 0, "pageSize": 100, "total": len(self.creds), "renew": {"requested": False},
                    "items": [self.cred_body(c, c.status) for c in self.creds[:100]]}
        self._add(self._m("GET", lp, body=contracts.check("idp_published", "CredentialsPagedResponse", allitems), prio=9))
        # --- credentials
        for c in self.creds:
            self._apply_cred(c)
        # --- participant-bound neighbours
        self._apply_neighbours()
        # --- agents
        buf, self._buf = self._buf, None
        stubs.add_many(buf)
        for a in self.agents:
            self.apply_agent(a)
        return self

    def _apply_cred(self, c):
        cp = f"{config.IDP_PREFIX}/credentials/{c.cid}"
        sc = f"c-{c.cid}-{self.gen}"
        first = c.get_status or c.status
        for st, shown in ((STARTED, first), ("SUSPENDED", "SUSPENDED"), ("REVOKED", "REVOKED")):
            self._add(self._m("GET", cp, body=self.cred_body(c, shown), scenario=sc, required=st))
            sp = [{"equalToJson": {"status": "SUSPENDED"}, "ignoreExtraElements": True}]
            rp = [{"equalToJson": {"status": "REVOKED"}, "ignoreExtraElements": True}]
            if c.suspend == "503":
                self._add(self._m("PATCH", cp, status=503, body=self.problem("dependencyUnavailable", 503), headers=PROBLEM_CT,
                                  body_patterns=sp, scenario=sc, required=st, prio=1))
            if c.revoke in ("503", "401", "403", "500"):
                code = int(c.revoke)
                kind = {503: "dependencyUnavailable", 401: "authenticationRequired", 403: "accessDenied", 500: "internalError"}[code]
                self._add(self._m("PATCH", cp, status=code, body=self.problem(kind, code), headers=PROBLEM_CT,
                                  body_patterns=rp, scenario=sc, required=st, prio=1))
            elif c.revoke == "slow":
                self._add(self._m("PATCH", cp, body=self.cred_body(c, "REVOKED"), body_patterns=rp, scenario=sc, required=st,
                                  new="REVOKED", delay=8000, prio=1))
            elif c.revoke == "delay":
                self._add(self._m("PATCH", cp, body=self.cred_body(c, "REVOKED"), body_patterns=rp, scenario=sc, required=st,
                                  new="REVOKED", delay=70000, prio=1))
            self._add(self._m("PATCH", cp, body=self.cred_body(c, "SUSPENDED"), body_patterns=sp, scenario=sc, required=st, new="SUSPENDED"))
            self._add(self._m("PATCH", cp, body=self.cred_body(c, "REVOKED"), body_patterns=rp, scenario=sc, required=st, new="REVOKED"))

    def _apply_neighbours(self):
        pid = self.pid
        # Catalogue
        cp = self._p(config.CATALOGUE_PREFIX, f"/participants/{pid}/activeResourceDescriptionSummary")
        cat = self.catalogue
        if cat["mode"] == "count":
            self._add(self._m("GET", pattern=cp, body=contracts.check("catalogue", "ActiveResourceDescriptionSummary",
                              {"participantId": pid, "active": cat["n"], "countedAt": NOW()})))
        elif cat["mode"] == "status":
            code = cat["code"]
            kind = {503: "dependencyUnavailable", 500: "internalError", 409: "invalidState", 401: "authenticationRequired",
                    403: "accessDenied", 404: "invalidInput"}.get(code, "internalError")
            self._add(self._m("GET", pattern=cp, status=code, body=self.problem(kind, code, "catalogue"), headers=PROBLEM_CT))
        elif cat["mode"] == "delay":
            self._add(self._m("GET", pattern=cp, delay=15000, body=contracts.check("catalogue", "ActiveResourceDescriptionSummary",
                              {"participantId": pid, "active": 0, "countedAt": NOW()})))
        # Onboarding (decision D105)
        op = self._p(config.ONBOARDING_PREFIX, f"/participants/{pid}/tier1Users")
        ob = self.onboarding
        if ob["mode"] == "ok":
            self._add(self._m("GET", pattern=op, body=contracts.check_tier1_users(
                {"participantId": pid, "userIds": list(ob["ids"]), "recordedBy": "ONBOARDING"})))
        else:
            self._add(self._m("GET", pattern=op, status=int(ob["mode"]), body=self.problem("dependencyUnavailable", int(ob["mode"]), "onboarding"), headers=PROBLEM_CT))
        # Users and Roles
        for u in self.users.values():
            up = self._p(config.USERSROLES_PREFIX, f"/users/{u.uid}")
            sc = f"u-{u.uid}-{self.gen}"
            def ubody(enabled):
                return contracts.check("usersroles", "User", {"id": u.uid, "username": u.name, "firstName": u.first, "lastName": u.last,
                                       "email": u.email, "roles": u.roles, "enabled": enabled, "federated": False})
            if u.get in ("404", "503"):
                code = int(u.get)
                self._add(self._m("GET", pattern=up, status=code, body=self.problem("resourceNotFound" if code == 404 else "dependencyUnavailable", code, "usersRoles"), headers=PROBLEM_CT, prio=1))
            else:
                for st, en in ((STARTED, u.enabled), ("DISABLED", False)):
                    self._add(self._m("GET", pattern=up, body=ubody(en), scenario=sc, required=st))
            for st in (STARTED, "DISABLED"):
                if u.put == "503":
                    self._add(self._m("PUT", pattern=up, status=503, body=self.problem("dependencyUnavailable", 503, "usersRoles"), headers=PROBLEM_CT, scenario=sc, required=st, prio=1))
                self._add(self._m("PUT", pattern=up, status=204, scenario=sc, required=st, new="DISABLED",
                                  body_patterns=[{"matchesJsonPath": "$[?(@.enabled == false)]"}], prio=2))
                self._add(self._m("PUT", pattern=up, status=204, scenario=sc, required=st, prio=3))

    def apply_agent(self, a):
        c = a.contract
        k = c["kind"]
        hdr = {"Host": {"matches": "^" + re.escape(a.host) + r"(:\d+)?$"}}
        path = "/contract/v1/activeContractSummary"
        if k == "none":
            return
        body = None; status = 200; headers = JSON_CT; delay = None; fault = None
        if k == "counts":
            body = contracts.check("contract_manager", "ActiveContractSummary", {"agreements": c["agreements"], "negotiations": c["negotiations"], "countedAt": NOW()})
        elif k == "status":
            status = c["code"]
            kind = {500: "internalError", 503: "dependencyUnavailable", 504: "dependencyTimeout", 401: "authenticationRequired",
                    403: "accessDenied"}.get(status)
            if kind:
                body = contracts.check("contract_manager", "Problem", self.problem(kind, status, "contractManager"))
                headers = PROBLEM_CT
            else:
                body = self.problem("internalError", status, "contractManager"); headers = PROBLEM_CT
        elif k == "delay":
            delay = 15000
            body = contracts.check("contract_manager", "ActiveContractSummary", {"agreements": 0, "negotiations": 0, "countedAt": NOW()})
        elif k == "slow":
            delay = c.get("ms", 4000)
            body = contracts.check("contract_manager", "ActiveContractSummary", {"agreements": c.get("agreements", 0), "negotiations": c.get("negotiations", 0), "countedAt": NOW()})
        elif k == "fault":
            fault = "CONNECTION_RESET_BY_PEER"
        elif k == "malformed":
            body = {"agreements": 0, "countedAt": NOW()}          # negotiations missing, on purpose
        elif k == "negative":
            body = {"agreements": -1, "negotiations": 0, "countedAt": NOW()}
        elif k == "flaky":
            # first call times out, later calls answer the counts (OFFB-7 AC8)
            sc = f"a-{a.host}-{self.gen}-{uuid.uuid4().hex[:6]}"
            ok = contracts.check("contract_manager", "ActiveContractSummary", {"agreements": 0, "negotiations": 0, "countedAt": NOW()})
            m1 = self._m("GET", path, delay=15000, body=ok, req_headers=hdr, scenario=sc, required=STARTED, new="SECOND", prio=1)
            m2 = self._m("GET", path, body=ok, req_headers=hdr, scenario=sc, required="SECOND", prio=1)
            agents.add(m1); agents.add(m2)
            self.agent_applied.add(a.host)
            return
        m = self._m("GET", path, status=status, body=body, headers=headers, delay=delay, fault=fault, req_headers=hdr, prio=1)
        agents.add(m)
        self.agent_applied.add(a.host)

    def remove(self):
        stubs.remove_owner(self.owner)
        agents.remove_owner(self.owner)

    # ---------------------------------------------------------------- journals
    def _pattern(self):
        ids = [self.pid] + [c.cid for c in self.creds] + list(self.users)
        return ".*(" + "|".join(re.escape(i) for i in ids) + ").*"

    def journal(self):
        """All calls to the stubs that carry an id of this world (participant, credential, user), oldest first."""
        out = []
        for e in stubs.find({"urlPattern": self._pattern()}):
            e["kind"] = classify(e)
            out.append(e)
        return out

    def agent_journal(self, host):
        return agents.find({"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
                            "headers": {"Host": {"matches": "^" + re.escape(host) + r"(:\d+)?$"}}})

def classify(e):
    p, m = e["path"], e["method"]
    if "/credentials/" in p:
        return "cred_" + m.lower()
    if p.endswith("/credentials"):
        return "cred_list"
    if p.endswith("/status"):
        return "status_put" if m == "PUT" else "status_get"
    if "tier1Users" in p:
        return "onboarding"
    if "activeResourceDescriptionSummary" in p:
        return "catalogue"
    if "/users/" in p:
        return "user_" + m.lower()
    if "/participants/" in p:
        return "participant_get" if m == "GET" else "participant_" + m.lower()
    return "other"
