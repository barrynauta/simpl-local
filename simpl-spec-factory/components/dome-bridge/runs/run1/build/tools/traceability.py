"""Writes TRACEABILITY.md from the names of the own tests and the stories.

Usage: python3 -I tools/traceability.py <input directory> [--gaps]
"""
import json
import re
import sys
from collections import defaultdict
from pathlib import Path

ROOT, INPUT = Path(__file__).resolve().parent.parent, Path(sys.argv[1])
TESTS = ROOT / "backend/src/test/java/eu/europa/ec/simpl/domebridge"
STORIES = [*range(1, 7), *range(10, 20)]

ONBOARDING = "OnboardingController, OnboardingBody, OnboardingService, Onboarding, JdbcOnboardingRepository"
WORK = "OfferingController, OfferingService, PublicationWork, DomeGateway, Offering, JdbcOfferingRepository"
CODE = {
    1: "DiscoveryController, DomeProperties",
    2: "DiscoveryController, DiscoveryService, SchemaService, HttpSchemaManager, JdbcDiscoveryConfigurationRepository",
    3: "DiscoveryController, DiscoveryService",
    4: "DiscoveryController, DiscoveryService, JdbcDiscoveryConfigurationRepository",
    5: "DiscoveryController, DiscoveryService, JdbcDiscoveryConfigurationRepository",
    6: "SearchController, SearchService, Tmf620Catalogue, Tmf620Translator, DomeRoutes, DomeCircuits",
    10: ONBOARDING, 11: ONBOARDING, 13: ONBOARDING + ", OnboardingProfile", 18: ONBOARDING, 19: ONBOARDING,
    12: ONBOARDING + ", DomeAccess, OpenBaoSecretStore, SchemaService",
    14: ONBOARDING + ", DeactivationWork, OpenBaoSecretStore",
    15: WORK + ", PublicationMapper", 16: WORK + ", PublicationMapper", 17: WORK,
}
# Decisions: where they are built. Decisions without own code say so.
DECISIONS = {
    "D1": "No code: about the input of the factory",
    "D2": "ApiOperation (roles), SecurityConfiguration", "D3": "SecurityConfiguration, application.yaml",
    "D4": "DomeAccess, DomeCredentials", "D5": "TextRules, OpenBaoSecretStore, stack/openbao/bridge-policy.hcl",
    "D6": "Tmf620Catalogue", "D7": "Tmf620Translator (passes on what DOME returns)", "D8": "Tmf620Translator",
    "D9": "SearchService, DomeRoutes", "D10": "Tmf620Catalogue, Tmf620Translator, DomeErrors",
    "D11": "SchemaService, SearchService", "D12": "SchemaService, src/main/resources (shipped schemas)",
    "D13": "HttpSchemaManager", "D14": "PublicationMapper", "D15": "Tmf620Catalogue, application.yaml",
    "D16": "PublicationWork", "D17": "PublicationWork; read together with D41", "D18": "DeactivationWork",
    "D19": "Work items with a lease: WorkRoutes, JdbcWorkItemRepository", "D20": "Onboarding (state rules)",
    "D21": "Offering (state rules), OfferingService", "D22": "PublicationWork, DomeProperties",
    "D23": "RequestCheckFilter, SecurityConfiguration, the services", "D24": "Onboarding, DiscoveryConfiguration",
    "D25": "TraceAndAuditFilter, PublicationWork, DeactivationWork", "D26": "ProblemAdvice, SearchService, application.yaml (time-outs)",
    "D27": "RequestCheckFilter, JsonBody, TextRules, SearchController", "D28": "TextRules",
    "D29": "OnboardingBody, Onboarding", "D30": "DiscoveryController, SearchController", "D31": "TraceContext, TraceAndAuditFilter",
    "D32": "application.yaml (management port)", "D33": "OnboardingController", "D34": "OfferingRepository, DeactivationWork",
    "D35": "Offering, DomeOffering", "D36": "PublicationConnection", "D37": "No table for external classes: db/changelog",
    "D38": "RequestCheckFilter, JsonBody", "D39": "OnboardingBody, Onboarding, OfferingService", "D40": "openapi/dome-bridge-v1.yaml, ContractRoute",
    "D41": "PublicationWork", "D42": "RequestCheckFilter",
    "E1": "stack/keycloak/simpl-realm.json", "E2": "stack/compose.yaml, stack/openbao", "E3": "stubs/",
    "E4": "stack/compose.yaml", "E5": "No code: about the order of the tests; the API lets a test set up its own state",
    "E6": "REUSE.md", "E7": "stack.sh schema-forget", "E8": "stack.sh quick-search", "E9": "Tmf620Catalogue; the stub DomeStub",
    "Q1": "tools/measure.py, tools/silent-dome.sh, QUALITY.md", "Q2": "stack/compose.yaml, QUALITY.md", "Q3": "tools/restore-test.sh, QUALITY.md",
    "Q4": "backend/charts, QUALITY.md", "Q5": "backend/pom.xml, QUALITY.md",
}


def names():
    """Yields (test class.method, display name)."""
    for file in sorted(TESTS.rglob("*.java")):
        text = file.read_text()
        for match in re.finditer(r'@DisplayName\(\s*((?:"[^"]*"\s*\+?\s*)+)\)(?:\s*@[^\n]*)*\s*(?:static |public )*\w+(?:<[^>]*>)? (\w+)\(', text):
            yield f"{file.stem}.{match.group(2)}", "".join(re.findall(r'"([^"]*)"', match.group(1)))


def ids(name):
    """The criteria (story, number) and the decisions a test name holds."""
    head = name.split(": ")[0]
    criteria, story, last, ranged = set(), None, None, False
    for token in re.findall(r"DOME-\d+|AC\d+|\bto\b", head):
        if token.startswith("DOME-"):
            story, last = int(token[5:]), None
        elif token == "to":
            ranged = True
            continue
        else:
            number = int(token[2:])
            criteria |= {(story, n) for n in (range(last, number + 1) if ranged else [number])}
            last = number
        ranged = False
    return criteria, set(re.findall(r"\b[DEQ]\d+\b", name))


by_criterion, by_decision = defaultdict(list), defaultdict(list)
for test, name in names():
    criteria, decisions = ids(name)
    for criterion in criteria:
        by_criterion[criterion].append(test)
    for decision in decisions:
        by_decision[decision].append(test)

classes = {file.stem for file in ROOT.rglob("*.java")}
for name in re.findall(r"\b[A-Z][a-z0-9]+(?:[A-Z][A-Za-z0-9]*)\b", " ".join([*map(str, CODE.values()), *DECISIONS.values()])):
    if name not in classes | {"OpenBao"}:
        sys.exit(f"No class {name}")

lines, gaps = [], []
for story in STORIES:
    text = (INPUT / f"specs/stories/DOME-{story}.md").read_text()
    title = text.splitlines()[0].lstrip("# ")
    lines += ["", f"### {title}", "", f"Code: {CODE[story]}", "", "| Criterion | What | Own tests |", "|---|---|---|"]
    for number, body in re.findall(r"\*\*AC(\d+) \([^)]*\)\*\*(.*?)(?=\n\*\*AC\d+|\Z)", text, re.S):
        then = re.search(r"\*\*Then\*\* (.*)", body)
        tests = by_criterion[(story, int(number))]
        if not tests:
            gaps.append(f"DOME-{story}/AC{number}: {' '.join(body.split())}")
        what = then.group(1).strip().replace("|", "\\|")[:150] if then else ""
        lines.append(f"| DOME-{story}/AC{number} | {what} | {', '.join(tests) or 'none, see DEVIATIONS.md'} |")

if "--gaps" in sys.argv:
    print("\n".join(gaps) or "no gaps")
    sys.exit()

out = ["# Traceability", "",
       "Made by `python3 -I tools/traceability.py <input directory>` from the names of the own tests; do not edit by hand.",
       "Class names are those of `backend/src/main/java`, unless a path is given. "
       "Out of scope of this build: DOME-7 to DOME-9 and DOME-20 to DOME-23.", "",
       "## Decisions", "", "| Decision | Topic | Built in | Own tests that name it |", "|---|---|---|---|"]
for decision in json.loads((INPUT / "decisions/decisions.json").read_text()):
    number = decision["id"]
    out.append(f"| {number} | {decision['topic']} | {DECISIONS[number]} | {', '.join(by_decision[number]) or '-'} |")
out += ["", "## Stories and criteria", *lines, ""]
(ROOT / "TRACEABILITY.md").write_text("\n".join(out))
print(f"{sum(1 for l in lines if l.startswith('| DOME'))} criteria, {len(gaps)} without an own test")
