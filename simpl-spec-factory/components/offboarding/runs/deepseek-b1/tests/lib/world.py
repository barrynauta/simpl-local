"""The neighbours as one scenario sees them: a participant with its agents, credentials and accounts.

A Participant is a model; install() turns it into WireMock mappings. State is kept by WireMock
scenarios, so the stubs answer the changed value after the call that changes it:
  - participant status: PUT .../status moves the scenario to OFFBOARDING or OFFBOARDED;
  - credentials: the first successful suspension moves the scenario to 'suspended'.
After each call to the service, sync() applies the successful writes in the journal to the model and
installs fresh mappings, so a repeat sees exactly the state the service left behind.
"""
import itertools
import random
import uuid
from collections import OrderedDict

import requests

from lib import config, stubdata
from lib.wiremock import WireMock, json_response

stubs = WireMock(config.STUBS_URL)
agents_server = WireMock(config.AGENTS_ADMIN_URL)

IDP = "/idp/tier1/v2"
CATALOGUE = "/catalogue/v1"
ONBOARDING = "/onboarding/v1"
USERS = "/usersroles"
SUMMARY_PATH = "/contract/v1/activeContractSummary"
CRED_STATUSES = ["VALID", "SUSPENDED", "REVOKED", "EXPIRED"]
BASE58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

_host_counter = itertools.count(random.randrange(60))
_burned_hosts = set()
_cert_ids = {}


def next_host():
    for _ in range(120):
        host = f"agent-{next(_host_counter) % 60 + 1:02d}.example"
        if host not in _burned_hosts:
            return host
    raise AssertionError("every agent host of the pool is used up by circuit breaker scenarios")


def burn_host(host):
    _burned_hosts.add(host)


def cert_credential_id(host):
    if host not in _cert_ids:
        r = requests.get(f"{config.AGENTS_ADMIN_URL}/test-fixtures/agent-credential-id/{host}", timeout=20)
        assert r.status_code == 200, f"credential id fixture for {host}: {r.status_code} {r.text[:200]}"
        _cert_ids[host] = r.text.strip().strip('"')
    return _cert_ids[host]


def random_credential_id():
    return "z" + "".join(random.choice(BASE58) for _ in range(46))


class Credential:
    def __init__(self, alias, cid, status, agent):
        self.alias, self.id, self.status, self.agent = alias, cid, status, agent
        self.suspend_fail = None      # http status the suspension answers with
        self.revoke_fail = None       # http status the revocation answers with
        self.revoke_hold = False      # the revocation is never answered in time
        self.read_status = None       # status the single read shows, whatever the list says
        self.read_fail = None         # http status the single read answers with


class Agent:
    def __init__(self, alias, host, cred_alias, status="VALID"):
        self.alias, self.host, self.cred_alias, self.status = alias, host, cred_alias, status
        self.cert_id = None           # credentialId the Identity Provider records for the agent
        self.answers = [("summary", 0, 0)]


class User:
    def __init__(self, alias):
        self.alias = alias
        self.id = str(uuid.uuid4())
        self.enabled = True
        self.roles = ["R1", "R2"]
        self.put_fail = None
        self.unknown = False
        self.recorded = True
        self.organization = None


class Participant:
    def __init__(self, name, owner, pid=None):
        self.name = name
        self.id = pid or str(uuid.uuid4())
        self.owner = owner + "/" + self.id
        self.exists = True
        self.status = "ACTIVE"
        self.organization = f"ACME Corp {self.id[:8]}"
        self.email = f"legal.{self.id[:8]}@acme.example"
        self.authority = False
        self.roles = ["CONSUMER"]
        self.agents = OrderedDict()
        self.credentials = OrderedDict()
        self.users = OrderedDict()
        self.catalogue = ("count", 0)
        self.onboarding = None            # None: answers the recorded ids; or ("status", code)
        self.read_fail = None             # http status of every read of P
        self.read_fail_after_mark = None  # http status of reads once PUT OFFBOARDING was tried
        self.put = {}                     # target status -> ("fail", code) | ("delay", ms) | ("hold",)
        self.generation = 0
        self.installed_at = None

    # ---- building the model -------------------------------------------------
    def add_agent(self, alias, status="VALID", host=None, credential=True):
        host = host or next_host()
        agent = Agent(alias, host, alias, status)
        resolvable = host.startswith("agent-") and host[6:8].isdigit()
        agent.cert_id = cert_credential_id(host) if resolvable else random_credential_id()
        self.agents[alias] = agent
        if credential:
            self.credentials[alias] = Credential(alias, agent.cert_id, status, alias)
        return agent

    def add_credential(self, alias, status="VALID", agent="a"):
        if alias in self.agents:
            self.credentials[alias] = Credential(alias, self.agents[alias].cert_id, status, alias)
            self.agents[alias].status = status
        else:
            self.credentials[alias] = Credential(alias, random_credential_id(), status, agent)
        return self.credentials[alias]

    def add_user(self, alias, recorded=True):
        user = User(alias)
        user.recorded = recorded
        self.users[alias] = user
        return user

    def cred(self, alias):
        assert alias in self.credentials, f"{self.name} has no credential '{alias}'"
        return self.credentials[alias]

    def agent(self, alias):
        assert alias in self.agents, f"{self.name} has no agent '{alias}'"
        return self.agents[alias]

    # ---- turning the model into mappings ------------------------------------
    def cleanup(self):
        stubs.remove_owner(self.owner)
        agents_server.remove_owner(self.owner)

    def install(self):
        self.cleanup()
        self.generation += 1
        self._install_participant()
        self._install_credentials()
        self._install_users()
        self._install_catalogue()
        self._install_agents()

    def _body(self, status):
        entries = []
        for a in self.agents.values():
            cred = self.credentials.get(a.cred_alias)
            entries.append(stubdata.agent_entry(a.cert_id, cred.status if cred else a.status, a.host))
        return stubdata.participant(self.id, self.organization, status, self.roles, entries,
                                    self.email, self.authority)

    def _install_participant(self):
        base = f"{IDP}/participants/{self.id}"
        if not self.exists:
            for path in (base, base + "/status"):
                stubs.add({"method": "ANY", "urlPath": path},
                          json_response({"type": "about:blank", "title": "Not Found", "status": 404}, 404,
                                        problem=True), self.owner)
            stubs.add({"method": "GET", "urlPath": base + "/credentials"},
                      json_response({"type": "about:blank", "title": "Not Found", "status": 404}, 404,
                                    problem=True), self.owner)
            return
        scenario = f"status-{self.id}-{self.generation}"
        for state in ("Started", "OFFBOARDING", "OFFBOARDED", "MARKTRIED"):
            shown = self.status if state in ("Started", "MARKTRIED") else state
            fail = self.read_fail
            if state != "Started" and self.read_fail_after_mark:
                fail = self.read_fail_after_mark
            for path, body in ((base, self._body(shown)),
                               (base + "/status", stubdata.participant_status(self.id, shown))):
                res = (json_response(stubdata.problem("identityProvider", fail), fail, problem=True)
                       if fail else json_response(body))
                stubs.add({"method": "GET", "urlPath": path}, res, self.owner,
                          scenario=scenario, state=state)
        for target in ("OFFBOARDING", "OFFBOARDED"):
            request = {"method": "PUT", "urlPath": base + "/status",
                       "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}]}
            how = self.put.get(target)
            ok = json_response(self._body(target))
            if how is None:
                stubs.add(request, ok, self.owner, scenario=scenario, new_state=target)
            elif how[0] == "fail":
                res = json_response(stubdata.problem("identityProvider", how[1]), how[1], problem=True)
                stubs.add(request, res, self.owner, scenario=scenario,
                          new_state="MARKTRIED" if target == "OFFBOARDING" else None)
            elif how[0] == "always_delay":
                # the change is made at once; every answer is late, retries included
                stubs.add(request, json_response(self._body(target), delay_ms=how[1]), self.owner,
                          scenario=scenario, new_state=target)
            elif how[0] == "delay":
                # the change is made at once; only the first answer is late
                stubs.add(request, ok, self.owner, priority=3, scenario=scenario, new_state=target)
                stubs.add(request, json_response(self._body(target), delay_ms=how[1]), self.owner,
                          priority=2, scenario=scenario, state="Started" if target == "OFFBOARDING"
                          else "OFFBOARDING", new_state=target)

    def _list(self, creds_with_status, request_status, scenario, state):
        path = f"{IDP}/participants/{self.id}/credentials"
        total = len(creds_with_status)
        query = {"status": {"equalTo": request_status}} if request_status else {}
        priority = 3 if request_status else 4
        pages = max(1, (total + 99) // 100) + 1
        for page in range(pages):
            chunk = creds_with_status[page * 100:(page + 1) * 100]
            items = [stubdata.credential(c.id, s, self.id, self.organization) for c, s in chunk]
            body = stubdata.credential_page(items, page, 100, total)
            q = dict(query)
            if page:
                q["page"] = {"equalTo": str(page)}
            request = {"method": "GET", "urlPath": path}
            if q:
                request["queryParameters"] = q
            stubs.add(request, json_response(body), self.owner, priority=priority - (1 if page else 0),
                      scenario=scenario, state=state)

    def _after_suspension(self, c):
        return "SUSPENDED" if c.status == "VALID" and not c.suspend_fail else c.status

    def _install_credentials(self):
        if not self.exists:
            return
        scenario = f"creds-{self.id}-{self.generation}"
        for state in ("Started", "suspended"):
            view = [(c, c.status if state == "Started" else self._after_suspension(c))
                    for c in self.credentials.values()]
            for status in CRED_STATUSES:
                self._list([(c, s) for c, s in view if s == status], status, scenario, state)
            self._list(view, None, scenario, state)
            for c, s in view:
                if c.read_fail:
                    res = json_response(stubdata.problem("identityProvider", c.read_fail), c.read_fail,
                                        problem=True)
                else:
                    res = json_response(stubdata.credential(c.id, c.read_status or s, self.id,
                                                            self.organization))
                stubs.add({"method": "GET", "urlPath": f"{IDP}/credentials/{c.id}"}, res, self.owner,
                          scenario=scenario, state=state)
        for c in self.credentials.values():
            for target, fail in (("SUSPENDED", c.suspend_fail), ("REVOKED", c.revoke_fail)):
                request = {"method": "PATCH", "urlPath": f"{IDP}/credentials/{c.id}",
                           "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}]}
                new_state = None
                if target == "REVOKED" and c.revoke_hold:
                    res = json_response(stubdata.problem("identityProvider", 503), 503, delay_ms=120000,
                                        problem=True)
                elif fail:
                    res = json_response(stubdata.problem("identityProvider", fail), fail, problem=True)
                else:
                    res = json_response(stubdata.credential(c.id, target, self.id, self.organization))
                    if target == "SUSPENDED":
                        new_state = "suspended"
                stubs.add(request, res, self.owner, scenario=scenario if new_state else None,
                          new_state=new_state)

    def _install_users(self):
        recorded = [u.id for u in self.users.values() if u.recorded]
        if self.onboarding:
            code = self.onboarding[1]
            res = json_response(stubdata.problem("onboarding", code), code, problem=True)
        else:
            res = json_response(stubdata.tier1_users(self.id, recorded))
        stubs.add({"method": "GET", "urlPath": f"{ONBOARDING}/participants/{self.id}/tier1Users"}, res,
                  self.owner)
        for u in self.users.values():
            path = f"{USERS}/users/{u.id}"
            if u.unknown:
                stubs.add({"method": "ANY", "urlPath": path},
                          json_response({"type": "about:blank", "title": "Not Found", "status": 404}, 404,
                                        problem=True), self.owner)
                continue
            scenario = f"user-{u.id}-{self.generation}"
            for state in ("Started", "disabled"):
                body = stubdata.user(u.id, u.alias, u.enabled and state == "Started", u.roles)
                stubs.add({"method": "GET", "urlPath": path}, json_response(body), self.owner,
                          scenario=scenario, state=state)
            if u.put_fail:
                stubs.add({"method": "PUT", "urlPath": path},
                          json_response({"type": "about:blank", "title": "error", "status": u.put_fail},
                                        u.put_fail, problem=True), self.owner)
            else:
                stubs.add({"method": "PUT", "urlPath": path}, {"status": 204}, self.owner,
                          scenario=scenario, new_state="disabled")

    def _install_catalogue(self):
        request = {"method": "GET",
                   "urlPath": f"{CATALOGUE}/participants/{self.id}/activeResourceDescriptionSummary"}
        kind = self.catalogue[0]
        if kind == "count":
            res = json_response(stubdata.catalogue_summary(self.id, self.catalogue[1]))
        elif kind == "status":
            code = self.catalogue[1]
            res = json_response(stubdata.problem("catalogue", code), code, problem=True)
        else:  # silent
            res = json_response(stubdata.catalogue_summary(self.id, 0), delay_ms=120000)
        stubs.add(request, res, self.owner)

    def _install_agents(self):
        for agent in self.agents.values():
            self._install_agent(agent)

    def _install_agent(self, agent):
        request = {"method": "GET", "urlPath": SUMMARY_PATH,
                   "headers": {"Host": {"matches": agent.host.replace(".", "\\.") + "(:[0-9]+)?"}}}
        scenario = f"agent-{self.id}-{agent.alias}-{self.generation}"
        count = len(agent.answers)
        for index, answer in enumerate(agent.answers):
            state = "Started" if index == 0 else f"try{index}"
            new_state = f"try{index + 1}" if index + 1 < count else None
            agents_server.add(request, self._agent_response(answer), self.owner,
                              scenario=scenario if count > 1 else None,
                              state=state if count > 1 else None, new_state=new_state)

    @staticmethod
    def _agent_response(answer):
        kind = answer[0]
        if kind == "summary":
            delay = answer[3] if len(answer) > 3 else 0
            return json_response(stubdata.contract_summary(answer[1], answer[2]), delay_ms=delay)
        if kind == "status":
            code = answer[1]
            if code == 404:
                return {"status": 404}
            return json_response(stubdata.problem("contractManager", code), code, problem=True)
        if kind == "raw":
            return {"status": 200, "headers": {"Content-Type": "application/json"}, "body": answer[1]}
        # silent: far beyond the 10 second limit of a call
        return json_response(stubdata.contract_summary(0, 0), delay_ms=answer[1])

    # ---- journal ------------------------------------------------------------
    def stub_calls(self, since):
        """Calls to the governance authority stubs that concern this participant."""
        ids = [self.id] + [c.id for c in self.credentials.values()] + [u.id for u in self.users.values()]
        return [e for e in stubs.events(since) if any(i in e["path"] for i in ids)]

    def agent_calls(self, since, alias=None):
        hosts = [self.agent(alias).host] if alias else [a.host for a in self.agents.values()]
        return [e for e in agents_server.events(since)
                if e["headers"].get("host", "").split(":")[0] in hosts]

    def sync(self):
        """Apply the writes the service made to the model and install fresh mappings."""
        if self.installed_at is None or not self.exists:
            return
        changed = False
        by_id = {c.id: c for c in self.credentials.values()}
        users = {u.id: u for u in self.users.values()}
        for e in self.stub_calls(self.installed_at):
            ok = e["status"] and 200 <= e["status"] < 300
            if not ok:
                continue
            tail = e["path"].rsplit("/", 1)[-1]
            if e["method"] == "PUT" and e["path"] == f"{IDP}/participants/{self.id}/status":
                self.status = (e["json"] or {}).get("status", self.status)
                changed = True
            elif e["method"] == "PATCH" and tail in by_id:
                by_id[tail].status = (e["json"] or {}).get("status", by_id[tail].status)
                changed = True
            elif e["method"] == "PUT" and tail in users:
                users[tail].enabled = False
                changed = True
        if changed:
            self.put.pop("OFFBOARDING", None) if self.status != "ACTIVE" else None
            self.apply()

    def apply(self):
        """Install the mappings and remember from when the journal is new."""
        self.install()
        self.installed_at = stubs.mark()
