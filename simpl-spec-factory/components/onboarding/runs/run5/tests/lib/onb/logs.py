"""Business log lines of the main backend, read through LOGS_CMD (build profile; never a guessed container
name). A business line is a JSON object whose logger ('logger' as D56 settled, or 'logger_name') is
'business'. Field names of the event are the build's (D29 settled: the field set of SIMPL-32181 and
SIMPL-31516), so checks look for values, not for key names, except where a decision names the key."""
import json
import subprocess
import time

from . import config


def read_lines():
    proc = subprocess.run(config.LOGS_CMD, shell=True, capture_output=True, text=True, timeout=60)
    return (proc.stdout or "").splitlines() + (proc.stderr or "").splitlines()


def business_lines():
    out = []
    for line in read_lines():
        start = line.find("{")
        if start < 0:
            continue
        try:
            obj = json.loads(line[start:])
        except ValueError:
            continue
        logger = str(obj.get("logger") or obj.get("logger_name") or obj.get("loggerName") or "")
        if logger == "business" or logger.endswith(".business"):
            out.append((line[start:], obj))
    return out


def _values(obj):
    if isinstance(obj, dict):
        for v in obj.values():
            yield from _values(v)
    elif isinstance(obj, list):
        for v in obj:
            yield from _values(v)
    else:
        yield obj


def find(operation, contains=(), wait=None):
    """Business lines whose text contains the operation name (lower case, D29) and every given text."""
    wait = config.LOG_WAIT if wait is None else wait
    deadline = time.time() + wait
    while True:
        hits = [(raw, obj) for raw, obj in business_lines()
                if operation in raw and all(c in raw for c in contains if c)]
        if hits or time.time() >= deadline:
            return hits
        time.sleep(1.0)


def actor_of(obj):
    for key, value in (obj.items() if isinstance(obj, dict) else []):
        if "actor" in key.lower() and isinstance(value, str) and value in ("USER", "SYSTEM"):
            return value
        if isinstance(value, dict):
            inner = actor_of(value)
            if inner:
                return inner
    return None
