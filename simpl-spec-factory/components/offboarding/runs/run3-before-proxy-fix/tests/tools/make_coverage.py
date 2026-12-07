"""Writes COVERAGE.md from the feature files, input/ids.json and input/decisions/decisions.json.
Run from the work directory:  .venv/bin/python tools/make_coverage.py"""
import glob
import json
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))
W = os.path.join(HERE, "..")
INPUT = os.path.join(W, "..", "input")

BUILT = ["OFFB-%d" % i for i in list(range(1, 13)) + [18, 19, 20, 25, 26, 27]]
UI = {"OFFB-18", "OFFB-19", "OFFB-20", "OFFB-27"}

NO_SCENARIO = {
    "OFFB-1/AC4": "Retired by D102: the OCSP refusal at the Tier 2 gateway is not built in this run.",
    "OFFB-3/AC10": "Retired by D118: not verifiable black box (no fault hook, A35).",
    "OFFB-4/AC8": "Retired by D118: needs an attempt that outlives its lock, not verifiable black box.",
    "OFFB-4/AC9": "Retired by D118: needs two attempts that both reach the end, not verifiable black box.",
    "OFFB-7/AC4": "Retired by D118: a host outside .example (A34), not verifiable black box.",
    "OFFB-7/AC12": "Retired by D118: an endpoint behind a private address (A34).",
    "OFFB-7/AC14": "Retired by D118: an endpoint behind a private address (A34).",
    "OFFB-11/AC11": "Retired by D118: a forced internal fault (A35).",
    "OFFB-12/AC11": "Retired by D118: needs a start with a configuration value missing (A35).",
    "OFFB-12/AC8": "A check of the AsyncAPI file in the build gate, an artefact check and not behaviour of the running service. No scenario of its own; every published notice is validated against the EmailNotification schema of the AsyncAPI file (fixtures/contracts/asyncapi-offboarding-v1.yaml) in the scenarios of OFFB-12/AC1 and AC9.",
    "OFFB-6/AC5": "Mapping of identity attributes to roles is the job of the Identity Provider stub; the service only reads the roles. No scenario.",
    "OFFB-25/AC12": "Retired by D118: a forced internal fault (A35).",
    "OFFB-25/AC16": "Retired by D118: a forced internal fault (A35).",
    "OFFB-25/AC20": "Retired by D118: a forced internal fault (A35).",
    "OFFB-26/AC13": "Retired by D118: a forced internal fault (A35).",
}

DECISION_NOTES = {
    "D101": "Source order, no behaviour. Applied when criteria and notes differ (newest round wins).",
    "D102": "Scope. Applied: no scenario for stubbed stories or OFFB-1/AC4; the UI stories run in the browser (./run.sh ui).",
    "D104": "Overridden by D119 and E112; nothing to test.",
    "D107": "Negotiations are read through the EDC adapter inside the Contract Manager stub; the service only sees the counts, so nothing differs on its API.",
    "D109": "What counts as an active negotiation is decided inside the Contract Manager; the service sees only the number from the agent. Tested as numbers (agents report 1 negotiation = active).",
    "D110": "An expired agreement is not counted by the Contract Manager; the service only sees the number. No scenario.",
    "D111": "Layout of the participant list: UI only, covered by the browser scenarios of OFFB-20 (column names).",
    "D114": "Names of the conceptual model, no behaviour.",
    "D115": "Glossary terms, no behaviour.",
    "E102": "The stubs themselves. Used by every scenario; nothing to assert.",
    "E103": "Overridden by E112.",
    "E106": "Ports and base paths, used through the environment variables of run.sh.",
    "E109": "UI app of the stack; routes /identity-provider/participants and /identity-provider/participants/{participantId} are used by the browser scenarios.",
    "E110": "Reuse choices of the code writer, no behaviour.",
    "Q101": "Load test (load/locustfile.py): p50, p95 and p99 per operation, error rate, with the targets of the decision in reports/load.json.",
    "Q102": "Load test: five users at one request per second (5 per second), with one off-boarding per second mix (weight 20 of 100), for LOAD_DURATION (default 10 minutes).",
    "Q105": "Design load is the shape of the load test (5 operators). Statelessness with two instances: only the second backend of the stack is seen by the suite (forced request expiry), not a scenario of its own. Question: can the suite call two instances of the same configuration?",
    "Q106": "Maintainability (NFR-09) is a code and build property (layers, tests, coverage); no black-box test is possible.",
    "D117": "Scope of run 2, applied as D102.",
    "D118": "Applied: the twelve retired criteria have no scenario (list above).",
    "E115": "The container name is an environment variable; used by the restore scenario.",
    "D123": "Audit purge role: checked through the database grants in the OFFB-11/AC15 scenario (role offboarding_retention).",
    "E118": "Participants network range is stack configuration; nothing to assert on the API.",
    "D124": "Docs and rules in scope for the stack-only build: reviewed by the pipeline, not by API tests.",
    "D128": "Findings of third-party images: a scan, not a scenario.",
    "D129": "UI verdict rule. The UI scenarios run in the browser (./run.sh ui); the disabled-reason, statuses= and 401 rules are checked in OFFB-20/AC8, AC9, AC11 and OFFB-19/AC13; the accessibility checks carry the tag.",
}

NFR13 = [
    ("Q101", "Response time", "load task (p95 per operation against the targets, error rate) in load/locustfile.py"),
    ("Q102", "Throughput", "load task: 5 requests per second for LOAD_DURATION, one off-boarding per second"),
    ("Q103", "Limits", "scenarios: 16 KiB body (413), reason 19/20/2000/2001 characters, one pending request, 20 agents in parallel, per-agent circuit breaker, time limits of E107 (@slow). container limits, restart policy and stop grace period are read with docker inspect (D124 scenario). Not checked: database pool of 10 (not visible from outside)"),
    ("Q104", "Availability, recovery, backup", "scenario: dump, drop, restore, restart and compare an attempt (D125). Not checked: 99.5 percent availability in working hours, RTO 4 hours, RPO 24 hours, daily dump kept 30 days (operations, not a test of the build)"),
    ("Q105", "Design load and scaling", "the load test uses 5 users; stateless with two instances is not testable by this suite (see Q105 note above). No check for 20 agents per participant beyond the 20 in parallel scenario"),
    ("Q106", "Maintainability", "no check: a code property (see Q106 note above)"),
    ("Q107", "Shutdown and recovery", "scenarios: SIGTERM mid-attempt with exit within 20 s; crash with recovery by the job and the attempt id from the e-mail; outbox relay after a restart"),
    ("Q108", "Observability", "scenarios: JSON log lines with trace and correlation id, the full record as a nested object, no e-mail address or token in logs, refused-call counter, metrics on the management port. Job metrics (runs, items, failures): @wip, the metric names are not in any decision"),
]



QUESTIONS = [
    ("OFFB-12/AC12 (long organisation, @wip)", "The criterion says the organisation appears cut to 255 characters, but not how the cut and the removal of control characters are ordered, nor whether the text is cut before or after the placeholder is filled. No exact expected string can be written. The CRLF half has a run scenario."),
    ("Q108 job metrics (@wip)", "Q108 requires job metrics (runs, items, failures) for expiry, recovery and the outbox relay, but no decision names the metrics. Only offboarding_refused_requests_total is named (D113). Which metric names should the suite check?"),
    ("Test clock and tokens (OFFB-25/AC22, AC23)", "E117 sets the service clock to 5 December 2026 and 23 October 2026 while Keycloak issues tokens with the real time. The decisions do not say whether the test clock also drives the token validation of the service (D122, no skew). If it does, the AC23 scenario can fail on a token that looks issued in the future. The suite sets the clock first and fetches the token after, which is the most it can do."),
    ("OFFB-12/AC10 configuration values", "The criterion names 'Example Health Data Space', 'Example Governance Authority' and support@ga.example. E107 gives other test values ('Simpl Test Data Space', 'Test Governance Authority', governance@ga.example). The suite uses the E107 values of the stack (environment variables OFFBOARDING_DATA_SPACE_NAME and the like) and takes the time zone and the date rule from the criterion."),
    ("OFFB-12/AC8 (AsyncAPI check)", "A build-gate check of an artefact. The suite validates every published notice against the schema of the AsyncAPI file."),
    ("Stateful Identity Provider stub (E113, E116)", "The stack stub keeps credential and participant status itself (a WireMock extension in the stack). Starting statuses are therefore set in ONE unfiltered list mapping per participant, and the extension filters and pages by status. A list longer than one page must be given whole in that one mapping. The decisions do not state this contract; it was found by running against the stack."),
    ("Stack fault found while running", "After a restart of the container 'agents' the TLS proxy 'agents-tls' kept the old upstream address (connection refused, 502), so every Contract Manager call ended NOT_POSSIBLE and the smoke path with agent-default.example gave STOPPED. A suite run needs the proxy restarted or resolved again."),
    ("Unverified (no run)", "The suite could only be run in part against a live stack (the stack was restarted by someone else during the work, then the proxy fault above). Scenarios that need a passing contract check were not run for real. Parts that were run for real: feature 02 and 03 (51 of 52 scenarios passed, the one failing needed a passing check)."),
]


def feature_index():
    idx = {}          # ac -> [(file, line, name, tags)]
    dec = {}
    n = 0
    kinds = {}
    per_feature = {}
    for g in sorted(glob.glob(os.path.join(W, "features", "*.feature"))):
        lines = open(g).read().split("\n")
        tags = []
        for i, l in enumerate(lines):
            t = l.strip()
            if t.startswith("@"):
                tags += t.split()
                continue
            if t.startswith("Scenario"):
                name = t.split(":", 1)[1].strip()
                fn = os.path.basename(g)
                per_feature[fn] = per_feature.get(fn, 0) + 1
                n += 1
                for x in tags:
                    m = re.match(r"@AC_(OFFB-\d+)_(AC\d+)$", x)
                    if m:
                        idx.setdefault("%s/%s" % m.groups(), []).append((fn, i + 1, name, tags))
                        kinds["criterion"] = kinds.get("criterion", 0) + 1
                    elif re.match(r"@[DEQ]\d{3}$", x):
                        dec.setdefault(x[1:], []).append((fn, i + 1, name, tags))
                        kinds["decision"] = kinds.get("decision", 0) + 1
                    else:
                        kinds[x] = kinds.get(x, 0) + 1
            if t and not t.startswith("#"):
                tags = []
    return idx, dec, n, kinds, per_feature


def main():
    ids = json.load(open(os.path.join(INPUT, "ids.json")))
    decisions = json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))
    idx, dec, n, kinds, per_feature = feature_index()
    out = ["# Coverage", "",
           "Generated by tools/make_coverage.py from the feature files and the inputs. "
           "Scenario counts: %d scenarios (Outline rows not expanded)." % n, "",
           "A scenario tagged @ui runs in the browser (`./run.sh ui`, Playwright). A scenario tagged @manual is not automated (reason below). A scenario tagged @wip is not run until its question is answered.", "",
           "## Live criteria", "",
           "| Criterion | Scenarios | State or reason |", "|---|---|---|"]
    live = 0
    covered = 0
    uncovered = []
    for s in ids["stories"]:
        if s["key"] not in BUILT:
            continue
        for a in s["acs"]:
            if a.get("struck"):
                continue
            live += 1
            key = a["id"]
            sc = idx.get(key, [])
            if sc:
                covered += 1
                states = set()
                for _, _, _, tg in sc:
                    states.add("wip" if "@wip" in tg else "manual" if "@manual" in tg else "ui, browser" if "@ui" in tg else "run")
                cell = "%d (%s)" % (len(sc), ", ".join(sorted(states)))
                names = "; ".join("%s:%d" % (f, ln) for f, ln, _, _ in sc[:3])
                out.append("| %s | %s | %s |" % (key, names, cell))
            else:
                uncovered.append(key)
                out.append("| %s | none | %s |" % (key, NO_SCENARIO.get(key, "NO REASON RECORDED")))
    out += ["", "Live criteria of the built stories: %d. With a scenario: %d. Without: %d." % (live, covered, len(uncovered)), ""]
    out += ["## Decisions", "", "| Decision | Scenarios | Reason when none |", "|---|---|---|"]
    ndec = 0
    for d in decisions:
        i = d["id"]
        sc = dec.get(i, [])
        if sc:
            ndec += 1
            out.append("| %s | %d (%s) | |" % (i, len(sc), "; ".join("%s:%d" % (f, ln) for f, ln, _, _ in sc[:3])))
        else:
            out.append("| %s | none | %s |" % (i, DECISION_NOTES.get(i, "NO REASON RECORDED")))
    out += ["", "Decisions: %d. With a scenario tag: %d." % (len(decisions), ndec), ""]
    out += ["## Quality decisions Q101 to Q108 (NFR-13)", "", "| Decision | Topic | Scenario or load task, or why none |", "|---|---|---|"]
    for q, t, w in NFR13:
        out.append("| %s | %s | %s |" % (q, t, w))
    out += ["", "NFR-13 asks that every quality target has a check or a stated reason. The targets with no check are listed with their reason above.", ""]
    out += ["## Open questions and unclear decisions", ""]
    for t, q in QUESTIONS:
        out.append("- **%s**: %s" % (t, q))
    out += ["", "## Browser scenarios (./run.sh ui)", "",
            "- 47 UI scenarios of OFFB-18, 19, 20 and 27 and 4 accessibility scenarios (@a11y, axe with wcag2a, wcag2aa, wcag21a, wcag21aa on the list, the detail page, the confirmation dialog and a result). None is tagged @manual.",
            "- The Offboarding API is the real backend in OFFB-18/AC4 only. Everywhere else the answer is a canned one at the network level of the browser, because the real service cannot be made to give a 503, a late answer or a forced request of another operator on demand, and the API suite shows the real COMPLETED path is not reliable yet (features/01).",
            "- OFFB-19/AC15 waits for the real 75 seconds (tag @slow); OFFB-18/AC8 checks the running state with a 7 second answer and relies on AC15 for the 75 seconds.",
            "- Question for the designer: the text of the Renew action is not in texts.json; OFFB-20/AC8 and AC9 check Suspend and Re-activate, and Renew only when a control of that name exists.",
            "- Question: the list shows Revoke and Suspend only for participants that have an agent in the Identity Provider answer; the scenarios give every participant one.",
            "", "## Scenarios per feature", "", "| Feature | Scenarios |", "|---|---|"]
    for f, c in sorted(per_feature.items()):
        out.append("| %s | %d |" % (f, c))
    out += ["", "Tag counts over all scenarios: " + ", ".join("%s %d" % kv for kv in sorted(kinds.items(), key=lambda x: -x[1])[:14]), ""]
    open(os.path.join(W, "COVERAGE.md"), "w").write("\n".join(out))
    print("live", live, "covered", covered, "uncovered", uncovered, "decisions with scenario", ndec, "of", len(decisions))


main()
