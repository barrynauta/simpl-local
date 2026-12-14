"""Puts every non-passing scenario of a run in one class, by its first failing step (run 6 suite, upstream-run6).
Usage: python3 classify.py api-upstream.json classes-upstream.md
First matching rule wins. Rule order matters: specific causes first, the D4 type check late, because a
scenario that fails on the problem type already got the right status code."""
import collections
import json
import re
import sys

R = re.compile
RULES = [
    # ---- environment: the upstream stack lacks a stub, a mail catcher or a backend variant
    ("env", "no mail catcher upstream (Apprise off): mail checks cannot run", lambda f, s, st, m: "mail" in st.lower() and ("Traceback" in m or "Connection" in m)),
    ("env", "no eIDAS-off backend upstream (D68 variant)", lambda f, s, st, m: "eidas-off backend" in st or f.startswith("16_")),
    ("env", "eIDAS login not simulated the way upstream detects it", lambda f, s, st, m: "Only users authenticated via eIDAS" in m or "authProvider" in st and "SIMPL_AUTH" in m or "fetched the eIDAS data" in st),
    ("env", "upstream calls the real Identity Provider and SAP, not the stub (journal, failure injection)", lambda f, s, st, m: f.startswith("12_") and ("identity provider was asked" in st or "participantId" in st or "approve -> 200" in m)),
    # ---- version only: features that came after 3.0.4 and are in the latest code
    ("version", "DELETE of a request or of the user account: 405 on 3.0.4 (SIMPL-31514, 31515, 31516 came later)", lambda f, s, st, m: "Method 'DELETE' is not supported" in m),
    ("version", "contactEmail missing on 3.0.4 (came in 3.1)", lambda f, s, st, m: "contactEmail" in st or ("contact e-mail" in s and "-> 201" in m)),
    ("version", "business log lines missing or other names on 3.0.4 (D29, SIMPL-32181)", lambda f, s, st, m: "business log" in st),
    ("version", "eIDAS rule body: 3.0.4 wants attributeUri, the OpenAPI and D24 say eidasAttribute", lambda f, s, st, m: "attributeUri" in m or 'has a rule "E1"' in st),
    # ---- upstream bugs, known ids of the run 3 report
    ("bug", "R27/R28: NOTARY PATCH without both timeframe and unit answers 400 (SIMPL-22405/AC1)", lambda f, s, st, m: "PATCH" in m and "Invalid request content" in m and "onboardingRequests/" in m and "documents" not in m),
    ("bug", "R09: unknown MIME type id answers 409 with SQL text (SIMPL-5190)", lambda f, s, st, m: "fk_document_mime_type_id" in m or "could not execute statement" in m),
    ("bug", "R35: evaluateFaultRules with no FAULT execution answers 204 (SIMPL-6362/AC2)", lambda f, s, st, m: "evaluateFaultRules -> 204" in m),
    ("bug", "500 on PUT of a template whose document template has type null (SIMPL-20532/AC2)", lambda f, s, st, m: "Internal Server Error" in m),
    # ---- decided differences
    ("decided", "D22 (owner decision O49): validator call with a bearer token at {validationUri}/v1/validate; upstream sends no token and posts to {validationUri}/validate, so every content check ends FAULT", lambda f, s, st, m: "is FAULT, expected" in m or "validator v" in m or ("reaches status" in st and "now IN_PROGRESS" in m and "expiry" not in st)),
    ("decided", "D12: expiry. The suite shortens the timeframe with a NOTARY PATCH, which upstream refuses (R28), so no request expires", lambda f, s, st, m: "within the expiry wait" in st),
    ("decided", "D6: another applicant's request answers 404 as an unknown id; upstream answers 400 or 403 'Operation not permitted' or 'not allowed'", lambda f, s, st, m: "not their own" in s or "D_OTHER" in st or ("unknown request id" in s and "Operation not permitted" in m)),
    ("decided", "D10: comment, upload, delete content or document request in the wrong status answers 409; upstream answers 400 or 403 'Operation not permitted'", lambda f, s, st, m: '"conflict" with status 409' in st and "Operation not permitted" in m),
    ("decided", "D10: the applicant deletes document content only in IN_PROGRESS; upstream also allows IN_REVIEW and EVALUATING on purpose (SIMPL-34674, commit 2ad24ffe)", lambda f, s, st, m: "cannot delete document content" in s and "-> 204" in m),
    ("decided", "D77: comment author is the username; upstream gives the display name", lambda f, s, st, m: "author" in st),
    ("decided", "D9 and D15: quoted message text differs ('Missing mandatory document(s)', 'only one onboarding request for the same organization')", lambda f, s, st, m: "Missing mandatory documents" in st or "It is not possible to create multiple" in st),
    ("decided", "D53 and SIMPL-20249: eIDAS attribute read before a fetch or on a non-eIDAS document, other code or text", lambda f, s, st, m: "eidasAttributes" in m or "eIDAS attributes are available only on documents" in st),
    ("decided", "D11: a document above 10 MiB answers 413; upstream stores it", lambda f, s, st, m: "413" in st),
    ("decided", "D34: e-mail filter with a partial address; upstream refuses it with 400, the build answers no match", lambda f, s, st, m: "well-formed email" in m),
    ("decided", "D10/SIMPL-4747: a document read returns its content; upstream omits the content field", lambda f, s, st, m: 'field "content" is not empty' in st),
    # ---- contract differences found again (run 3 report, 'seen only on the 3.0.4 stack')
    ("diff", "template create ignores identityAttributes in its body upstream (set only by the separate PUT)", lambda f, s, st, m: "code=" in m and "in []" in m or ('has 2 items' in st and "got 0" in m)),
    ("diff", "upstream accepts input the build refuses (timeframe limits, missing identity attributes, MIME update without value, document template type null on PUT)", lambda f, s, st, m: re.search(r'expected 400: (POST|PUT) \S+ -> 20[01]', m)),
    ("diff", "createMimeType: 415 where the OpenAPI says 422", lambda f, s, st, m: "expected 422" in m and "-> 415" in m),
    ("diff", "rule on an unknown template: 400 where the build answers 404", lambda f, s, st, m: "Onboarding template not found" in m and "expected 404" in m),
    ("decided", "D4: one problem type style. Status code right, type differs: upstream uses https://simpl.ec.europa.eu/errors/validationError or uniqueConstraintError (bean validation, iaa-common) or no type at all (Spring), next to urn:problem-type:simpl:*", lambda f, s, st, m: "is not a simpl URN (D4)" in m),
]


def first_failure(sc):
    st = next((x for x in sc["steps"] if x.get("result", {}).get("status") in ("failed", "error")), None)
    if not st:
        return None, ""
    m = st["result"].get("error_message", "")
    m = "".join(m) if isinstance(m, list) else m
    lines = [l for l in m.splitlines() if l.strip()]
    first = next((l for l in lines if "ASSERT" in l or "Assertion" in l or "Error" in l), lines[-1] if lines else "")
    if "Traceback" in m and "Connection" in m:
        first = "Traceback ... Connection refused " + first
    return st["name"], first


def main():
    d = json.load(open(sys.argv[1]))
    status, counts, ex = collections.Counter(), collections.Counter(), collections.defaultdict(list)
    for f in d:
        fname = f["location"].split("/")[-1].split(":")[0]
        for sc in f.get("elements", []):
            if sc.get("type") == "background":
                continue
            st = sc.get("status")
            status[st] += 1
            if st in ("passed", "skipped", "untested"):
                continue
            step, msg = first_failure(sc)
            cls = next(((k, n) for k, n, t in RULES if t(fname, sc["name"], step or "", msg)), ("other", "to read one by one"))
            counts[cls] += 1
            ex[cls].append(f"{fname} / {sc['name'][:100]} :: {step} :: `{msg[:220]}`")
    order = {"decided": 0, "diff": 1, "version": 2, "bug": 3, "env": 4, "other": 5}
    out = [f"Scenarios: {dict(status)}", "", "| Kind | Class | Scenarios |", "|---|---|---:|"]
    keys = sorted(counts, key=lambda c: (order[c[0]], -counts[c]))
    out += [f"| {k} | {n} | {counts[(k, n)]} |" for k, n in keys]
    kinds = collections.Counter()
    for (k, _), n in counts.items():
        kinds[k] += n
    out += ["", "| Kind | Scenarios |", "|---|---:|"] + [f"| {k} | {kinds[k]} |" for k in sorted(kinds, key=order.get)]
    for c in keys:
        out += ["", f"## {c[0]}: {c[1]} ({counts[c]})", ""] + [f"- {e}" for e in ex[c]]
    text = "\n".join(out)
    if len(sys.argv) > 2:
        open(sys.argv[2], "w").write(text + "\n")
    print("\n".join(out[: 6 + len(keys) + 4 + len(kinds)]))


main()
