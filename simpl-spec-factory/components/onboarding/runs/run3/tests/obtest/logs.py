"""Reads the backend's stdout (decision D29: tests read the container's stdout).
LOGS_CMD wins; otherwise the container that publishes the API port is found with docker."""
import json
import shlex
import subprocess
from urllib.parse import urlparse

from . import config


class LogsUnavailable(Exception):
    pass


def _command(api_base):
    if config.LOGS_CMD:
        return shlex.split(config.LOGS_CMD)
    port = urlparse(api_base).port or 80
    try:
        out = subprocess.run(["docker", "ps", "--filter", f"publish={port}", "--format", "{{.Names}}"],
                             capture_output=True, text=True, timeout=20).stdout.split()
    except (OSError, subprocess.SubprocessError) as exc:
        raise LogsUnavailable(str(exc))
    if not out:
        raise LogsUnavailable(f"no container publishes port {port}")
    return ["docker", "logs", "--since", "30m", out[0]]


def lines(api_base=None):
    cmd = _command(api_base or config.API_URL)
    try:
        res = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
    except (OSError, subprocess.SubprocessError) as exc:
        raise LogsUnavailable(str(exc))
    return (res.stdout + "\n" + res.stderr).splitlines()


def json_lines(api_base=None):
    out = []
    for line in lines(api_base):
        line = line.strip()
        start = line.find("{")
        if start < 0:
            continue
        try:
            out.append(json.loads(line[start:]))
        except ValueError:
            continue
    return out


def business_events(api_base=None):
    return [j for j in json_lines(api_base) if j.get("logger_name") == "business"]
