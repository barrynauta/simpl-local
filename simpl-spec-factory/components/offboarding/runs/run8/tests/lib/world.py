"""The participant a scenario creates, and the stub mappings that describe it.

The model is the single source: install() writes every mapping of one participant from it, after validating
each canned answer against the neighbour's contract. WireMock scenarios keep state (participant status,
credential status, account enabled) so that a read after a change shows the changed value (E113, E116, E124).
"""
import json
import random
import uuid
import requests
from lib import config, contracts, wire

IDP = "/idp/tier1/v2"
NOW = "2026-01-15T09:00:00Z"
B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
JSON = {"Content-Type": "application/json"}
FAULT = "CONNECTION_RESET_BY_PEER"


def new_credential_id():
    return "z" + "".join(random.choice(B58) for _ in range(46))


def response(status=200, body=None, delay=None, fault=None):
    if fault:
        r = {"fault": fault}
    else:
        r = {"status": status}
        if body is not None:
            r["jsonBody"] = body
            r["headers"] = dict(JSON)
            if status >= 400:
                r["headers"] = {"Content-Type": "application/problem+json"}
    if delay:
        r["fixedDelayMilliseconds"] = int(delay * 1000)
    return r


def problem(status, service="identityProvider", kind=None):
    kinds = {400: "invalidInput", 401: "authenticationRequired", 403: "accessDenied", 404: "resourceNotFound",
             409: "invalidState", 500: "internalError", 502: "dependencyUnavailable",
             503: "dependencyUnavailable", 504: "dependencyTimeout"}
    kind = kind or kinds.get(status, "internalError")
    return {"type": "urn:problem-type:simpl:%s:%s" % (service, kind), "title": kind, "status": status,
            "detail": "stub", "instance": "urn:uuid:" + str(uuid.uuid4())}


class Hosts:
    """Pool agent-01 to agent-60 (E112). A host whose breaker a scenario opened is not used again."""
    next = random.randrange(60)
    retired = set()
    ids = {}

    @classmethod
    def take(cls, used):
        for _ in range(60):
            cls.next = (cls.next + 1) % 60
            host = "agent-%02d.example" % (cls.next + 1)
            if host not in cls.retired and host not in used:
                return host
        raise AssertionError("no free agent host in the pool")

    @classmethod
    def credential_id(cls, host):
        if host not in cls.ids:
            r = requests.get("%s/test-fixtures/agent-credential-id/%s" % (config.AGENTS, host), timeout=10)
            assert r.status_code == 200, "no credentialId fixture for %s: %s" % (host, r.status_code)
            cls.ids[host] = r.text.strip().strip('"')
        return cls.ids[host]


class Agent:
    def __init__(self, name, host, credential_id, status="VALID"):
        self.name, self.host, self.credential_id, self.status = name, host, credential_id, status
        # kind: counts, silent (no answer set, 404), status, body, delay, sequence, fault
        self.answer = {"kind": "counts", "agreements": 0, "negotiations": 0}


class Credential:
    def __init__(self, name, credential_id, status="VALID"):
        self.name, self.id, self.status = name, credential_id, status
        self.fail = {}        # target status -> response
        self.fail_read = None
        self.read_as = None   # what getCredential answers instead of the listed status


class User:
    def __init__(self, name, enabled=True, roles=None):
        self.name = name
        self.id = str(uuid.uuid4())
        self.enabled = enabled
        self.roles = roles if roles is not None else ["ONBOARDER_M"]
        self.get_status = None
        self.put_response = None
        self.organization = None

    def body(self, enabled):
        short = self.id[:8]
        return {"id": self.id, "username": "u-" + short, "firstName": "Alex", "lastName": "Test" + short,
                "email": "u-%s@acme.example" % short, "enabled": enabled, "roles": self.roles}


class Participant:
    def __init__(self, name, rid):
        self.name, self.rid = name, rid
        self.id = str(uuid.uuid4())
        self.organization = "ACME Corp %s" % self.id[:8]
        self.email = "legal@acme-%s.example" % self.id[:8]
        self.status = "ACTIVE"
        self.authority = False
        self.roles = ["CONSUMER"]
        self.agents = {}
        self.credentials = {}
        self.users = {}
        self.onboarding = None        # override response
        self.catalogue = 0            # int or response dict
        self.put_status = {}          # OFFBOARDING/OFFBOARDED -> {"response":..., "change": bool}
        self.participant_read = None  # override response for every GET of the participant
        self.bulk = []                # many credentials, answered by one templated mapping
        self.generation = 0
        self.installed = False

    # ---- building ----
    @property
    def owner(self):
        return "p-" + self.id

    def add_agent(self, name, status="VALID", host=None, credential_id=None, credential=True):
        used = {a.host for a in self.agents.values()}
        host = host or Hosts.take(used)
        cid = credential_id or (Hosts.credential_id(host) if host.startswith("agent-") and host[6:8].isdigit()
                                else new_credential_id())
        self.agents[name] = Agent(name, host, cid, status)
        if credential:
            self.credentials[name] = Credential(name, cid, status)
        return self.agents[name]

    def add_credential(self, name, status="VALID"):
        self.credentials[name] = Credential(name, new_credential_id(), status)
        return self.credentials[name]

    def add_user(self, name, **kw):
        self.users[name] = User(name, **kw)
        return self.users[name]

    # ---- bodies ----
    def body(self, status=None):
        b = {"id": self.id, "organization": self.organization, "tierOnePublicKey": "stub-key",
             "isAuthority": self.authority, "creationTimestamp": NOW, "updateTimestamp": NOW,
             "status": status or self.status, "statusChangeTimestamp": NOW, "participantRoles": self.roles,
             "agents": [{"credentialId": a.credential_id, "credentialStatus": a.status, "tier2Fqdn": a.host,
                         "registrationTimestamp": NOW} for a in self.agents.values()]}
        if self.email:
            b["applicantEmail"] = self.email
        return contracts.validate(b, "idp-tier1-changes.yaml", "ParticipantResponse")

    def credential_body(self, cid, status):
        b = {"credentialId": cid, "status": status, "issuanceDate": NOW, "lastStatusChangeDate": NOW,
             "expiryDate": "2030-01-01T00:00:00Z",
             "participant": {"id": self.id, "organization": self.organization, "creationTimestamp": NOW,
                             "updateTimestamp": NOW}}
        return contracts.validate(b, "idp-tier1-published.yaml", "CredentialDetailResponse")

    # ---- mappings ----
    def _add(self, server, method, path, resp, priority=5, scenario=None, state=None, new_state=None, **request):
        m = {"priority": priority, "request": dict(method=method, urlPath=path, **request), "response": resp}
        if scenario:
            m["scenarioName"] = "%s-g%d" % (scenario, self.generation)
            if state:
                m["requiredScenarioState"] = state
            if new_state:
                m["newScenarioState"] = new_state
        server.add(m, self.owner)

    def remove(self):
        wire.stubs.remove(self.owner)
        wire.agents.remove(self.owner)
        self.installed = False

    def install(self):
        if self.installed:
            self.remove()
        self.generation += 1
        self.installed = True
        self._participant_mappings()
        self._credential_mappings()
        self._other_mappings()
        self._agent_mappings()

    def _participant_mappings(self):
        base = "%s/participants/%s" % (IDP, self.id)
        scenario = "status-" + self.id
        states = [("Started", self.status)] + [(s, s) for s in ("OFFBOARDING", "OFFBOARDED")]
        for state, status in states:
            if self.participant_read:
                self._add(wire.stubs, "GET", base, self.participant_read)
                self._add(wire.stubs, "GET", base + "/status", self.participant_read)
                break
            self._add(wire.stubs, "GET", base, response(200, self.body(status)), scenario=scenario, state=state)
            self._add(wire.stubs, "GET", base + "/status", response(200, contracts.validate(
                {"id": self.id, "status": status}, "idp-tier1-changes.yaml", "ParticipantStatusResponse")),
                scenario=scenario, state=state)
        for target in ("OFFBOARDING", "OFFBOARDED"):
            rule = self.put_status.get(target, {})
            resp = rule.get("response") or response(200, self.body(target))
            change = rule.get("change", "response" not in rule)
            new_state = rule.get("state") or (target if change else None)
            self._add(wire.stubs, "PUT", base + "/status", resp, scenario=scenario, new_state=new_state,
                      bodyPatterns=[{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}])
        if "BROKEN" in [r.get("state") for r in self.put_status.values()]:
            for path in (base, base + "/status"):
                self._add(wire.stubs, "GET", path, response(503, problem(503)), priority=1,
                          scenario=scenario, state="BROKEN")

    def _page(self, items, page):
        return response(200, contracts.validate(
            {"page": page, "pageSize": 100, "total": len(items), "items": items[page * 100:(page + 1) * 100],
             "renew": {"requested": False}}, "idp-tier1-published.yaml", "CredentialsPagedResponse"))

    def _credential_mappings(self):
        path = "%s/participants/%s/credentials" % (IDP, self.id)
        listed = list(self.credentials.values()) + self.bulk
        for status in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
            if status == "SUSPENDED":
                # what the Identity Provider holds once the suspensions that can succeed have been made (D130)
                chosen = [c for c in listed if c.status == "SUSPENDED"
                          or (c.status == "VALID" and "SUSPENDED" not in c.fail)]
            else:
                chosen = [c for c in listed if c.status == status]
            items = [self.credential_body(c.id, status) for c in chosen]
            query = {"status": {"equalTo": status}}
            self._add(wire.stubs, "GET", path, self._page(items, 0), priority=5, queryParameters=query)
            for page in range(1, len(items) // 100 + 2):
                self._add(wire.stubs, "GET", path, self._page(items, page), priority=3,
                          queryParameters=dict(query, page={"equalTo": str(page)}))
        self._add(wire.stubs, "GET", path, self._page([self.credential_body(c.id, c.status) for c in listed], 0),
                  priority=9)
        for c in self.credentials.values():
            url = "%s/credentials/%s" % (IDP, c.id)
            scenario = "cred-%s-%s" % (self.id, c.id)
            for state in ("Started", "SUSPENDED", "REVOKED"):
                status = c.status if state == "Started" else state
                if c.read_as:
                    status = c.read_as
                resp = c.fail_read or response(200, self.credential_body(c.id, status))
                self._add(wire.stubs, "GET", url, resp, scenario=scenario, state=state)
            for target in ("SUSPENDED", "REVOKED"):
                failure = c.fail.get(target)
                self._add(wire.stubs, "PATCH", url,
                          failure or response(200, self.credential_body(c.id, target)),
                          scenario=scenario, new_state=None if failure else target,
                          bodyPatterns=[{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}])
        if self.bulk:
            ids = "|".join(c.id for c in self.bulk)
            template = json.dumps(self.credential_body("BULKID", "SUSPENDED")).replace(
                "BULKID", "{{request.pathSegments.[4]}}")
            # separate mappings: a read answers SUSPENDED, a PATCH answers the status it asked for (E116)
            url = "%s/credentials/(%s)" % (IDP, ids)
            patched = template.replace('"status": "SUSPENDED"', '"status": "{{jsonPath request.body \'$.status\'}}"')
            assert patched != template
            for method, body in (("GET", template), ("PATCH", patched)):
                wire.stubs.add({"priority": 6, "request": {"method": method, "urlPathPattern": url},
                                "response": {"status": 200, "headers": dict(JSON), "body": body,
                                             "transformers": ["response-template"]}}, self.owner)

    def _other_mappings(self):
        cat = self.catalogue
        if isinstance(cat, int):
            cat = response(200, contracts.validate({"participantId": self.id, "active": cat, "countedAt": NOW},
                                                   "catalogue.yaml", "ActiveResourceDescriptionSummary"))
        self._add(wire.stubs, "GET", "/catalogue/v1/participants/%s/activeResourceDescriptionSummary" % self.id, cat)
        tier1 = self.onboarding or response(200, {"participantId": self.id,
                                                  "userIds": [u.id for u in self.users.values()],
                                                  "recordedBy": "ONBOARDING"})
        self._add(wire.stubs, "GET", "/onboarding/v1/participants/%s/tier1Users" % self.id, tier1)
        for u in self.users.values():
            url = "/usersroles/users/" + u.id
            scenario = "user-%s-%s" % (self.id, u.id)
            for state, enabled in (("Started", u.enabled), ("DISABLED", False)):
                body = contracts.validate(u.body(enabled), "usersroles-published.yaml", "User")
                if u.organization:
                    body = dict(body, organization=u.organization)
                resp = response(u.get_status) if u.get_status else response(200, body)
                self._add(wire.stubs, "GET", url, resp, scenario=scenario, state=state)
            put = u.put_response or (response(u.get_status) if u.get_status else response(204))
            self._add(wire.stubs, "PUT", url, put, scenario=scenario,
                      new_state="DISABLED" if not u.put_response else None)

    def counts(self, agreements, negotiations, delay=None):
        return response(200, contracts.validate(
            {"agreements": agreements, "negotiations": negotiations, "countedAt": NOW},
            "contractmanager.yaml", "ActiveContractSummary"), delay=delay)

    def _agent_mappings(self):
        path = "/contract/v1/activeContractSummary"
        for a in self.agents.values():
            host = {"headers": {"Host": {"matches": a.host.replace(".", "\\.") + "(:[0-9]+)?"}}}
            kind = a.answer["kind"]
            if kind == "silent":
                continue
            if kind == "counts":
                resp = self.counts(a.answer["agreements"], a.answer["negotiations"], a.answer.get("delay"))
            elif kind == "status":
                resp = response(a.answer["status"], problem(a.answer["status"], "contractManager"))
            elif kind == "body":
                resp = {"status": 200, "headers": dict(JSON), "body": a.answer["body"]}
            elif kind == "timeout":
                resp = self.counts(0, 0, delay=15)
            elif kind == "slow_then_ok":
                scenario = "agent-%s-%s" % (self.id, a.host)
                self._add(wire.agents, "GET", path, self.counts(0, 0, delay=15), scenario=scenario,
                          state="Started", new_state="SECOND", **host)
                self._add(wire.agents, "GET", path, self.counts(0, 0), scenario=scenario, state="SECOND", **host)
                continue
            self._add(wire.agents, "GET", path, resp, **host)

    # ---- the state the service left behind ----
    def sync(self):
        """Take over every successful change from the journal, so that a re-install keeps it."""
        by_id = {c.id: c for c in list(self.credentials.values()) + self.bulk}
        users = {u.id: u for u in self.users.values()}
        for e in wire.stubs.events(self.since):
            if not 200 <= e["status"] < 300:
                continue
            path = e["url"].split("?")[0]
            if e["method"] == "PUT" and path == "%s/participants/%s/status" % (IDP, self.id):
                self.status = json.loads(e["body"])["status"]
            elif e["method"] == "PATCH" and path.startswith(IDP + "/credentials/"):
                c = by_id.get(path.rsplit("/", 1)[1])
                if c:
                    c.status = json.loads(e["body"])["status"]
                    for a in self.agents.values():
                        if a.credential_id == c.id:
                            a.status = c.status
            elif e["method"] == "PUT" and path.startswith("/usersroles/users/"):
                u = users.get(path.rsplit("/", 1)[1])
                if u:
                    u.enabled = False

    since = 0
