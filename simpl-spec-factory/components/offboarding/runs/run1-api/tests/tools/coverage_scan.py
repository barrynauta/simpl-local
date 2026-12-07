"""Scans the feature files for tags; used to build COVERAGE.md and to list gaps."""
import glob, json, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

def scenarios():
    out = []
    for path in sorted(glob.glob(os.path.join(ROOT, "features", "**", "*.feature"), recursive=True)):
        ftags, pending = [], []
        rel = os.path.relpath(path, ROOT)
        for n, line in enumerate(open(path, encoding="utf-8"), 1):
            s = line.strip()
            if s.startswith("@"):
                pending += s.split()
            elif s.startswith("Feature:"):
                ftags, pending = pending, []
            elif re.match(r"(Scenario|Scenario Outline):", s):
                out.append({"file": rel, "line": n, "name": s.split(":", 1)[1].strip(), "tags": ftags + pending})
                pending = []
    return out

if __name__ == "__main__":
    print(json.dumps(scenarios(), indent=1))
