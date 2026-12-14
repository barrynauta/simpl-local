"""Prepares the load test: its own stub mappings for the 10ad0000- ids, a check of them, and the seed attempts.

Every participant of the load test has an id starting with 10ad0000- (E102). The mappings are templated on the
path, answer with every check passing after 100 ms (Q101) and are validated against the contracts first.
Ids starting 10ad0000-ffff- have one agent that gives no answer: their attempt is STOPPED and can be forced.
"""
import concurrent.futures
import json
import os
import sys
import uuid

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from lib import api, config, contracts, wire, world  # noqa: E402

OWNER = "load"
STATE = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".state.json")
RUN = uuid.uuid4().hex[:4]
SAMPLE = "10ad0000-0000-4000-8000-000000000001"
USER = "10adffff-0000-4000-8000-000000000001"
ALL = "10ad0000-[0-9a-f-]{27}"
SILENT = "10ad0000-ffff-[0-9a-f-]{22}"
PID = "{{request.pathSegments.[4]}}"
PID2 = "{{request.pathSegments.[3]}}"


def participant_id(silent=False):
    tail = uuid.uuid4().hex
    block = "ffff" if silent else RUN.replace("f", "e")
    return "10ad0000-%s-4%s-8%s-%s" % (block, tail[:3], tail[3:6], tail[6:18])


def templated(method, pattern, body, priority=2, **request):
    response = {"status": 200, "headers": {"Content-Type": "application/json"},
                "fixedDelayMilliseconds": 100, "transformers": ["response-template"]}
    if body is None:
        response = {"status": 204, "fixedDelayMilliseconds": 100}
    else:
        response["body"] = body
    return {"priority": priority, "request": dict(method=method, urlPathPattern=pattern, **request),
            "response": response}


def mappings():
    host = "agent-default.example"
    cred = world.Hosts.credential_id(host)
    silent_cred = world.Hosts.credential_id("agent-60.example")
    p = world.Participant("L", "load")
    p.id, p.roles = SAMPLE, ["PROVIDER", "CONSUMER"]
    p.add_agent("a", host=host, credential_id=cred)
    idp = world.IDP + "/participants/"
    out = []

    def participant(pattern, agent_host, agent_cred, priority):
        p.agents["a"].host, p.agents["a"].credential_id = agent_host, agent_cred
        body = json.dumps(p.body("ACTIVE")).replace(SAMPLE, PID)
        out.append(templated("GET", idp + pattern, body, priority))
        out.append(templated("GET", idp + pattern + "/status",
                             json.dumps({"id": PID, "status": "ACTIVE"}), priority))
        changed = json.dumps(p.body("OFFBOARDING")).replace(SAMPLE, PID).replace(
            '"status": "OFFBOARDING"', '"status": "{{jsonPath request.body \'$.status\'}}"')
        out.append(templated("PUT", idp + pattern + "/status", changed, priority))

    participant(ALL, host, cred, 3)
    participant(SILENT, "agent-60.example", silent_cred, 2)

    def page(items):
        return p._page(items, 0)["jsonBody"]

    for status in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
        listed = status in ("VALID", "SUSPENDED")
        for pattern, credential, priority in ((ALL, cred, 3), (SILENT, silent_cred, 2)):
            items = [p.credential_body(credential, status)] if listed else []
            text = json.dumps(page(items)).replace(SAMPLE, PID)
            out.append(templated("GET", idp + pattern + "/credentials", text, priority,
                                 queryParameters={"status": {"equalTo": status}}))
    for credential in (cred, silent_cred):
        url = "%s/credentials/%s" % (world.IDP, credential)
        read = json.dumps(p.credential_body(credential, "SUSPENDED"))
        out.append(templated("GET", url, read))
        out.append(templated("PATCH", url, read.replace(
            '"status": "SUSPENDED"', '"status": "{{jsonPath request.body \'$.status\'}}"')))
    catalogue = contracts.validate({"participantId": SAMPLE, "active": 0, "countedAt": world.NOW},
                                   "catalogue.yaml", "ActiveResourceDescriptionSummary")
    out.append(templated("GET", "/catalogue/v1/participants/10ad0000-[0-9a-f-]{27}/activeResourceDescriptionSummary",
                         json.dumps(catalogue).replace(SAMPLE, PID2)))
    tier1 = {"participantId": SAMPLE, "userIds": [USER], "recordedBy": "ONBOARDING"}
    out.append(templated("GET", "/onboarding/v1/participants/10ad0000-[0-9a-f-]{27}/tier1Users",
                         json.dumps(tier1).replace(SAMPLE, PID2)))
    user = world.User("L")
    user.id = USER
    out.append(templated("GET", "/usersroles/users/" + USER,
                         json.dumps(contracts.validate(user.body(True), "usersroles-published.yaml", "User"))))
    out.append(templated("PUT", "/usersroles/users/" + USER, None))
    return out, p


def install():
    wire.stubs.remove(OWNER)
    wire.agents.remove(OWNER)
    stubs, p = mappings()
    for m in stubs:
        wire.stubs.add(m, OWNER)
    # no mapping for agent-60: the agents stub answers 404 itself, and nothing is left on a host of the suite's pool
    wire.agents.add({"priority": 2, "response": p.counts(0, 0, delay=0.1), "request": {
        "method": "GET", "urlPath": "/contract/v1/activeContractSummary",
        "headers": {"Host": {"matches": "agent-default\\.example(:[0-9]+)?"}}}}, OWNER)


def remove():
    wire.stubs.remove(OWNER)
    wire.agents.remove(OWNER)


def attempt(silent=False, expect="COMPLETED"):
    pid = participant_id(silent)
    r = api.call("POST", "/participants/%s/offboardings" % pid, user="operator1",
                 body={"reason": "Load test: participant asked to leave the data space."})
    assert r.status_code == 201, "%s %s" % (r.status_code, r.text[:300])
    assert r.json()["result"] == expect, r.text[:600]
    return pid, r.json()["id"]


def main():
    duration = os.environ.get("LOAD_DURATION", "600s")
    short = duration.endswith("s") and int(duration[:-1]) < 120
    seed = int(os.environ.get("LOAD_SEED", "20" if short else "1000"))
    install()
    # the mappings are checked through the service before any load starts
    attempt()
    attempt(silent=True, expect="STOPPED")
    seeded = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool:
        for future in [pool.submit(attempt) for _ in range(seed)]:
            seeded.append(future.result())
    with open(STATE, "w") as f:
        json.dump({"run": RUN, "seeded": seeded}, f)
    print("load setup done: %d attempts seeded against %s" % (len(seeded) + 2, config.API))


if __name__ == "__main__":
    remove() if sys.argv[1:] == ["remove"] else main()
