"""Lists every non-passing scenario of a behave json report: feature, scenario, first failing step, message.
Usage: python3 dump.py api-upstream.json > failures-upstream.txt"""
import json, sys
d = json.load(open(sys.argv[1]))
for f in d:
    for sc in f.get("elements", []):
        if sc.get("type") == "background" or sc.get("status") in ("passed", "skipped"):
            continue
        st = next((x for x in sc["steps"] if x.get("result", {}).get("status") in ("failed", "error")), None)
        if not st:
            continue
        m = st["result"].get("error_message", "")
        m = "".join(m) if isinstance(m, list) else m
        lines = [l for l in m.splitlines() if l.strip()]
        first = next((l for l in lines if "ASSERT" in l or "Assertion" in l or "Error" in l), lines[-1] if lines else "")
        print(f"{f['location'].split('/')[-1].split(':')[0]} | {sc['name'][:90]} | {st['name'][:90]} | {first[:330]}")
