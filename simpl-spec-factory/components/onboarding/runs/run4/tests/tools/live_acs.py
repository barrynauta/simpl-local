"""Lists the live acceptance criteria: every AC of input/ids.json that is not struck and not retired by D74
(SIMPL-24286/AC3 is un-retired by the D74 settlement). Used by check_coverage.py and COVERAGE.md."""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
INPUT = os.path.normpath(os.path.join(HERE, "..", "..", "input"))


def load():
    ids = json.load(open(os.path.join(INPUT, "ids.json")))
    decisions = json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))
    retired = dict(next(d for d in decisions if d["id"] == "D74")["retires"])
    retired.pop("SIMPL-24286/AC3", None)  # D74 settlement: un-retire
    stories = []
    for s in ids["stories"]:
        live = [a["id"] for a in s["acs"] if not a["struck"] and a["id"] not in retired]
        stories.append({"key": s["key"], "title": s["title"], "live": live,
                        "retired": [a["id"] for a in s["acs"] if a["id"] in retired],
                        "struck": [a["id"] for a in s["acs"] if a["struck"]]})
    return stories, retired, decisions


if __name__ == "__main__":
    stories, retired, _ = load()
    n = 0
    for s in stories:
        n += len(s["live"])
        print(f'{s["key"]:12} {len(s["live"]):2} {s["title"][:90]}')
    print("live", n, "retired", len(retired))
