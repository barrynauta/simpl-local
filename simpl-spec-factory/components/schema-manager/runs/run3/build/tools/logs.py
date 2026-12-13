"""Prints the JSON logs of a container in a readable form: python3 tools/logs.py < docker-logs"""
import json
import sys

for line in sys.stdin:
    try:
        d = json.loads(line)
    except ValueError:
        if not line.lstrip().startswith("at "):
            print(line.rstrip()[:300])
        continue
    print(d.get("level"), d.get("logger_name", "")[-40:], d.get("message", "")[:400])
    if d.get("stack_trace"):
        print(d["stack_trace"][:1500])
