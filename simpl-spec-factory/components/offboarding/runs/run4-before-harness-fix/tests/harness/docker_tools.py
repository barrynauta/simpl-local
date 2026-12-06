"""Fault steps through the docker CLI (decisions E108, D118): pause, unpause, stop, start, kill, exec."""
import subprocess
import time

import requests

from . import config


def docker(*args, check=True, timeout=120):
    r = subprocess.run(["docker"] + list(args), capture_output=True, text=True, timeout=timeout)
    if check and r.returncode != 0:
        raise AssertionError("docker %s failed: %s %s" % (" ".join(args), r.stdout[-300:], r.stderr[-300:]))
    return r


def wait_ready(timeout=180):
    """Wait until the backend answers on the management port readiness probe."""
    end = time.time() + timeout
    while time.time() < end:
        try:
            r = requests.get(config.MANAGEMENT_URL + "/health/readiness", timeout=3)
            if r.status_code == 200:
                return True
        except requests.RequestException:
            pass
        time.sleep(2)
    raise AssertionError("backend not ready again after %s s" % timeout)


def restart_backend_after_kill():
    """After a kill the restart policy may bring the container back; start it when it is down."""
    time.sleep(2)
    r = docker("inspect", "-f", "{{.State.Running}}", config.BACKEND_CONTAINER, check=False)
    if "true" not in r.stdout:
        docker("start", config.BACKEND_CONTAINER)
    wait_ready()


def pg_exec(sql, db="offboarding", user=None):
    cmd = ["exec", config.POSTGRES_CONTAINER, "psql", "-U", user or "offboarding", "-d", db, "-tA", "-c", sql]
    return docker(*cmd, check=False).stdout.strip(), docker(*cmd, check=False).stderr.strip()
