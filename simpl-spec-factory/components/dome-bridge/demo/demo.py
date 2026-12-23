#!/usr/bin/env python3
"""DOME Bridge demo: one page that shows both directions of the Bridge on screen.

    python3 demo.py            starts the Bridge stack if it is not running, prepares it, opens the page
    python3 demo.py --fresh    the same on an empty stack (stack.sh down first): only the seed offerings of the stub

What it shows (http://127.0.0.1:8700):
  - left:   a demo page for the Governance Authority's AI services: publish, align, withdraw an AI service
  - middle: what the DOME stub (TMF620 subset) holds, live
  - right:  a consumer search with the DOME Marketplace scope, through the Bridge
  - below:  every call the demo makes to the Bridge, with its answer

The two outer panels are demo pages, not Simpl screens; the DOME panel reads our stub, not the real DOME.
Only the Python standard library is used. The page talks to this script; the script holds the test tokens.
"""
import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

HERE = Path(__file__).resolve().parent
PORT = int(os.environ.get("DEMO_PORT", "8700"))
API = os.environ.get("API_URL", "http://localhost:8696/domeBridge/v1").rstrip("/")
HEALTH = os.environ.get("HEALTH_URL", "http://localhost:8697/actuator/health")
TOKENS = os.environ.get("TOKEN_URL", "http://localhost:8693/realms/simpl/protocol/openid-connect/token")
CLIENT = os.environ.get("TOKEN_CLIENT", "dome-tests")
DOME = os.environ.get("DOME_STUB_URL", "http://localhost:8690").rstrip("/") + \
    "/tmf-api/productCatalogManagement/v4/productOffering"
BAO = os.environ.get("OPENBAO_URL", "http://localhost:8692").rstrip("/")
BAO_TOKEN = os.environ.get("OPENBAO_TOKEN", "root")  # the dev root token of the local test stack
STACK = os.environ.get("STACK_SCRIPT") or next(
    (str(p) for p in (HERE.parent / "runs/run1/build/stack.sh",
                      Path.home() / "src/spec-factory-runs/simpl-open-dome-bridge-run1/build/work/stack.sh")
     if p.exists()), "")
USERS = {"fm": "fm1", "qma": "qma1", "publisher": "publisher1"}  # users of the local test realm

LOG = []              # calls to the Bridge, newest last
SERVICES = []         # aiServiceIds published from the page, in order
NAMES = {}            # aiServiceId -> name typed on the page
_tokens = {}
_lock = threading.Lock()


def http(method, url, body=None, headers=None, form=None, timeout=20):
    h = dict(headers or {})
    data = None
    if form is not None:
        data = urllib.parse.urlencode(form).encode()
        h["Content-Type"] = "application/x-www-form-urlencoded"
    elif body is not None:
        data = json.dumps(body).encode()
        h["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, method=method, headers=h)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            raw, status, rh = r.read(), r.status, dict(r.headers)
    except urllib.error.HTTPError as e:
        raw, status, rh = e.read(), e.code, dict(e.headers)
    try:
        js = json.loads(raw) if raw else None
    except ValueError:
        js = raw.decode(errors="replace")
    return status, js, rh


def token(who):
    t = _tokens.get(who)
    if t and t[1] > time.time() + 20:
        return t[0]
    user = USERS[who]
    status, js, _ = http("POST", TOKENS, form={"grant_type": "password", "client_id": CLIENT,
                                               "username": user, "password": f"{user}-pw"})
    if status != 200:
        raise RuntimeError(f"no token for {user}: {status} {js}")
    _tokens[who] = (js["access_token"], time.time() + int(js.get("expires_in", 60)))
    return js["access_token"]


def bridge(who, method, path, body=None, if_match=None, quiet=False):
    h = {"Authorization": f"Bearer {token(who)}", "Accept": "application/json"}
    if if_match:
        h["If-Match"] = if_match
    status, js, rh = http(method, API + path, body, h)
    if not quiet:
        with _lock:
            LOG.append({"at": time.strftime("%H:%M:%S"), "who": who, "call": f"{method} /domeBridge/v1{path}",
                        "status": status, "answer": js})
            del LOG[:-60]
    return status, js, rh.get("ETag") or rh.get("Etag")


# -- making the stack ready -------------------------------------------------------------------------
def bridge_up():
    try:
        return http("GET", HEALTH, timeout=3)[0] == 200
    except OSError:
        return False


def ensure_stack():
    if "--fresh" in sys.argv and STACK:
        print("Removing the stack and its data ...", flush=True)
        subprocess.run(["bash", STACK, "down"], cwd=Path(STACK).parent, check=True, capture_output=True)
    if bridge_up():
        return
    if not STACK:
        sys.exit("The Bridge does not answer on " + HEALTH + " and no stack.sh was found. Set STACK_SCRIPT.")
    print(f"Starting the Bridge stack ({STACK}) ...", flush=True)
    subprocess.run(["bash", STACK, "up"], cwd=Path(STACK).parent, check=True, capture_output=True)
    for _ in range(90):
        if bridge_up():
            return
        time.sleep(2)
    sys.exit("The Bridge did not become healthy.")


def prepare():
    """Discovery on (sandbox) and a CONNECTED onboarding, so publishing works from the first click."""
    status, js, etag = bridge("fm", "GET", "/discoveryConfiguration", quiet=True)
    if status == 404:
        bridge("fm", "PUT", "/discoveryConfiguration", {"environment": "sandbox"})
    status, js, etag = bridge("fm", "GET", "/onboarding", quiet=True)
    state = js.get("state") if status == 200 and isinstance(js, dict) else None
    if state == "CONNECTED":
        return
    if state not in (None, "REJECTED", "WITHDRAWN", "DEACTIVATED"):
        print(f"The onboarding is {state}; the demo needs it CONNECTED. Run 'bash {STACK} down' and start again.")
        return
    http("POST", f"{BAO}/v1/secret/data/dome-bridge/demo-credentials",
         {"data": {"clientId": "energy-ds", "clientSecret": "demo"}}, {"X-Vault-Token": BAO_TOKEN})
    _, _, etag = bridge("fm", "POST", "/onboarding", {"environment": "sandbox", "displayName": "Energy data space",
                                                      "contactEmail": "fm@example.test"})
    _, _, etag = bridge("fm", "POST", "/onboarding/decision", {"decision": "APPROVED", "domeReference": "DOME-1"},
                        if_match=etag)
    bridge("fm", "PUT", "/onboarding/publicationConnection", {"credentialsSecretRef": "demo-credentials"},
           if_match=etag)


# -- the page's own API ----------------------------------------------------------------------------
def services():
    out = []
    for sid in SERVICES:
        status, js, _ = bridge("publisher", "GET", f"/offerings/{sid}", quiet=True)
        row = js if status == 200 else {"aiServiceId": sid, "state": f"({status})"}
        row["name"] = NAMES.get(sid, sid)
        out.append(row)
    return out


def description(name, text, version):
    return {"name": name, "description": text or f"{name}, version {version}", "category": "AI"}


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def send(self, status, payload, ctype="application/json"):
        data = payload if isinstance(payload, bytes) else json.dumps(payload).encode()
        self.send_response(status)
        self.send_header("Content-Type", ctype)
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def body(self):
        n = int(self.headers.get("Content-Length") or 0)
        return json.loads(self.rfile.read(n) or b"{}")

    def do_GET(self):
        p = urllib.parse.urlparse(self.path).path
        if p in ("/", "/index.html"):
            return self.send(200, (HERE / "index.html").read_bytes(), "text/html; charset=utf-8")
        if p == "/api/state":
            status, js, _ = http("GET", DOME)
            with _lock:
                log = list(LOG)
            _, onb, _ = bridge("fm", "GET", "/onboarding", quiet=True)
            return self.send(200, {"services": services(), "dome": js if status == 200 else [],
                                   "log": log, "onboarding": (onb or {}).get("state") if isinstance(onb, dict) else None})
        self.send(404, {"error": "no such page"})

    def do_POST(self):
        p = urllib.parse.urlparse(self.path).path
        b = self.body()
        try:
            if p == "/api/publish":
                name = (b.get("name") or "").strip() or "Demo AI service"
                sid = "demo-" + "".join(c for c in name.lower().replace(" ", "-") if c.isalnum() or c == "-")[:30] \
                      + "-" + time.strftime("%H%M%S")
                status, js, _ = bridge("publisher", "POST", "/offerings",
                                       {"aiServiceId": sid, "aiServiceVersion": "1.0",
                                        "description": description(name, b.get("description"), "1.0")})
                if status == 202:
                    SERVICES.append(sid)
                    NAMES[sid] = name
                return self.send(200, {"status": status, "answer": js})
            if p == "/api/align":
                sid, version = b["aiServiceId"], b.get("version") or "1.1"
                name = NAMES.get(sid)
                status, js, _ = bridge("publisher", "PUT", f"/offerings/{sid}",
                                       {"aiServiceVersion": version,
                                        "description": description(name or sid, None, version)})
                return self.send(200, {"status": status, "answer": js})
            if p == "/api/withdraw":
                status, js, _ = bridge("publisher", "DELETE", f"/offerings/{b['aiServiceId']}")
                return self.send(200, {"status": status, "answer": js})
            if p == "/api/search":
                status, js, _ = bridge("qma", "POST", "/searches", {"text": b.get("text") or ""})
                return self.send(200, {"status": status, "answer": js})
        except Exception as exc:  # shown on the page
            return self.send(500, {"error": str(exc)})
        self.send(404, {"error": "no such call"})


def main():
    ensure_stack()
    prepare()
    srv = ThreadingHTTPServer(("127.0.0.1", PORT), Handler)
    url = f"http://127.0.0.1:{PORT}"
    print(f"DOME Bridge demo on {url} (Ctrl-C stops it)", flush=True)
    if not os.environ.get("NO_BROWSER"):
        threading.Timer(0.5, webbrowser.open, [url]).start()
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
