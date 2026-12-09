"""Summarises reports/ui.json (behave JSON): one line per scenario that did not pass, with
the failing step and the first lines of its error."""
import json
import sys

path = sys.argv[1] if len(sys.argv) > 1 else "reports/ui.json"
data = json.load(open(path))
counts = {}
for feat in data:
    for el in feat.get("elements", []):
        if el.get("type") == "background":
            continue
        st = el.get("status", "skipped")
        counts[st] = counts.get(st, 0) + 1
        if st in ("failed", "error") or (st == "skipped" and "--all" in sys.argv):
            step = next((s for s in el.get("steps", []) if s.get("result", {}).get("status") in ("failed", "error")), None)
            msg = ""
            if step:
                err = step["result"].get("error_message") or ""
                if isinstance(err, list):
                    err = "\n".join(err)
                lines = [l for l in err.splitlines() if l.strip() and not l.startswith(("Traceback", "  File", "    "))]
                msg = " | ".join(lines[-2:])[:600]
            print(f"[{st}] {feat['location'].split('/')[-1].split(':')[0]}:{el['location'].split(':')[-1]} "
                  f"{el['name']}\n    step: {step['keyword'] + ' ' + step['name'] if step else '-'}\n    {msg}")
print(counts)
