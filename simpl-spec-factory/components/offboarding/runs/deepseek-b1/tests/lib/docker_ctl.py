"""The docker CLI for the fault steps (E108, D118) and for reading the service logs."""
import json
import subprocess
import time
from urllib.parse import urlsplit

import requests

from lib import config

_names = {}


def run(*args, check=True, timeout=120, input_text=None):
    p = subprocess.run(["docker", *args], capture_output=True, text=True, timeout=timeout, input=input_text)
    if check:
        assert p.returncode == 0, f"docker {' '.join(args[:4])} failed: {p.stderr[:600]}"
    return p


def _exists(name):
    return bool(name) and run("inspect", name, check=False).returncode == 0


def _by_port(url):
    port = urlsplit(url).port
    out = run("ps", "--format", "{{.Names}}", "--filter", f"publish={port}", check=False).stdout.split()
    return out[0] if out else ""


def name(role):
    """Container name of 'backend', 'locktest', 'kafka' or 'postgres'. The name is remembered,
    because a stopped container publishes no port."""
    if role in _names:
        return _names[role]
    configured = {"backend": config.BACKEND_CONTAINER, "locktest": config.LOCKTEST_CONTAINER,
                  "kafka": config.KAFKA_CONTAINER, "postgres": config.POSTGRES_CONTAINER}[role]
    # The port tells the truth when the configured name belongs to another compose project.
    if role in ("backend", "locktest"):
        found = _by_port(config.API_URL if role == "backend" else config.LOCK_TTL_API_URL)
        if configured and _exists(configured) and (not found or found == configured):
            found = configured
        elif not found and _exists(configured):
            found = configured
    else:
        backend = name("backend")
        project = run("inspect", "-f", '{{index .Config.Labels "com.docker.compose.project"}}', backend,
                      check=False).stdout.strip()
        found = ""
        if project:
            out = run("ps", "-a", "--format", "{{.Names}}", "--filter", f"label=com.docker.compose.project={project}",
                      "--filter", f"label=com.docker.compose.service={role}", check=False).stdout.split()
            found = out[0] if out else ""
        if not found and _exists(configured):
            found = configured
    assert found, f"no running container for '{role}' (configured: '{configured}')"
    _names[role] = found
    return found


def remember_all():
    for role in ("backend", "locktest", "kafka", "postgres"):
        try:
            name(role)
        except Exception:
            pass


def kill(role):
    run("kill", name(role))


def stop(role, grace=25):
    run("stop", "-t", str(grace), name(role))


def start(role):
    run("start", name(role))


def is_running(role):
    return run("inspect", "-f", "{{.State.Running}}", name(role), check=False).stdout.strip() == "true"


def wait_api(url, seconds=90):
    """Wait until the API answers at all (401 without a token is an answer)."""
    end = time.time() + seconds
    last = None
    while time.time() < end:
        try:
            r = requests.get(url + "/participants/00000000-0000-0000-0000-000000000000/forcedOffboardingRequests",
                             timeout=3)
            last = r.status_code
            if r.status_code == 401:
                return
        except requests.RequestException as exc:
            last = exc
        time.sleep(1)
    raise AssertionError(f"{url} did not answer within {seconds} s (last: {last})")


def wait_postgres(seconds=60):
    end = time.time() + seconds
    while time.time() < end:
        p = run("exec", name("postgres"), "pg_isready", "-d", config.POSTGRES_DB, check=False)
        if p.returncode == 0:
            return
        time.sleep(1)
    raise AssertionError("PostgreSQL did not come back")


def logs(role, since_epoch):
    p = run("logs", "--since", str(int(since_epoch) - 1), name(role))
    return (p.stdout + p.stderr).splitlines()


def log_records(since_epoch):
    """JSON log lines of every backend instance (both share the store and run the jobs).
    Fails when either cannot be read: a missing log must never prove that nothing was logged.
    A container a scenario stopped on purpose keeps its logs and its remembered name."""
    out = []
    for role in ("backend", "locktest"):
        for line in logs(role, since_epoch):
            start_at = line.find("{")
            if start_at < 0:
                continue
            try:
                value = json.loads(line[start_at:])
            except ValueError:
                continue
            if isinstance(value, dict):
                out.append((value, line))
    return out


def psql(user, sql, database=None):
    return run("exec", "-i", name("postgres"), "psql", "-U", user, "-d", database or config.POSTGRES_DB,
               "-v", "ON_ERROR_STOP=1", "-At", check=False, input_text=sql)
