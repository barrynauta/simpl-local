"""Neighbour answers per participant, set in the WireMock stubs (decisions D103, D105, D108, E102, E103).

A ParticipantSpec describes what the Identity Provider, the Catalogue, Onboarding and Users and Roles answer for one
participant; install() writes the mappings. A change between two steps re-installs them (D103: the test changes
the stub's answer between the steps). The Identity Provider mappings follow the status the Offboarding service sets
(a WireMock scenario per install), so a status read back after a change shows the change.
"""
import datetime as dt
import json
import random
import re
import uuid

from . import config

B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
REAL_AGENTS = {"agent-a.example", "agent-b.example", "agent-c.example", "agent-q.example", "agent-r.example"}
PROBLEM = "application/problem+json"
NOW = "2026-12-01T10:00:00Z"
_agent_credential_id = None


def random_credential_id():
    return "z" + "".join(random.choice(B58) for _ in range(66))


def agent_credential_id(agents_wm):
    """credentialId of the agents' server certificate, served by the stack as a fixture (D104, E103)."""
    global _agent_credential_id
    if _agent_credential_id is None:
        resp = agents_wm.get("/test-fixtures/agent-credential-id")
        if resp.status_code != 200 or not resp.text.strip():
            raise AssertionError(f"agent credential id fixture not served: {resp.status_code}")
        _agent_credential_id = resp.text.strip()
    return _agent_credential_id


def problem(status, ptype, title="Error"):
    return {"status": status, "headers": {"Content-Type": PROBLEM},
            "jsonBody": {"type": ptype, "title": title, "status": status, "detail": title,
                         "instance": "urn:uuid:" + str(uuid.uuid4())}}


# The load test sets this to 100 so every stub it installs answers in 100 ms (Q101 condition).
DEFAULT_DELAY_MS = None


def ok(body, delay_ms=None):
    r = {"status": 200, "headers": {"Content-Type": "application/json"}, "jsonBody": body}
    delay_ms = delay_ms or DEFAULT_DELAY_MS
    if delay_ms:
        r["fixedDelayMilliseconds"] = delay_ms
    return r


def fault_response(kind, ptype_prefix="urn:problem-type:simpl:identity-provider:"):
    """Answers for the fault words used in the features."""
    if kind == "unreachable":
        return {"fault": "CONNECTION_RESET_BY_PEER"}
    if kind == "malformed":
        return {"status": 200, "headers": {"Content-Type": "application/json"}, "body": "{not json"}
    m = re.fullmatch(r"(\d{3})", str(kind))
    if m:
        code = int(m.group(1))
        names = {400: "invalidInput", 401: "authenticationRequired", 403: "accessDenied", 404: "resourceNotFound",
                 409: "invalidState", 500: "internalError", 502: "badGateway", 503: "dependencyUnavailable",
                 504: "dependencyTimeout"}
        return problem(code, ptype_prefix + names.get(code, "error"))
    raise ValueError("unknown fault " + str(kind))


class AgentSpec:
    def __init__(self, host, credential_status, credential_id):
        self.host = host
        self.credential_status = credential_status
        self.credential_id = credential_id


class ParticipantSpec:
    def __init__(self, alias):
        self.alias = alias
        self.id = str(uuid.uuid4())
        self.exists = True
        self.status = "ACTIVE"
        self.is_authority = False          # None: member absent from the answer
        self.roles = ["PROVIDER", "CONSUMER"]
        self.applicant_email = "legal-%s@acme.example" % self.id[:8]
        self.organization = "ACME Corp " + self.id[:8]
        self.agents = []
        self.credentials = {"VALID": [], "SUSPENDED": [], "REVOKED": [], "EXPIRED": []}
        self.credential_faults = {}         # cid -> {"SUSPENDED": kind, "REVOKED": kind}
        self.read_fault = None              # fault of the participant read
        self.status_put = {}                # "OFFBOARDING"/"OFFBOARDED" -> kind ("503", "409", "slow-applied")
        self.catalogue = 0                  # int, or a fault word ("503", "409", "hang", "unreachable")
        self.tier1 = []                     # list of user ids, or a fault word
        self.users = {}                     # uid -> dict(enabled, exists, put_fault, roles, ...)
        self.mapping_ids = []
        self.installs = 0
        self.status_pinned = False          # a step set the status explicitly after the last install

    # ---- answers ---------------------------------------------------------------------------------------------
    def participant_body(self, status):
        body = {"id": self.id, "organization": self.organization,
                "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\nMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE\n-----END PUBLIC KEY-----",
                "status": status, "statusChangeTimestamp": NOW, "participantRoles": list(self.roles),
                "agents": [{"credentialId": a.credential_id, "credentialStatus": a.credential_status,
                            "tier2Fqdn": a.host, "registrationTimestamp": "2025-01-21T14:00:00Z"} for a in self.agents],
                "creationTimestamp": "2025-01-20T17:32:28Z", "updateTimestamp": NOW}
        if self.applicant_email is not None:
            body["applicantEmail"] = self.applicant_email
        if self.is_authority is not None:
            body["isAuthority"] = self.is_authority
        return body

    def credential_body(self, cid, status):
        return {"credentialId": cid, "status": status, "issuanceDate": "2025-01-21T14:00:00Z",
                "expiryDate": "2027-01-21T14:00:00Z", "lastStatusChangeDate": NOW,
                "participant": {"id": self.id, "organization": self.organization,
                                "tierOnePublicKey": "x", "creationTimestamp": "2025-01-20T17:32:28Z",
                                "updateTimestamp": NOW}}

    def all_credential_ids(self):
        return [c for s in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED") for c in self.credentials[s]]

    def user_body(self, uid):
        u = self.users[uid]
        return {"id": uid, "username": u.get("username", "user-" + uid[:8]), "firstName": u.get("firstName", "Ann"),
                "lastName": u.get("lastName", "Smith"), "email": u.get("email", "ann-%s@acme.example" % uid[:8]),
                "enabled": u.get("enabled", True), "roles": u.get("roles", ["SD_PUBLISHER"]), "federated": False}

    # ---- installation ----------------------------------------------------------------------------------------
    def install(self, stubs_wm):
        for mid in self.mapping_ids:
            stubs_wm.remove(mid)
        self.mapping_ids = []
        self.installs += 1
        add = lambda m: self.mapping_ids.append(stubs_wm.add(m))  # noqa: E731
        idp = config.IDP_PATH
        pid = self.id
        scen = "participant-%s-%d" % (pid, self.installs)

        if not self.exists:
            for path in ("", "/status"):
                add({"request": {"method": "GET", "urlPath": f"{idp}/participants/{pid}{path}"},
                     "response": fault_response("404")})
        elif self.read_fault:
            for path in ("", "/status"):
                add({"request": {"method": "GET", "urlPath": f"{idp}/participants/{pid}{path}"},
                     "response": fault_response(self.read_fault)})
        else:
            states = {"Started": self.status, "OFFBOARDING": "OFFBOARDING", "OFFBOARDED": "OFFBOARDED"}
            for state, status in states.items():
                add({"scenarioName": scen, "requiredScenarioState": state,
                     "request": {"method": "GET", "urlPath": f"{idp}/participants/{pid}"},
                     "response": ok(self.participant_body(status))})
                add({"scenarioName": scen, "requiredScenarioState": state,
                     "request": {"method": "GET", "urlPath": f"{idp}/participants/{pid}/status"},
                     "response": ok({"id": pid, "status": status})})
            for target in ("OFFBOARDING", "OFFBOARDED"):
                kind = self.status_put.get(target, "ok")
                req = {"method": "PUT", "urlPath": f"{idp}/participants/{pid}/status",
                       "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}]}
                m = {"request": req}
                if kind == "ok":
                    m.update({"scenarioName": scen, "newScenarioState": target,
                              "response": ok(self.participant_body(target))})
                elif kind == "slow-applied":   # the change is made but the answer comes after the call timeout
                    m.update({"scenarioName": scen, "newScenarioState": target,
                              "response": ok(self.participant_body(target), delay_ms=15000)})
                elif kind == "hang-applied":   # the change is made, the answer never comes in time (crash tests)
                    m.update({"scenarioName": scen, "newScenarioState": target,
                              "response": ok(self.participant_body(target), delay_ms=80000)})
                else:
                    m["response"] = fault_response(kind)
                add(m)

        # credential lists per status, pages of 100 (M3)
        for status in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED", None):
            ids = self.credentials[status] if status else self.all_credential_ids()
            pages = (len(ids) + 99) // 100   # one more page than needed, so the last page is short or empty
            for page in range(pages + 1):
                chunk = ids[page * 100:(page + 1) * 100]
                items = [self.credential_body(c, status or self._status_of(c)) for c in chunk]
                page_matchers = [{"equalTo": str(page)}] + ([{"absent": True}] if page == 0 else [])
                for pm in page_matchers:
                    q = {"page": pm}
                    if status:
                        q["status"] = {"equalTo": status}
                    else:
                        q["status"] = {"absent": True}
                    add({"priority": 2,
                         "request": {"method": "GET", "urlPath": f"{idp}/participants/{pid}/credentials",
                                     "queryParameters": q},
                         "response": ok({"self": f"{idp}/participants/{pid}/credentials", "page": page,
                                         "pageSize": 100, "total": len(ids), "renew": {"requested": False},
                                         "items": items})})

        # suspension and revocation per credential
        for cid in self.all_credential_ids():
            faults = self.credential_faults.get(cid, {})
            for target in ("SUSPENDED", "REVOKED"):
                kind = faults.get(target, "ok")
                req = {"method": "PATCH", "urlPath": f"{idp}/credentials/{cid}",
                       "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}]}
                if kind == "ok":
                    resp = ok(self.credential_body(cid, target))
                elif kind == "hang":
                    resp = ok(self.credential_body(cid, target), delay_ms=75000)
                elif kind == "already":
                    # ARCHITECTURE section 6: revoking a credential that is already revoked "is accepted and
                    # changes nothing". The stub accepts it (200) and returns the credential as it was: REVOKED
                    # since an earlier date, so the answer shows no change was made by this call.
                    body = self.credential_body(cid, "REVOKED")
                    body["lastStatusChangeDate"] = "2025-06-01T09:00:00Z"
                    resp = ok(body)
                else:
                    resp = fault_response(kind)
                add({"request": req, "response": resp})
            if faults.get("REVOKED") == "already":
                body = self.credential_body(cid, "REVOKED")
                body["lastStatusChangeDate"] = "2025-06-01T09:00:00Z"
                add({"request": {"method": "GET", "urlPath": f"{idp}/credentials/{cid}"}, "response": ok(body)})
            else:
                add({"priority": 3, "request": {"method": "GET", "urlPath": f"{idp}/credentials/{cid}"},
                     "response": ok(self.credential_body(cid, self._status_of(cid)))})

        # Catalogue (I8)
        cat = {"method": "GET",
               "urlPathPattern": f"{config.CATALOGUE_PATH}(/v1)+/participants/{pid}/activeResourceDescriptionSummary"}
        if isinstance(self.catalogue, int):
            add({"request": cat, "response": ok({"participantId": pid, "active": self.catalogue,
                                                 "countedAt": NOW})})
        elif self.catalogue == "hang":
            add({"request": cat, "response": ok({"participantId": pid, "active": 0, "countedAt": NOW},
                                                delay_ms=45000)})
        else:
            add({"request": cat, "response": fault_response(self.catalogue, "urn:problem-type:simpl:catalogue:")})

        # Onboarding (I14, D105)
        onb = {"method": "GET", "urlPathPattern": f"{config.ONBOARDING_PATH}(/v1)+/participants/{pid}/tier1Users"}
        if isinstance(self.tier1, list):
            add({"request": onb, "response": ok({"participantId": pid, "userIds": list(self.tier1),
                                                 "recordedBy": "ONBOARDING"})})
        else:
            add({"request": onb, "response": fault_response(self.tier1, "urn:problem-type:simpl:onboarding:")})

        # Users and Roles (I13)
        for uid, u in self.users.items():
            path = f"{config.USERSROLES_PATH}(/.*)?/users/{uid}"
            if not u.get("exists", True):
                add({"request": {"method": "GET", "urlPathPattern": path}, "response": fault_response("404")})
                add({"request": {"method": "PUT", "urlPathPattern": path}, "response": fault_response("404")})
                continue
            add({"request": {"method": "GET", "urlPathPattern": path}, "response": ok(self.user_body(uid))})
            put_fault = u.get("put_fault")
            body = dict(self.user_body(uid), enabled=False)
            add({"request": {"method": "PUT", "urlPathPattern": path},
                 "response": fault_response(put_fault) if put_fault else ok(body)})

    def _status_of(self, cid):
        for s, ids in self.credentials.items():
            if cid in ids:
                return s
        return "VALID"


# ---- agents ------------------------------------------------------------------------------------------------------
# Orchestrator harness fix (5 Dec 2026): the contract requires countedAt in every answer (additionalProperties false).
COUNTED_AT = "2026-12-05T09:00:00Z"


def agent_answer(spec):
    """One answer of a Contract Manager: (agreements, negotiations) or a fault word."""
    if isinstance(spec, tuple):
        return ok({"agreements": spec[0], "negotiations": spec[1], "countedAt": COUNTED_AT})
    if spec == "timeout":                     # no answer within the 10 second call time limit
        return ok({"agreements": 0, "negotiations": 0, "countedAt": COUNTED_AT}, delay_ms=12000)
    if spec == "hang":
        return ok({"agreements": 0, "negotiations": 0, "countedAt": COUNTED_AT}, delay_ms=45000)
    if spec == "slow":                        # answers within the time limit, slow enough to hold the lock
        return ok({"agreements": 0, "negotiations": 0, "countedAt": COUNTED_AT}, delay_ms=6000)
    if spec == "missing-negotiations":
        return ok({"agreements": 0, "countedAt": COUNTED_AT})
    if spec == "negative":
        return ok({"agreements": -1, "negotiations": 0, "countedAt": COUNTED_AT})
    if spec == "unreachable":
        return {"fault": "CONNECTION_RESET_BY_PEER"}
    if spec == "none":
        return {"status": 404}
    return fault_response(spec, "urn:problem-type:simpl:contract:")


def install_agent(agents_wm, host, answers):
    """Sets what the Contract Manager on a host answers, in order; the last answer repeats."""
    if not isinstance(answers, list):
        answers = [answers]
    scen = "agent-%s-%s" % (host, uuid.uuid4())
    host_re = re.escape(host) + "(:443)?"
    ids = []
    for i, ans in enumerate(answers):
        m = {"request": {"method": "GET", "urlPath": config.CONTRACT_PATH,
                         "headers": {"Host": {"matches": host_re}}},
             "response": agent_answer(ans)}
        if len(answers) > 1:
            m["scenarioName"] = scen
            m["requiredScenarioState"] = "Started" if i == 0 else "s%d" % i
            if i < len(answers) - 1:
                m["newScenarioState"] = "s%d" % (i + 1)
        ids.append(agents_wm.add(m))
    return ids


def iso_now():
    return dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def dumps(o):
    return json.dumps(o, indent=1)
