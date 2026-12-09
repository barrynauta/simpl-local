"""Puts every non-passing scenario of the upstream run in one class, by its first failing step.
Usage: python3 classify.py suite/reports/api.json [out.md]"""
import json, re, sys, collections

RULES = [  # (class, test on (step, message)); first match wins
    ("env: needs a stub or mail catcher (WireMock, Mailpit)", lambda s, m: re.match(r"the (Identity Provider|validation service|Security Attributes Provider|Users and Roles|mail)", s) or "WireMock" in m or "localhost:1/" in m or "mail" in s.lower() and "Connection" in m),
    ("env: expiry cannot be shortened upstream", lambda s, m: "did not reach" in m or "expir" in s.lower()),
    ("env: eIDAS login is not simulated the way upstream detects it", lambda s, m: "Only users authenticated via eIDAS" in m),
    ("diff: operation declared but missing upstream (405)", lambda s, m: "Method 'DELETE' is not supported" in m or "not supported" in m and "405" in m),
    ("diff: create body, upstream needs an id (D14, contract open)", lambda s, m: "Either onboarding procedure template id or participant type id" in m),
    ("diff: upstream answers 500 (Internal Server Error)", lambda s, m: "Internal Server Error" in m or "answered 500" in m),
    ("env: mail not delivered (Apprise off in the demo stack)", lambda s, m: "e-mail" in s or "mail" in s.lower() and not m),
    ("env: eIDAS login is not simulated the way upstream detects it", lambda s, m: "Error Retrieving eIDAS" in m),
    ("decided: operations endpoints (health, metrics) at other paths", lambda s, m: re.search(r"/health/|/metrics|Prometheus", s + m)),
    ("decided: status labels (D28)", lambda s, m: '"label"' in s or "label =" in m),
    ("decided: problem body format (D4)", lambda s, m: "Content-Type 'application/json'" in m and "urn:problem-type" in m),
    ("diff: gateway role list differs from the build (403 where the build allows)", lambda s, m: "does not have the roles" in m and "accessDenied" not in s),
    ("decided or diff: upstream accepts input the build refuses", lambda s, m: re.search(r"\"(invalidInput|duplicateResource|unsupportedMediaType|payloadTooLarge)\"", s) and re.search(r"answered 2\d\d", m)),
    ("decided: problem body format (D4)", lambda s, m: m.startswith("ASSERT FAILED: members [") or re.match(r"ASSERT FAILED: urn:problem-type", m)),
    ("decided: refused in this state, other status code (D-state rules)", lambda s, m: "Operation not permitted" in m),
    ("diff: role check, upstream backend lets it through (403 expected)", lambda s, m: "accessDenied" in s and re.search(r"answered (2\d\d|400|404)", m)),
    ("diff: no token, upstream backend lets it through (401 expected)", lambda s, m: "authenticationRequired" in s and re.search(r"answered (2\d\d|400|404)", m)),
    ("diff: security header missing", lambda s, m: "response header" in s),
]


def classify(step, msg):
    for name, test in RULES:
        if test(step, msg):
            return name
    return "other: behaviour differs (to read one by one)"


def main():
    d = json.load(open(sys.argv[1]))
    counts, examples, status = collections.Counter(), collections.defaultdict(list), collections.Counter()
    for f in d:
        for sc in f.get("elements", []):
            if sc.get("type") == "background":
                continue
            st = sc.get("status") or ("passed" if all(x.get("result", {}).get("status") == "passed" for x in sc["steps"]) else "failed")
            status[st] += 1
            if st in ("passed", "skipped", "untested"):
                continue
            step = next((x for x in sc["steps"] if x.get("result", {}).get("status") in ("failed", "error")), None)
            if step is None:
                continue
            msg = step["result"].get("error_message", "")
            msg = "".join(msg) if isinstance(msg, list) else msg
            msg = next((l for l in msg.splitlines() if "ASSERT" in l or "Error" in l), msg.strip()[:300])
            c = classify(step["name"], msg)
            counts[c] += 1
            examples[c].append((f["name"], sc["name"], step["name"], msg[:260]))
    out = [f"Scenarios: {dict(status)}", "", "| Class | Scenarios |", "|---|---:|"]
    out += [f"| {c} | {n} |" for c, n in sorted(counts.items(), key=lambda x: (x[0].split(':')[0], -x[1]))]
    for c in sorted(examples):
        out += ["", f"## {c} ({counts[c]})", ""]
        out += [f"- {fe} / {sc} :: {stp} :: `{m}`" for fe, sc, stp, m in examples[c]]
    text = "\n".join(out)
    if len(sys.argv) > 2:
        open(sys.argv[2], "w").write(text)
    print("\n".join(out[:20]))


main()
