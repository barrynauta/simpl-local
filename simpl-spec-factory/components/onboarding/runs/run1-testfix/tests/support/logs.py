"""Business log reader (decision D29: 'Tests read the container's stdout').

BUSINESS_LOG_COMMAND prints the component's stdout; every line that parses as a
JSON object and carries a businessOperation is a business log line."""
import json
import shlex
import subprocess
import time

from . import config



class LogSourceUnavailable(Exception):
    pass


def read_lines():
    try:
        proc = subprocess.run(shlex.split(config.BUSINESS_LOG_COMMAND), capture_output=True,
                              text=True, timeout=60)
    except (OSError, subprocess.TimeoutExpired) as exc:
        raise LogSourceUnavailable(str(exc))
    if proc.returncode != 0:
        raise LogSourceUnavailable(proc.stderr[:300])
    return proc.stdout.splitlines()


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
        if isinstance(obj, dict) and "businessOperation" in obj:
            obj["_raw"] = line[start:]
            out.append(obj)
    return out


def is_business_logger(entry):
    """D29 fixes the logger name 'business', not the JSON key: accept any key, nested or
    dotted (logger, logger_name, log.logger, ...), whose value is 'business'."""
    def walk(node):
        if isinstance(node, dict):
            return any(k != "_raw" and (v == "business" or walk(v)) for k, v in node.items())
        if isinstance(node, list):
            return any(walk(v) for v in node)
        return False
    return walk(entry)


def wait_for(predicate, timeout=20):
    deadline = time.time() + timeout
    found = []
    while time.time() < deadline:
        found = [e for e in business_lines() if predicate(e)]
        if found:
            return found
        time.sleep(1.5)
    return found
