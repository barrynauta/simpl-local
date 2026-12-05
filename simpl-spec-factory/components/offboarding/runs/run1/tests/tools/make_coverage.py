"""Builds COVERAGE.md from the feature tags, the input ids and the reasons below. Run: python3 tools/make_coverage.py"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)
from coverage_scan import scenarios  # noqa: E402

INPUT = os.path.join(ROOT, "..", "input")
RETIRED = {"OFFB-%d" % i for i in list(range(13, 18)) + list(range(21, 25)) + list(range(28, 31))}
WIP = {
    "OFFB-2/AC5": "A user with IATTR_M only as a client role cannot be created from outside; the realm users of E101 are fixed.",
    "OFFB-3/AC10": "An unexpected 500 cannot be caused through the HTTP interface without changing the component.",
    "OFFB-4/AC8": "A lock that outlives its holder needs control of the lock store's clock; not reachable black box.",
    "OFFB-4/AC9": "Same as AC8: the lock expiry cannot be forced from outside.",
    "OFFB-11/AC11": "An unexpected error while reading cannot be caused through the HTTP interface; the store-down backend gives the decided 503, not an unexpected 500.",
    "OFFB-12/AC8": "Checks the AsyncAPI artefact of the build, not behaviour over HTTP or Kafka.",
    "OFFB-12/AC11": "Start-up refusal with a bad configuration needs the container restarted with other settings.",
}
PARTIAL = {
    "OFFB-1/AC3": "The start entry written before the first PUT is not visible; the scenario checks the order of neighbour calls and the record afterwards.",
    "OFFB-11/AC15": "The log line is compared with the record, member by member with values. The database refusal of UPDATE and DELETE by the service's role is not visible from outside.",
    "OFFB-11/AC14": "Log lines and the record are checked for the e-mail address and bearer tokens. The outbox entry after SENT (recipient and body cleared) is in the store and not visible.",
    "OFFB-11/AC4": "The refusal and its log line (status as a JSON member) are checked. That no attempt was created cannot be seen: there is no list of attempts (S7).",
    "OFFB-3/AC9": "503, P stays ACTIVE and no credential is touched are checked. The start entry closed as void is in the store and not visible; its id is never returned, so the 404 cannot be asked.",
    "OFFB-2/AC4": "A bad signature, alg none and a realm-signed token used after its expiry are checked. A realm-signed token with only a wrong issuer or audience cannot be made: E101 lets only offboarding-tests issue test tokens, and they always carry audience offboarding-be (owner question 3).",
    "OFFB-7/AC4": "NOT_POSSIBLE on an untrusted certificate is checked, but that certificate is also not bound to P (D104), so a build without TLS trust gives the same result. The missing retry is not visible: agent-untrusted is nginx, not journaled (E103).",
    "OFFB-7/AC9": "The retry rules are checked on agent-q and agent-r. For the TLS failure of AC4 the missing retry is not visible (agent-untrusted is not journaled, E103).",
    "OFFB-7/AC12": "NOT_POSSIBLE is checked. E103 points agent-private.example at an internal container that is not journaled and does not answer a summary bound to P, so a build without the address check also gives NOT_POSSIBLE, and 'no call, no retry' cannot be seen.",
    "OFFB-7/AC14": "NOT_POSSIBLE is checked. E103 has no reachable alias outside .example, so the host does not resolve and a build without the suffix check also gives NOT_POSSIBLE.",
    "OFFB-6/AC5": "The roles are set directly in the Identity Provider answer, as in AC4; the mapping from participant attributes to roles is on the Identity Provider side (D102).",
    "OFFB-10/AC1": "The disable call and its body are checked. Passing the operator's user id for the record (I13) is not checked: no decision fixes the field or header (owner question 6).",
    "OFFB-25/AC6": "Expiry on the second instance (PT20S) is checked with list and confirm. The case '409 also before the expiry job has run' cannot be isolated, as the job interval is not under test control.",
    "OFFB-12/AC6": "The duplicate e-mail after a relay crash in the second case cannot be timed from outside.",
    "OFFB-12/AC10": "The 23:30Z date boundary needs control of finishedAt; the date format is checked with E107 values.",
}
NO_SCENARIO = {
    "D101": "Source hierarchy for writers and builders; no behaviour of its own.",
    "D102": "Build scope: it retires the stubbed stories (OFFB-13 to 17, 21 to 24, 28 to 30). Their criteria are out of scope here.",
    "D107": "Negotiations are read by the agent through the EDC Connector Adapter; the agents stub replaces that side, so it is not visible.",
    "D109": "The counting rule lives in the Contract Manager; the stub returns the counts the test sets, and the service only adds them (D109 says so). OFFB-5/AC2 and AC3 check the adding.",
    "D110": "Counting of expired agreements happens in the Contract Manager on the agent, which the stub replaces.",
    "D114": "Naming in the conceptual model; checked by review, not by HTTP.",
    "D115": "Glossary terms; no behaviour.",
    "E104": "Store technology (PostgreSQL) is internal; the store-down mode covers its loss (OFFB-3/AC7, OFFB-11/AC10).",
    "E106": "Ports and base paths are used by every scenario through the environment variables; no scenario of its own.",
    "Q104": "Availability and backup over time are an operations matter; the restart scenarios of Q107 cover recovery.",
    "Q106": "Maintainability is judged on the code, not through the API.",
    "Q101": "Covered by the load test tasks instead (see the quality targets below).",
    "Q102": "Covered by the load test profile instead (see the quality targets below).",
}
Q_LOAD = {
    "Q101": "load/locustfile.py: p50, p95, p99 and error rate per operation, compared with the p95 targets "
            "(offboardParticipant and confirm 3 s; getOffboarding and listForced 300 ms; create and cancel 500 ms) "
            "and the 0.1 percent error rate. 409 answers and STOPPED results count as success.",
    "Q102": "load/locustfile.py: 5 users at 1 request per second each for LOAD_DURATION (default 10m); "
            "task weights give about 1 off-boarding per second.",
    "Q105": "The load profile of Q102 is the design load; the scenarios below check the bounded resources.",
}


def link(s):
    return "%s:%d %s" % (s["file"], s["line"], s["name"])


def main():
    sc = scenarios()
    ids = json.load(open(os.path.join(INPUT, "ids.json")))
    dec = json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))
    by_tag = {}
    for s in sc:
        for t in s["tags"]:
            by_tag.setdefault(t, []).append(s)
    L = ["# Coverage", "",
         "Generated by `tools/make_coverage.py` from the scenario tags. A scenario tagged `@wip` is written but not "
         "run; `@ui` scenarios run in a browser with `./run.sh ui` (see 'UI scenarios' at the end).", "",
         "## Criteria", ""]
    live = 0
    for story in ids["stories"]:
        if story["key"] in RETIRED:
            continue
        L += ["### %s %s" % (story["key"], story["title"]), ""]
        for ac in story["acs"]:
            if ac["struck"] or ac["id"] == "OFFB-1/AC4":
                continue
            live += 1
            tag = "@AC_" + ac["id"].replace("/", "_")
            hits = by_tag.get(tag, [])
            note = ""
            if ac["id"] in WIP:
                note = " Not run (@wip): " + WIP[ac["id"]]
            elif ac["id"] in PARTIAL:
                note = " Partly covered: " + PARTIAL[ac["id"]]
            if not hits:
                L.append("- %s: no scenario.%s" % (ac["id"], note))
            else:
                L.append("- %s:%s" % (ac["id"], note))
                L += ["  - " + link(s) for s in hits]
        L.append("")
    L += ["Retired, not covered: OFFB-1/AC4 (struck), and every criterion of OFFB-13 to 17, 21 to 24 and 28 to 30 "
          "(stubbed stories, D102).", "", "Live criteria: %d." % live, "", "## Decisions", ""]
    for d in dec:
        hits = by_tag.get("@" + d["id"], [])
        if hits:
            L.append("- %s (%s): %d scenarios" % (d["id"], d["topic"], len(hits)))
            L += ["  - " + link(s) for s in hits[:12]]
            if len(hits) > 12:
                L.append("  - and %d more (search for the tag `@%s`)" % (len(hits) - 12, d["id"]))
        else:
            L.append("- %s (%s): no scenario. %s" % (d["id"], d["topic"], NO_SCENARIO.get(d["id"], "")))
    L += ["", "## Quality targets (NFR-13)", ""]
    for d in dec:
        if not d["id"].startswith("Q"):
            continue
        hits = by_tag.get("@" + d["id"], [])
        L.append("- %s %s:" % (d["id"], d["topic"]))
        if d["id"] in Q_LOAD:
            L.append("  - " + Q_LOAD[d["id"]])
        L += ["  - " + link(s) for s in hits]
        if not hits and d["id"] not in Q_LOAD:
            L.append("  - None. " + NO_SCENARIO.get(d["id"], ""))
    L += [""] + open(os.path.join(HERE, "ui_coverage.md"), encoding="utf-8").read().rstrip().split("\n")
    open(os.path.join(ROOT, "COVERAGE.md"), "w").write("\n".join(L) + "\n")


if __name__ == "__main__":
    main()
