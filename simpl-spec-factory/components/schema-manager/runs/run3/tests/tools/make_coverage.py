#!/usr/bin/env python3
"""Write the generated tables of COVERAGE.md.

Usage (from work/): python3 tools/make_coverage.py ../input/ids.json ../input/decisions/decisions.json
Reads features/*.feature, prints Markdown tables to stdout. The prose parts of
COVERAGE.md are kept in tools/coverage_head.md and tools/coverage_tail.md.
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from coverage_scan import scan  # noqa: E402

AC_REASONS = {
    "SIMPL-13357/AC3": "Withdrawn by D3 (409 for an existing SemVer version; clients never send a version).",
    "SIMPL-13357/AC6": "Internal failure. D37: component tests only, with an injected store fault.",
    "SIMPL-13365/AC1": "Not built upstream, out of scope (D1).",
    "SIMPL-13365/AC2": "Not built upstream, out of scope (D1).",
    "SIMPL-14701/AC1": "Catalogue outcome, other component (D18, D2). The UI retention read is covered by the API retention scenarios.",
    "SIMPL-20528/AC2": "Internal failure. D37: component tests only.",
    "SIMPL-20529/AC1": "Publish through PATCH withdrawn (D9).",
    "SIMPL-20529/AC8": "Publish through PATCH withdrawn (D9).",
    "SIMPL-20529/AC9": "Internal failure. D37: component tests only.",
    "SIMPL-20530/AC2": "UI publish scenario withdrawn (D9, no Publish button).",
    "SIMPL-20530/AC3": "UI publish scenario withdrawn (D9).",
    "SIMPL-20530/AC4": "UI publish scenario withdrawn (D9).",
    "SIMPL-20534/AC2": "Internal failure. D37: component tests only.",
    "SIMPL-28815/AC1": "Out of scope (D2): billing clause in the resource description wizard, another component.",
    "SIMPL-28815/AC2": "Out of scope (D2).",
    "SIMPL-28815/AC3": "Out of scope (D2).",
    "SIMPL-28815/AC4": "Out of scope (D2).",
    "SIMPL-28815/AC5": "Out of scope (D2).",
    "SIMPL-28815/AC6": "Out of scope (D2).",
    "SIMPL-31098/AC2": "Publish of a revoked search schema withdrawn (D9).",
    "SIMPL-32436/AC1": "Catalogue and federated search outcome, other components (D18, D2).",
    "SIMPL-32436/AC2": "Catalogue and federated search outcome, other components (D18, D2).",
    "SIMPL-32807/AC9": "Internal failure. D37: component tests only.",
}

DEC_REASONS = {
    "D1": "Rule for reading the specs (which story wins). Applied through the AC mapping, not a behaviour of its own.",
    "D2": "Scope rule. It removes operations and stories; nothing to call.",
    "D37": "Internal-failure criteria are component tests only (D37). The store-down mode checks a 5xx problem end to end under D44 instead.",
    "D39": "Environment (identity provider, test users). Used by the harness (config.py, client.py), not a behaviour.",
    "D40": "Environment (store, isolation). Followed by the harness: unique run id per scenario, no reset. See contradiction C3.",
    "D41": "Environment (mail stub). Followed by stubs/ and smtest/mail.py. See contradiction C4.",
    "D44": "Build contract rule (OpenAPI over decisions). Every response schema check applies it; no separate scenario.",
    "D49": "Reading rule for BP02C. Its outcomes are the D7, D8 and D13 scenarios.",
    "D51": "Deprecated vocabulary warning needs a deprecated vocabulary in the Vocabulary Manager stub. The build profile gives no way to register one. Question Q3.",
    "D52": "Read path through the Tier 2 gateway and the catalogue, out of scope (D2). The reconcile read it names is the plain GET /schemas, covered under D30.",
}


def clean(text):
    """Story titles carry en and em dashes; the house style bans them."""
    return text.replace("\u2013", "-").replace("\u2014", "-").replace("|", "/")


def short(refs, n=4):
    uniq = list(dict.fromkeys(refs))
    out = "; ".join(uniq[:n])
    if len(uniq) > n:
        out += f"; and {len(uniq) - n} more"
    return clean(out)


def main():
    ids = json.load(open(sys.argv[1]))
    decs = json.load(open(sys.argv[2]))
    c = scan()
    lines = ["## Acceptance criteria", "",
             "| AC | Story | Scenarios (feature:scenario) | Not covered because |",
             "|---|---|---|---|"]
    covered = uncovered = 0
    for s in ids["stories"]:
        for a in s["acs"]:
            if a["struck"]:
                continue
            refs = c["acs"].get(a["id"], [])
            if refs:
                covered += 1
            else:
                uncovered += 1
            lines.append(f"| {a['id']} | {clean(s['title'])[:60]} | "
                         f"{short(refs) if refs else ''} | "
                         f"{'' if refs else AC_REASONS.get(a['id'], 'NO REASON RECORDED')} |")
    lines[1:1] = [f"{covered} live criteria have a scenario, {uncovered} have none.", ""]
    lines += ["", "## Decisions", "",
              "| Decision | Topic | Scenarios | Not covered because |", "|---|---|---|---|"]
    for d in decs:
        refs = c["decisions"].get(d["id"], [])
        lines.append(f"| {d['id']} | {clean(d['topic'])[:60]} | "
                     f"{(str(len(set(refs))) + ': ' + short(refs, 3)) if refs else ''} | "
                     f"{'' if refs else DEC_REASONS.get(d['id'], 'NO REASON RECORDED')} |")
    lines += ["", "## Rule tags used", "",
              "| Rule | Scenarios |", "|---|---|"]
    for r in sorted(c["rules"]):
        lines.append(f"| {r} | {len(set(c['rules'][r]))} |")
    lines += ["", "## Counts", "",
              f"Scenarios (outline rows counted one by one): {c['scenarios']}.", "",
              "| Feature | Scenarios |", "|---|---|"]
    for f, n in c["per_feature"].items():
        lines.append(f"| {f} | {n} |")
    lines += ["", "| Tag kind | Scenarios |", "|---|---|"]
    for k, n in sorted(c["kinds"].items()):
        lines.append(f"| {k} | {n} |")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
