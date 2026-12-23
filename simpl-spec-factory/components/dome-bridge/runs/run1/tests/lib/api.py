"""HTTP client, tokens, OpenBao, logs, docker."""
import json
import os
import re
import shlex
import subprocess
import time
import uuid

import requests

import config

_tokens = {}
_bao_token = None


def token(user, client=None, fresh=False):
    client = client or config.TOKEN_CLIENT
    cached = _tokens.get((user, client))
    if cached and not fresh and time.time() - cached[1] < 200 and client == config.TOKEN_CLIENT:
        return cached[0]
    r = requests.post(config.TOKEN_URL, timeout=20, data={
        "grant_type": "password", "client_id": client, "username": user, "password": f"{user}-pw",
        "scope": "openid"})
    assert r.status_code == 200, f"no token for {user}: {r.status_code} {r.text}"
    value = r.json()["access_token"]
    _tokens[(user, client)] = (value, time.time())
    return value


class Resp:
    """A response with the trace id that was sent."""

    def __init__(self, r, trace):
        self.status = r.status_code
        self.headers = r.headers
        self.text = r.text
        self.trace = trace
        self.elapsed = r.elapsed.total_seconds()
        try:
            self.json = r.json() if r.content else None
        except ValueError:
            self.json = None

    def __repr__(self):
        return f"{self.status} {self.text[:600]}"


def call(method, path, user="fm", body=None, if_match=None, headers=None, data=None, bearer=None,
         base=None, ctype=None, trace=None, timeout=40):
    """path is relative to the base address, without /domeBridge/v1. user None sends no token."""
    trace = trace or uuid.uuid4().hex
    h = {"traceparent": f"00-{trace}-{uuid.uuid4().hex[:16]}-01", "Accept": "application/json"}
    if bearer:
        h["Authorization"] = f"Bearer {bearer}"
    elif user:
        h["Authorization"] = f"Bearer {token(config.USERS.get(user, user))}"
    if if_match is not None:
        h["If-Match"] = if_match
    if body is not None:
        data = json.dumps(body).encode()
        ctype = ctype or ("application/merge-patch+json" if method == "PATCH" else "application/json")
    if ctype:
        h["Content-Type"] = ctype
    if headers:
        h.update(headers)
    r = requests.request(method, (base or config.API_URL) + path, headers=h, data=data, timeout=timeout)
    return Resp(r, trace)


def etag(version):
    return f'"{version}"'


# -- OpenBao -----------------------------------------------------------------
def bao_token():
    global _bao_token
    if _bao_token:
        return _bao_token
    _bao_token = config.OPENBAO_TOKEN
    if not _bao_token:
        try:
            cid = sh(f"docker compose -p {config.COMPOSE_PROJECT} ps -q openbao").split()[0]
            info = json.loads(sh(f"docker inspect {cid}"))[0]
            for item in info["Config"]["Env"] or []:
                k, _, v = item.partition("=")
                if k in ("BAO_DEV_ROOT_TOKEN_ID", "VAULT_DEV_ROOT_TOKEN_ID"):
                    _bao_token = v
        except Exception:
            pass
    _bao_token = _bao_token or "root"
    return _bao_token


def bao(method, kind, name, **kw):
    return requests.request(method, f"{config.OPENBAO_URL}/v1/secret/{kind}/dome-bridge/{name}",
                            headers={"X-Vault-Token": bao_token()}, timeout=10, **kw)


def write_secret(name, data):
    r = bao("POST", "data", name, json={"data": data})
    assert r.status_code in (200, 204), f"cannot write secret {name}: {r.status_code} {r.text}"


def delete_secret(name):
    bao("DELETE", "metadata", name)


def secret_exists(name):
    r = bao("GET", "data", name)
    assert r.status_code in (200, 404), f"cannot read secret {name}: {r.status_code} {r.text}"
    return r.status_code == 200


# -- docker and logs ---------------------------------------------------------
def sh(cmd, check=True, timeout=300):
    p = subprocess.run(shlex.split(cmd), capture_output=True, text=True, timeout=timeout)
    if check and p.returncode != 0:
        raise RuntimeError(f"{cmd} failed ({p.returncode}): {p.stderr[-800:]}")
    return p.stdout


def logs(since):
    stamp = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(since - 5))
    out = sh(f"{config.LOG_CMD} --since {stamp}", timeout=60)
    assert out.strip(), f"no log output from: {config.LOG_CMD}"
    return out.splitlines()


def flatten(obj, out):
    for k, v in obj.items():
        if isinstance(v, dict):
            flatten(v, out)
        else:
            out.setdefault(k, v)
    return out


def audit_entries(since):
    """JSON log lines with logger 'audit' (D25)."""
    entries = []
    for line in logs(since):
        start = line.find("{")
        if start < 0:
            continue
        try:
            obj = json.loads(line[start:])
        except ValueError:
            continue
        if not isinstance(obj, dict):
            continue
        flat = flatten(obj, {})
        named = any(str(flat.get(k)) == "audit" for k in ("logger", "logger_name", "name", "loggerName")) \
            or str((obj.get("log") or {}).get("logger") if isinstance(obj.get("log"), dict) else "") == "audit"
        if named and "action" in flat and "result" in flat:
            entries.append(flat)
    return entries


def bridge_container():
    if config.BRIDGE_CONTAINER:
        return config.BRIDGE_CONTAINER
    ids = sh(f"docker ps -q --filter publish={config.BRIDGE_PORT}").split()
    assert ids, f"no running container publishes port {config.BRIDGE_PORT}"
    return ids[0]


def wait_ready(timeout=120):
    end = time.time() + timeout
    while time.time() < end:
        try:
            r = requests.get(f"{config.MANAGEMENT_URL}/actuator/health/readiness", timeout=3)
            if r.status_code == 200 and r.json().get("status") == "UP":
                if requests.get(f"{config.API_URL}/searchScope", timeout=3).status_code == 401:
                    return
        except requests.RequestException:
            pass
        time.sleep(1)
    raise AssertionError("the Bridge is not ready again")


def restart_bridge():
    cid = bridge_container()
    sh(f"docker restart {cid}")
    wait_ready()


def natural_secret(text):
    return re.sub(r"[^a-z0-9-]", "-", text.lower())[:60]
