"""Generates features/ui/*.feature from the live UI acceptance criteria.

Usage: python3 tools/gen_ui_features.py <input dir>
One scenario per live, not retired UI criterion, tagged @ui. The steps carry
the criterion text split into situation, action and outcome; step 60 binds
them to browser steps. Retired criteria are listed in tools/coverage_reasons.py.
"""
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, HERE)
from tools.coverage_reasons import RETIRED, UI_MANUAL, UI_USERS  # noqa: E402

DECISIONS = {
    "D27": ["SIMPL-246", "SIMPL-255", "SIMPL-259", "SIMPL-260", "SIMPL-271", "SIMPL-272"],
    "D28": ["SIMPL-263", "SIMPL-264", "SIMPL-266", "SIMPL-273", "SIMPL-274", "SIMPL-277", "SIMPL-24268"],
    "D34": ["SIMPL-275", "SIMPL-276"],
    "D16": ["SIMPL-274", "SIMPL-4655", "SIMPL-4690"],
    "D35": ["SIMPL-264", "SIMPL-266", "SIMPL-4697"],
    "D13": ["SIMPL-31018", "SIMPL-31019"],
    "D24": ["SIMPL-20243", "SIMPL-20250", "SIMPL-20516", "SIMPL-21599", "SIMPL-21608"],
    "D21": ["SIMPL-4746", "SIMPL-4747", "SIMPL-8887", "SIMPL-18234", "SIMPL-20517", "SIMPL-18911", "SIMPL-18329"],
    "D12": ["SIMPL-9746"],
    "D8": ["SIMPL-8500", "SIMPL-10511", "SIMPL-7923", "SIMPL-24262", "SIMPL-8226"],
    "D17": ["SIMPL-8227", "SIMPL-8228"],
    "D14": ["SIMPL-261", "SIMPL-5698", "SIMPL-22676", "SIMPL-22684", "SIMPL-23302", "SIMPL-23304",
            "SIMPL-24286", "SIMPL-24271", "SIMPL-31308", "SIMPL-31016", "SIMPL-31476"],
    "D3": ["SIMPL-22684", "SIMPL-256"],
    "D10": ["SIMPL-6283", "SIMPL-13256", "SIMPL-13257"],
    "D11": ["SIMPL-4649", "SIMPL-4650", "SIMPL-4652", "SIMPL-4653"],
    "D25": ["SIMPL-4655", "SIMPL-4690", "SIMPL-4637"],
    "D7": ["SIMPL-278", "SIMPL-4697", "SIMPL-4699"],
    "D9": ["SIMPL-6284"],
}

# Decisions that change the text of a UI criterion: (story keys, pattern, replacement, decision).
# Applied to the criterion text so the UI outcome states what the decisions say.
TEXT_FIXES = [
    (["SIMPL-273", "SIMPL-274", "SIMPL-276", "SIMPL-277"], r"[Rr]equester [Ee]mail", "Applicant email", "D34"),
    (["SIMPL-274", "SIMPL-276"], r"\(in progress/accepted/rejected\)",
     "(the D28 labels: In progress, Evaluating, In review, Approved, Rejected)", "D28"),
    (["SIMPL-274", "SIMPL-276"], r'"in progress", "accepted", "rejected"', '"In progress", "Approved", "Rejected"', "D28"),
    (["SIMPL-4637"], r'\("in progress", "approved", "rejected"\)', "(the D28 labels: In progress, Evaluating, In review, Approved, Rejected)", "D28"),
    (["SIMPL-4637"], r"## Link to the CSR document.*?\(nothing if is pending, rejected or the CSR is not uploaded\) ",
     "(no CSR link and no credential download, D18) ", "D18"),
    (["SIMPL-4637"], r"## Dataspace Authority username that manages the onboarding request \(if any\) ",
     "(no name of the user who manages or decided the request, D35) ", "D35"),
    (["SIMPL-264"], r"such as the name and role of the approving authority user, and any relevant timestamps",
     "such as the relevant timestamps (no name or role of the user who approved, D35)", "D35"),
    (["SIMPL-4699"], r"the timestamp and username of the dataspace governance authority user who rejected the onboarding request",
     "the timestamp of the rejection (no name of the user who rejected, D35)", "D35"),
    (["SIMPL-4697"], r"with a timestamp and my username",
     "with a timestamp (no name of the user who rejected, D35)", "D35"),
]


def fix_text(key, text):
    tags = []
    for keys, pattern, replacement, decision in TEXT_FIXES:
        if key in keys:
            new = re.sub(pattern, replacement, text)
            if new != text:
                text = new
                tags.append(decision)
            elif decision not in tags and re.search(pattern, text, re.I):
                tags.append(decision)
    return text, tags


def clean(text):
    text = re.sub(r"\(https?://[^)]*\)", "", text)
    text = re.sub(r"\[([^\]|]*)\|?[^\]]*\]", r"\1", text)
    text = re.sub(r"[*_\\`{}]", "", text)
    text = text.replace("\u2013", "-").replace("\u2014", "-")
    return re.sub(r"\s+", " ", text).strip()


def items_of(story_text):
    i = story_text.rfind("Acceptance Criteria")
    if i < 0:
        i = story_text.lower().rfind("acceptance criteria")
    sec = story_text[i:]
    sec = sec.split("\n(1)")[0]
    parts = re.split(r"(?:\\\n|\n)\s*(?:#\s+|-\s+|\*\*Given\*\*|\*GIVEN\*|GIVEN\b|Given\b)", "\n" + sec)
    out = []
    for p in parts[1:]:
        p = clean(p)
        if p:
            out.append(p)
    return out


def split_gwt(text):
    m_when = re.search(r"\b(when|WHEN|When)\b", text)
    m_then = re.search(r"\b(then|THEN|Then|I should|the system should|should)\b", text[m_when.end():] if m_when else text)
    if m_when and m_then:
        w_end = m_when.end() + m_then.start()
        return text[:m_when.start()].strip(" ,"), text[m_when.end():w_end].strip(" ,"), text[w_end:].strip(" ,")
    if m_then:
        return text[:m_then.start()].strip(" ,"), "", text[m_then.start():].strip(" ,")
    return "", "", text


def user_for(title, text):
    blob = (title + " " + text).upper()
    if "IATTRM" in blob:
        return "other1"
    if "T2IAA" in blob or "AUTHORIZATION MANAGER" in blob or "AUTHORISATION MANAGER" in blob:
        return "manager1"
    if "WITHOUT THE NOTARY" in blob or "WITHOUT ANY ACCOUNT" in blob:
        return "other1"
    if "NOTARY" in blob or "GOVERNANCE AUTHORITY" in blob or "GOVERNACE AUTHORITY" in blob:
        return "notary1"
    if "NOT LOGGED IN" in blob or "REGISTER" in blob:
        return "a visitor"
    return "applicant1"


def doc(text):
    text = text.replace('"""', "'''") or "(as the criterion states)"
    return f'      """\n      {text}\n      """\n'


def main(input_dir):
    ids = json.load(open(os.path.join(input_dir, "ids.json")))
    out_dir = os.path.join(HERE, "features", "ui")
    os.makedirs(out_dir, exist_ok=True)
    for name in os.listdir(out_dir):
        if name.endswith(".feature"):
            os.remove(os.path.join(out_dir, name))
    count = 0
    for story in ids["stories"]:
        if not story["title"].startswith("[UI]"):
            continue
        text = open(os.path.join(input_dir, "specs", "stories", story["key"] + ".md")).read()
        items = items_of(text)
        scenarios = []
        for pos, ac in enumerate(story["acs"]):
            if ac["struck"] or ac["id"] in RETIRED or story["key"] in RETIRED:
                continue
            m = re.match(r"AC(\d+) \(numbered item (\d+)\)", ac["heading"])
            idx = int(m.group(2)) - 1 if m else int(ac["id"].split("AC")[-1]) - 1
            body = items[idx] if idx < len(items) else clean(story["title"])
            body, fixed = fix_text(story["key"], body)
            given, action, outcome = split_gwt(body)
            decs = [d for d, keys in DECISIONS.items() if story["key"] in keys]
            decs += [d for d in fixed if d not in decs]
            dtags = " ".join("@" + d for d in decs)
            acn = ac["id"].split("/")[1]
            title = re.sub(r"^(that|the)\s+", "", clean(body), flags=re.I)[:90].rstrip(" ,.")
            role = re.search(r"As A\W*(.{0,200}?)I want", text, re.S | re.I)
            user = user_for(story["title"] + " " + (role.group(1) if role else ""), body)
            user = UI_USERS.get(ac["id"], user)
            manual = " @manual" if ac["id"] in UI_MANUAL else ""
            s = f"  @ui @AC_{story['key']}_{acn} {dtags}{manual}\n".replace(" \n", "\n")
            s += f"  Scenario: {story['key']} {acn} {title}\n"
            if manual:
                s += f"    # @manual: {UI_MANUAL[ac['id']]}\n"
            if user == "a visitor":
                s += "    Given a visitor who is not signed in opens the UI\n"
            else:
                s += f'    Given "{user}" is signed in to the UI\n'
            s += "    And the UI situation is\n" + doc(given)
            s += "    When the UI user does\n" + doc(action)
            s += "    Then the UI shows\n" + doc(outcome)
            scenarios.append(s)
            count += 1
        if not scenarios:
            continue
        feature = (f"@ui\nFeature: {story['key']} {clean(story['title'])}\n"
                   f"  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each\n"
                   f"  scenario to the browser check of its criterion in support/ui_checks.py.\n\n")
        with open(os.path.join(out_dir, story["key"] + ".feature"), "w") as handle:
            handle.write(feature + "\n".join(scenarios))
    print(f"{count} UI scenarios written")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "input"))
