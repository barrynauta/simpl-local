"""Print the failed steps of reports/ui.json with their messages (helper for reading a run)."""
import json
import sys

path = sys.argv[1] if len(sys.argv) > 1 else "reports/ui.json"
d = json.load(open(path))
tot = {"passed": 0, "failed": 0, "skipped": 0, "other": 0}
for f in d:
    for e in f.get("elements", []):
        if e.get("type") != "scenario":
            continue
        st = e.get("status")
        tot[st if st in tot else "other"] += 1
        if st == "failed":
            print("FAILED:", f["location"].split(":")[0], e["name"][:100])
            for s in e["steps"]:
                if s.get("result", {}).get("status") == "failed":
                    msg = "\n".join(s["result"].get("error_message", [])) if isinstance(s["result"].get("error_message"), list) else s["result"].get("error_message", "")
                    print("   step:", s["keyword"], s["name"][:140])
                    print("   ", msg.strip().splitlines()[-1][:700] if msg.strip() else "")
print(tot)
