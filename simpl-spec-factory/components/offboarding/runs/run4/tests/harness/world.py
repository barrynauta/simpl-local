"""Stub world of one scenario: participants, credentials, agents, neighbours; publishing and journals.

Every scenario creates its own participant ids (UUIDs) and its own stub mappings (all with metadata owner = run id)
and removes them in its cleanup. Stubs keep state through WireMock scenarios, which the tests build themselves, so the
suite does not depend on how the stack keeps stub state (decisions E113, E116); the stack's own default mappings are
never touched.
"""
import itertools
import json
import random
import re
import time
import uuid

import requests

from . import config, contracts
from .wiremock import WireMock, mapping, json_status

B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
JOINT_LIMIT = 5

stubs = WireMock(config.STUBS_URL)
agents = WireMock(config.AGENTS_ADMIN_URL)


def iso(ts=None):
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(ts if ts is not None else time.time()))


def new_cred_id():
    return "z" + "".join(random.choice(B58) for _ in range(44))


def problem(prefix, ptype, status, detail="canned stub answer"):
    return {"type": "urn:problem-type:simpl:%s:%s" % (prefix, ptype), "title": ptype, "status": status, "detail": detail,
            "instance": "urn:uuid:%s" % uuid.uuid4()}


# ----------------------------------------------------------------------------- host pool (decision E112)
class HostPool:
    def __init__(self):
        self.start = random.randint(0, 59)
        self.counter = 0
        self.burned = set()
        self._cred_ids = {}

    def take(self, burn=False):
        for _ in range(120):
            idx = (self.start + self.counter) % 60 + 1
            self.counter += 1
            host = "agent-%02d.example" % idx
            if host not in self.burned:
                if burn:
                    self.burned.add(host)
                return host
        raise AssertionError("no unburned agent host left in the pool of 60")

    def credential_id(self, host):
        if host not in self._cred_ids:
            r = requests.get("%s/test-fixtures/agent-credential-id/%s" % (config.AGENTS_ADMIN_URL, host), timeout=20)
            if r.status_code != 200 or not r.text.strip():
                raise AssertionError("credential id fixture for %s answered %s %r" % (host, r.status_code, r.text[:100]))
            self._cred_ids[host] = r.text.strip()
        return self._cred_ids[host]


POOL = HostPool()


# ----------------------------------------------------------------------------- fixtures
class Agent:
    def __init__(self, alias, cred_status="VALID", cm=("counts", 0, 0)):
        self.alias = alias
        self.cred_status = cred_status
        self.cm = cm                # see World._cm_mappings
        self.fqdn = None            # set at publish
        self.cred_id = None
        self.cred_id_override = None
        self.fqdn_override = None


class Part:
    def __init__(self, rid, role_list=("CONSUMER",)):
        self.pid = str(uuid.uuid4())
        self.org = "ACME %s" % rid[:8]
        self.email = "legal-%s@acme.example" % rid[:8]
        self.roles = list(role_list)
        self.status0 = "ACTIVE"
        self.is_authority = False
        self.agents = []
        self.explicit_creds = None      # list of statuses
        self.creds = []                 # [{id, status, agent}] after publish
        self.tier1 = []                 # [{id, enabled, roles, ...}]
        self.onboarding = "ok"          # ok | 503
        self.catalogue = None           # None | ("active", n) | ("status", code) | ("conflict",)
        self.faults = {}
        self.published = False
        self.state_names = {}
        self.user_faults = {}           # uid -> {"put": code, "get": code}

    @property
    def phase_mode(self):
        return len(self.creds) > JOINT_LIMIT


class World:
    def __init__(self):
        self.rid = uuid.uuid4().hex
        self.parts = {}
        self.cleanups = []
        self.groups = set()
        self.agent_groups = set()

    # ---- builders
    def part(self, name="P", roles=("CONSUMER",)):
        p = Part(self.rid, roles)
        self.parts[name] = p
        return p

    def agent(self, p, alias, cred_status="VALID", cm=("counts", 0, 0)):
        a = Agent(alias, cred_status, cm)
        p.agents.append(a)
        return a

    def find_agent(self, p, alias):
        for a in p.agents:
            if a.alias == alias:
                return a
        raise AssertionError("participant has no agent %r" % alias)

    # ---- publishing
    def publish(self, p):
        """Compute hosts and credentials, then write every mapping of the participant."""
        self.unpublish(p)
        self._resolve_agents(p)
        self._resolve_creds(p)
        ms = []
        ms += self._participant_mappings(p)
        ms += self._catalogue_mappings(p)
        ms += self._onboarding_mappings(p)
        self._tag(ms, "idp:" + p.pid)
        stubs.add(ms)
        self.groups.add("idp:" + p.pid)
        self._publish_creds(p)
        um = self._user_mappings(p)
        self._tag(um, "usr:" + p.pid)
        stubs.add(um)
        self.groups.add("usr:" + p.pid)
        ams = []
        for a in p.agents:
            ams += self._cm_mappings(p, a)
        self._tag(ams, "ag:" + p.pid)
        agents.add(ams)
        self.agent_groups.add("ag:" + p.pid)
        p.published = True

    def _publish_creds(self, p):
        stubs.remove_group("group", "cr:" + p.pid)
        cm = self._cred_mappings(p)
        self._tag(cm, "cr:" + p.pid)
        stubs.add(cm)
        self.groups.add("cr:" + p.pid)

    def refresh_credentials(self, p):
        """Rewrite the credential mappings (after the test changed a fault); the scenario starts at p.creds statuses."""
        self._publish_creds(p)

    def scenario_state(self, name):
        r = stubs.s.get(stubs._a("/scenarios"), timeout=20)
        for sc in r.json().get("scenarios", []):
            if sc.get("name") == name:
                return sc.get("state")
        return None

    def participant_status(self, p):
        st = self.scenario_state("pst-" + p.pid)
        return {"Started": "ACTIVE"}.get(st, st)

    def credential_statuses(self, p):
        """Current statuses of the credentials in p.creds order (joint-state credentials only)."""
        if p.phase_mode:
            raise AssertionError("credential statuses are not tracked for more than %d credentials" % JOINT_LIMIT)
        st = self.scenario_state("cr-" + p.pid)
        tup = p.state_names.get(st)
        if tup is None:
            raise AssertionError("credential scenario of P is in unknown state %r" % st)
        full = {"V": "VALID", "S": "SUSPENDED", "R": "REVOKED", "E": "EXPIRED"}
        return [full[x] for x in tup]

    def adopt_current_credential_statuses(self, p):
        cur = self.credential_statuses(p)
        for c, s in zip(p.creds, cur):
            c["status"] = s
        for a in p.agents:
            for c in p.creds:
                if c.get("agent") is a:
                    a.cred_status = c["status"]

    def unpublish(self, p):
        if "idp:" + p.pid in self.groups:
            stubs.remove_group("group", "idp:" + p.pid)
        if "cr:" + p.pid in self.groups:
            stubs.remove_group("group", "cr:" + p.pid)
        if "usr:" + p.pid in self.groups:
            stubs.remove_group("group", "usr:" + p.pid)
        if "ag:" + p.pid in self.agent_groups:
            agents.remove_group("group", "ag:" + p.pid)

    def republish_agents(self, p):
        """Replace only the agent answers (a test changes what an agent says between two calls)."""
        agents.remove_group("group", "ag:" + p.pid)
        ams = []
        for a in p.agents:
            ams += self._cm_mappings(p, a)
        self._tag(ams, "ag:" + p.pid)
        agents.add(ams)

    def _tag(self, ms, group):
        for m in ms:
            meta = m.setdefault("metadata", {})
            meta["owner"] = self.rid
            meta["group"] = group

    def refresh_users(self, p):
        """Rewrite the Users and Roles mappings of p and keep the enabled or disabled state of each user."""
        states = {u["id"]: self.scenario_state("usr-" + u["id"]) for u in p.tier1}
        stubs.remove_group("group", "usr:" + p.pid)
        ms = self._user_mappings(p)
        self._tag(ms, "usr:" + p.pid)
        stubs.add(ms)
        self.groups.add("usr:" + p.pid)
        for uid, st in states.items():
            if st and st != "Started":
                stubs.set_state("usr-" + uid, st)

    def cleanup(self):
        try:
            stubs.remove_group("owner", self.rid)
        except Exception:
            pass
        try:
            agents.remove_group("owner", self.rid)
        except Exception:
            pass

    def mark(self):
        """Empty both request journals: what the journals hold afterwards belongs to the next call."""
        stubs.clear_journal()
        agents.clear_journal()

    # ---- agents and credentials
    def _resolve_agents(self, p):
        for a in p.agents:
            if a.fqdn is None:
                kind = a.cm[0]
                if a.fqdn_override:
                    a.fqdn = a.fqdn_override
                elif kind == "unreachable":
                    a.fqdn = "nohost-%s.example" % uuid.uuid4().hex[:10]
                elif kind == "untrusted":
                    a.fqdn = "agent-untrusted.example"
                else:
                    burn = kind in ("status", "delay", "bad_body", "reset", "retry_ok") and not (kind == "status" and a.cm[1] == 404)
                    a.fqdn = POOL.take(burn=burn)
            if a.cred_id is None:
                if a.cred_id_override:
                    a.cred_id = a.cred_id_override
                elif re.match(r"^agent-\d\d\.example$", a.fqdn) or a.fqdn == "agent-default.example":
                    a.cred_id = POOL.credential_id(a.fqdn)
                else:
                    a.cred_id = new_cred_id()

    def _resolve_creds(self, p):
        explicit = list(p.explicit_creds) if p.explicit_creds is not None else None
        creds = []
        if explicit is None:
            for a in p.agents:
                creds.append({"id": a.cred_id, "status": a.cred_status, "agent": a})
        else:
            pool = [{"id": new_cred_id(), "status": s, "agent": None} for s in explicit]
            for a in p.agents:
                slot = next((c for c in pool if c["agent"] is None and c["status"] == a.cred_status and not c.get("taken")), None)
                if slot is None:
                    slot = {"id": None, "status": a.cred_status, "agent": None}
                    pool.append(slot)
                slot["id"] = a.cred_id
                slot["agent"] = a
                slot["taken"] = True
            creds = pool
        p.creds = creds

    # ---- identity provider
    def _participant_body(self, p, status):
        agents_json = [{"credentialId": a.cred_id, "credentialStatus": a.cred_status, "tier2Fqdn": a.fqdn,
                        "registrationTimestamp": iso(time.time() - 86400)} for a in p.agents]
        body = {"id": p.pid, "organization": p.org, "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\nMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE\n-----END PUBLIC KEY-----",
                "isAuthority": p.is_authority, "creationTimestamp": iso(time.time() - 864000), "updateTimestamp": iso(),
                "status": status, "statusChangeTimestamp": iso(), "participantRoles": p.roles, "agents": agents_json,
                "credential": {}}
        if p.email:
            body["applicantEmail"] = p.email
        return body

    def _idp_problem(self, ptype, status):
        ptype = {401: "authenticationRequired", 403: "accessDenied", 404: "resourceNotFound", 409: "invalidState", 500: "internalError"}.get(status, ptype)
        body = problem("identityProvider", ptype, status)
        contracts.validate("idp-changes", "D4Problem", body)
        return body

    def _participant_mappings(self, p):
        pid = p.pid
        base = config.IDP + "/participants/" + pid
        sc = "pst-" + pid
        ms = []
        f = p.faults
        order = ["ACTIVE", "OFFBOARDING", "OFFBOARDED"]
        name = {"ACTIVE": "Started", "OFFBOARDING": "OFFBOARDING", "OFFBOARDED": "OFFBOARDED"}
        get_code = f.get("get_participant")
        for st in order:
            body = self._participant_body(p, st)
            if not getattr(p, "lenient", False):
                contracts.validate("idp-changes", "ParticipantDetailResponse", body)
            if get_code:
                ms.append(mapping("GET", base, get_code, self._idp_problem("dependencyUnavailable", get_code)))
                break
            ms.append(mapping("GET", base, 200, body, scenario=sc, required=name[st]))
        status_code = f.get("status_get")
        if status_code:
            ms.append(mapping("GET", base + "/status", status_code, self._idp_problem("dependencyUnavailable", status_code)))
        else:
            for st in order:
                body = {"id": pid, "status": st}
                contracts.validate("idp-changes", "ParticipantStatusResponse", body)
                ms.append(mapping("GET", base + "/status", 200, body, scenario=sc, required=name[st]))
        # PUT status, with the state transitions of ARCHITECTURE.md section 3
        def put(status_value, required, new_state, code=200, delay=None, body_status=None):
            if code == 200:
                resp = self._participant_body(p, body_status or status_value)
                if not getattr(p, "lenient", False):
                    contracts.validate("idp-changes", "ParticipantResponse", resp)
            else:
                resp = self._idp_problem("dependencyUnavailable" if code >= 500 else "invalidState", code)
            return mapping("PUT", base + "/status", code, resp, body_patterns=[json_status(status_value)], scenario=sc,
                           required=required, new_state=new_state if code == 200 else None, delay=delay)
        po = f.get("put_offboarding")
        if po is None:
            ms.append(put("OFFBOARDING", "Started", "OFFBOARDING"))
        elif po[0] == "code":
            ms.append(put("OFFBOARDING", "Started", None, code=po[1]))
        elif po[0] == "applied_but_slow":
            ms.append(put("OFFBOARDING", "Started", "OFFBOARDING", delay=po[1]))
        ms.append(put("OFFBOARDING", "OFFBOARDING", "OFFBOARDING"))
        pd = f.get("put_offboarded")
        if pd is None:
            ms.append(put("OFFBOARDED", "OFFBOARDING", "OFFBOARDED", delay=f.get("put_offboarded_delay")))
        else:
            ms.append(put("OFFBOARDED", "OFFBOARDING", None, code=pd))
        ms.append(put("OFFBOARDED", "OFFBOARDED", "OFFBOARDED"))
        # transitions the contract refuses (409 invalidState)
        ms.append(put("OFFBOARDING", "OFFBOARDED", None, code=409))
        ms.append(put("OFFBOARDED", "Started", None, code=409))
        return ms

    def set_participant_state(self, p, status):
        stubs.set_state("pst-" + p.pid, {"ACTIVE": "Started"}.get(status, status))

    def _cred_body(self, p, c, status):
        body = {"credentialId": c["id"], "status": status, "expiryDate": iso(time.time() + 86400 * 300),
                "issuanceDate": iso(time.time() - 86400), "lastStatusChangeDate": iso(),
                "content": "-----BEGIN CERTIFICATE-----\nMIIB\n-----END CERTIFICATE-----",
                "participant": {"id": p.pid, "organization": p.org, "creationTimestamp": iso(time.time() - 864000), "updateTimestamp": iso()}}
        contracts.validate("idp-published", "CredentialDetailResponse", body)
        return body

    def _list_body(self, p, items, page=0, page_size=100):
        body = {"self": "/participants/%s/credentials?page=%d&pageSize=%d" % (p.pid, page, page_size), "page": page, "pageSize": page_size,
                "renew": {"requested": False}, "items": items}
        contracts.validate("idp-published", "CredentialsPagedResponse", body)
        return body

    def _cred_mappings(self, p):
        if p.phase_mode:
            return self._cred_mappings_phase(p)
        return self._cred_mappings_joint(p)

    def _cred_mappings_joint(self, p):
        letters = {"VALID": "V", "SUSPENDED": "S", "REVOKED": "R", "EXPIRED": "E"}
        full = {v: k for k, v in letters.items()}
        creds = p.creds
        n = len(creds)
        f = p.faults
        sc = "cr-" + p.pid
        ext = f.get("external_revoke")      # index of a credential someone else revokes right after a list read
        revoke_fail = f.get("revoke_fail", {})
        revoke_delay = f.get("revoke_delay", {})
        suspend_fail = f.get("suspend_fail", {})
        read_fail = f.get("cred_read_fail", set())
        init = tuple(letters[c["status"]] for c in creds)
        names = {init: "Started"}
        p.state_names = {"Started": init}

        def nm(t):
            if t not in names:
                names[t] = "".join(t)
                p.state_names[names[t]] = t
            return names[t]

        ms = []
        seen, queue = {init}, [init]
        base = config.IDP
        while queue:
            s = queue.pop(0)
            st = nm(s)
            for status_name in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
                items = [self._cred_body(p, c, full[s[i]]) for i, c in enumerate(creds) if full[s[i]] == status_name]
                new_state = None
                if ext is not None and full[s[ext]] == status_name and s[ext] in "VS":
                    t = s[:ext] + ("R",) + s[ext + 1:]
                    new_state = nm(t)
                    if t not in seen:
                        seen.add(t); queue.append(t)
                ms.append(mapping("GET", base + "/participants/%s/credentials" % p.pid, 200, self._list_body(p, items),
                                  query={"status": status_name}, scenario=sc, required=st, new_state=new_state))
            for i, c in enumerate(creds):
                cid = c["id"]
                if i in read_fail:
                    ms.append(mapping("GET", base + "/credentials/" + cid, 503, self._idp_problem("dependencyUnavailable", 503)))
                else:
                    ms.append(mapping("GET", base + "/credentials/" + cid, 200, self._cred_body(p, c, full[s[i]]), scenario=sc, required=st))
                cur = s[i]
                # PATCH SUSPENDED
                if cur in "VS":
                    if i in suspend_fail and cur == "V":
                        ms.append(mapping("PATCH", base + "/credentials/" + cid, suspend_fail[i], self._idp_problem("dependencyUnavailable", suspend_fail[i]),
                                          body_patterns=[json_status("SUSPENDED")], scenario=sc, required=st))
                    else:
                        t = s[:i] + ("S",) + s[i + 1:]
                        ns = nm(t)
                        if t not in seen:
                            seen.add(t); queue.append(t)
                        ms.append(mapping("PATCH", base + "/credentials/" + cid, 200, self._cred_body(p, c, "SUSPENDED"),
                                          body_patterns=[json_status("SUSPENDED")], scenario=sc, required=st, new_state=ns if ns != st else None))
                # PATCH REVOKED
                if cur in "VSR":
                    if cur != "R" and (i in revoke_delay):
                        ms.append(mapping("PATCH", base + "/credentials/" + cid, 200, self._cred_body(p, c, "REVOKED"),
                                          body_patterns=[json_status("REVOKED")], scenario=sc, required=st, delay=revoke_delay[i]))
                    elif cur != "R" and (i in revoke_fail or "all" in revoke_fail):
                        code = revoke_fail.get(i, revoke_fail.get("all"))
                        ms.append(mapping("PATCH", base + "/credentials/" + cid, code,
                                          self._idp_problem("dependencyUnavailable" if code >= 500 else "accessDenied", code),
                                          body_patterns=[json_status("REVOKED")], scenario=sc, required=st))
                    else:
                        t = s[:i] + ("R",) + s[i + 1:]
                        ns = nm(t)
                        if t not in seen:
                            seen.add(t); queue.append(t)
                        ms.append(mapping("PATCH", base + "/credentials/" + cid, 200, self._cred_body(p, c, "REVOKED"),
                                          body_patterns=[json_status("REVOKED")], scenario=sc, required=st, new_state=ns if ns != st else None))
        return ms

    def _cred_mappings_phase(self, p):
        """Many credentials: three phases (start, after the first suspension, after the first revocation)."""
        creds = p.creds
        sc = "cr-" + p.pid
        base = config.IDP
        ms = []
        init_valid = [c for c in creds if c["status"] == "VALID"]
        init_susp = [c for c in creds if c["status"] == "SUSPENDED"]
        other = {"REVOKED": [c for c in creds if c["status"] == "REVOKED"], "EXPIRED": [c for c in creds if c["status"] == "EXPIRED"]}
        phases = {"Started": (init_valid, init_susp), "P1": ([], init_valid + init_susp), "P2": ([], init_valid + init_susp)}
        for st, (valid, susp) in phases.items():
            for status_name, group in (("VALID", valid), ("SUSPENDED", susp), ("REVOKED", other["REVOKED"]), ("EXPIRED", other["EXPIRED"])):
                bodies = [self._cred_body(p, c, status_name) for c in group]
                pages = [bodies[i:i + 100] for i in range(0, len(bodies), 100)] or [[]]
                for pg, items in enumerate(pages):
                    qs = {"status": status_name, "page": str(pg)}
                    ms.append(mapping("GET", base + "/participants/%s/credentials" % p.pid, 200, self._list_body(p, items, pg),
                                      query=qs, scenario=sc, required=st))
                    if pg == 0:
                        ms.append(mapping("GET", base + "/participants/%s/credentials" % p.pid, 200, self._list_body(p, items, 0),
                                          query={"status": status_name, "page": {"absent": True}}, scenario=sc, required=st))
                # a page after the last one is empty
                ms.append(mapping("GET", base + "/participants/%s/credentials" % p.pid, 200, self._list_body(p, [], len(pages)),
                                  query={"status": status_name, "page": {"matches": "([%d-9]|[1-9][0-9]+)" % min(len(pages), 9)}}, scenario=sc, required=st,
                                  priority=2) if len(pages) < 10 else mapping("GET", "/none", 404))
        for c in creds:
            cur = {"Started": c["status"], "P1": "SUSPENDED" if c["status"] in ("VALID", "SUSPENDED") else c["status"],
                   "P2": "SUSPENDED" if c["status"] in ("VALID", "SUSPENDED") else c["status"]}
            for st, status_name in cur.items():
                ms.append(mapping("GET", base + "/credentials/" + c["id"], 200, self._cred_body(p, c, status_name), scenario=sc, required=st))
        # PATCH on any credential: the phase moves, every answer is 200
        any_cred = base + "/credentials/.*"
        ms.append(mapping("PATCH", any_cred, 200, self._cred_body(p, creds[0], "SUSPENDED"), path_regex=True,
                          body_patterns=[json_status("SUSPENDED")], scenario=sc, required="Started", new_state="P1"))
        ms.append(mapping("PATCH", any_cred, 200, self._cred_body(p, creds[0], "SUSPENDED"), path_regex=True,
                          body_patterns=[json_status("SUSPENDED")], scenario=sc, required="P1"))
        ms.append(mapping("PATCH", any_cred, 200, self._cred_body(p, creds[0], "REVOKED"), path_regex=True,
                          body_patterns=[json_status("REVOKED")], scenario=sc, required="Started", new_state="P2"))
        ms.append(mapping("PATCH", any_cred, 200, self._cred_body(p, creds[0], "REVOKED"), path_regex=True,
                          body_patterns=[json_status("REVOKED")], scenario=sc, required="P1", new_state="P2"))
        ms.append(mapping("PATCH", any_cred, 200, self._cred_body(p, creds[0], "REVOKED"), path_regex=True,
                          body_patterns=[json_status("REVOKED")], scenario=sc, required="P2"))
        if not creds:
            return []
        return ms

    # ---- catalogue, onboarding, users and roles
    def _catalogue_mappings(self, p):
        c = p.catalogue
        if c is None:
            if "PROVIDER" in p.roles:
                c = ("active", 0)
            else:
                return []
        path = config.CATALOGUE + "/participants/%s/activeResourceDescriptionSummary" % p.pid
        if c[0] == "active":
            body = {"participantId": p.pid, "active": c[1], "countedAt": iso()}
            contracts.validate("catalogue", "ActiveResourceDescriptionSummary", body)
            return [mapping("GET", path, 200, body)]
        if c[0] == "status":
            body = problem("catalogue", "dependencyUnavailable", c[1])
            contracts.validate("catalogue", "Problem", body)
            return [mapping("GET", path, c[1], body)]
        if c[0] == "conflict":
            body = problem("catalogue", "invalidState", 409)
            contracts.validate("catalogue", "Problem", body)
            return [mapping("GET", path, 409, body)]
        if c[0] == "silent":
            body = {"participantId": p.pid, "active": 0, "countedAt": iso()}
            return [mapping("GET", path, 200, body, delay=c[1])]
        raise AssertionError("unknown catalogue mode %r" % (c,))

    def _onboarding_mappings(self, p):
        path = config.ONBOARDING + "/participants/%s/tier1Users" % p.pid
        if p.onboarding == "503":
            return [mapping("GET", path, 503, {"type": "about:blank", "title": "down", "status": 503})]
        return [mapping("GET", path, 200, {"participantId": p.pid, "userIds": [u["id"] for u in p.tier1], "recordedBy": "ONBOARDING"})]

    def _user_body(self, u, enabled):
        body = {"id": u["id"], "username": u["username"], "firstName": u["firstName"], "lastName": u["lastName"],
                "email": u["email"], "roles": u["roles"], "enabled": enabled, "federated": False}
        contracts.validate("usersroles", "User", body)
        return body

    def _user_mappings(self, p):
        ms = []
        for u in p.tier1:
            faults = p.user_faults.get(u["id"], {})
            path = config.USERSROLES + "/users/" + u["id"]
            sc = "usr-" + u["id"]
            if faults.get("get") == 404:
                ms.append(mapping("GET", path, 404, {"type": "about:blank", "title": "not found", "status": 404}))
                ms.append(mapping("PUT", path, 404, {"type": "about:blank", "title": "not found", "status": 404}))
                continue
            ms.append(mapping("GET", path, 200, self._user_body(u, u["enabled"]), scenario=sc, required="Started"))
            ms.append(mapping("GET", path, 200, self._user_body(u, False), scenario=sc, required="DISABLED"))
            if faults.get("put"):
                ms.append(mapping("PUT", path, faults["put"], {"type": "about:blank", "title": "down", "status": faults["put"]}, scenario=sc, required="Started"))
            else:
                ms.append(mapping("PUT", path, 204, None, scenario=sc, required="Started", new_state="DISABLED"))
            ms.append(mapping("PUT", path, 204, None, scenario=sc, required="DISABLED"))
        return ms

    # ---- agents
    def _cm_mappings(self, p, a):
        kind = a.cm[0]
        path = config.CONTRACT_PATH
        host = a.fqdn

        def ok(ag, ne):
            body = {"agreements": ag, "negotiations": ne, "countedAt": iso()}
            contracts.validate("contractmanager", "ActiveContractSummary", body)
            return body
        if kind in ("none", "unreachable", "untrusted"):
            return []
        if kind == "counts":
            return [mapping("GET", path, 200, ok(a.cm[1], a.cm[2]), host=host)]
        if kind == "slow_ok":
            return [mapping("GET", path, 200, ok(a.cm[2], a.cm[3]), host=host, delay=a.cm[1])]
        if kind == "delay":      # never answers within the 10 s call timeout
            return [mapping("GET", path, 200, ok(0, 0), host=host, delay=a.cm[1])]
        if kind == "status":
            code = a.cm[1]
            ptype = {401: "authenticationRequired", 403: "accessDenied", 500: "internalError", 503: "dependencyUnavailable", 504: "dependencyTimeout"}.get(code)
            if ptype:
                body = problem("contractManager", ptype, code)
                contracts.validate("contractmanager", "Problem", body)
                return [mapping("GET", path, code, body, host=host, content_type="application/problem+json")]
            return [mapping("GET", path, code, None, host=host)]
        if kind == "bad_body":
            body = {"agreements": 0, "countedAt": iso()} if a.cm[1] == "missing" else {"agreements": 0, "negotiations": -1, "countedAt": iso()}
            return [mapping("GET", path, 200, body, host=host)]
        if kind == "reset":
            return [mapping("GET", path, 200, None, host=host, fault="CONNECTION_RESET_BY_PEER")]
        if kind == "retry_ok":   # first call hangs past the timeout, the retry answers
            sc = "cm-%s-%s" % (self.rid[:8], a.fqdn)
            return [mapping("GET", path, 200, ok(a.cm[1], a.cm[2]), host=host, delay=12000, scenario=sc, required="Started", new_state="second"),
                    mapping("GET", path, 200, ok(a.cm[1], a.cm[2]), host=host, scenario=sc, required="second")]
        raise AssertionError("unknown agent mode %r" % (a.cm,))

    # ---- journals
    def idp_events(self, p):
        """Calls of the service to the Identity Provider stub about participant p, oldest first."""
        cred_ids = {c["id"] for c in p.creds}
        out = []
        for r in stubs.find(path_pattern=config.IDP + "/.*"):
            rest = r.path[len(config.IDP):]
            m = re.match(r"^/participants/([^/]+)(/status|/credentials)?$", rest)
            ev = None
            if m and m.group(1) == p.pid:
                tail = m.group(2)
                if tail is None and r.method == "GET":
                    ev = ("get_participant", None, None)
                elif tail == "/status" and r.method == "GET":
                    ev = ("get_status", None, None)
                elif tail == "/status" and r.method == "PUT":
                    ev = ("put_status", (r.json() or {}).get("status"), None)
                elif tail == "/credentials" and r.method == "GET":
                    ev = ("list", r.param("status"), None)
            else:
                m2 = re.match(r"^/credentials/([^/]+)$", rest)
                if m2 and m2.group(1) in cred_ids:
                    cid = m2.group(1)
                    if r.method == "PATCH":
                        ev = ("patch", (r.json() or {}).get("status"), cid)
                    elif r.method == "GET":
                        ev = ("get_cred", None, cid)
            if ev:
                out.append({"kind": ev[0], "arg": ev[1], "cred": ev[2], "ts": r.ts, "req": r})
        return out

    def agent_calls(self, host=None):
        out = []
        for r in agents.find(method="GET", path_pattern=re.escape(config.CONTRACT_PATH)):
            h = r.headers.get("host", "").split(":")[0]
            if host is None or h == host:
                out.append(r)
        return out

    def neighbour_calls(self, base_path, needle):
        return [r for r in stubs.find(path_pattern=base_path + "/.*") if needle in r.path]


def json_status_bool(value):
    return {"matchesJsonPath": {"expression": "$.enabled", "equalTo": "true" if value else "false"}}


def new_tier1_user(rid, enabled=True, roles=("R1", "R2")):
    uid = str(uuid.uuid4())
    return {"id": uid, "enabled": enabled, "username": "user-%s" % uid[:8], "firstName": "First", "lastName": "Last",
            "email": "user-%s@acme.example" % uid[:8], "roles": list(roles)}
