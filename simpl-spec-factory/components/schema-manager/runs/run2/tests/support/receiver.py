"""Local webhook receiver (D43). Records every POST (path, headers, JSON body, arrival time)
and answers per path: 200 by default, or a configured status, or after a delay.
Each scenario uses its own path, so journals of scenarios never mix."""
import json
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from . import config

_lock = threading.Lock()
_journal = []          # list of dicts
_behaviour = {}        # path -> {"status": int, "delay": float}
_server = None


class _Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):  # keep test output clean
        pass

    def do_POST(self):
        length = int(self.headers.get("Content-Length") or 0)
        raw = self.rfile.read(length) if length else b""
        try:
            body = json.loads(raw.decode("utf-8")) if raw else None
        except ValueError:
            body = None
        path = self.path.split("?")[0]
        with _lock:
            _journal.append({
                "path": path,
                "headers": {k.lower(): v for k, v in self.headers.items()},
                "raw": raw.decode("utf-8", "replace"),
                "body": body,
                "time": time.time(),
            })
            behaviour = dict(_behaviour.get(path, {"status": 200, "delay": 0}))
        if behaviour.get("delay"):
            time.sleep(behaviour["delay"])
        status = behaviour.get("status", 200)
        try:
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", "2")
            self.end_headers()
            self.wfile.write(b"{}")
        except (BrokenPipeError, ConnectionResetError):
            pass

    def do_GET(self):
        self.send_response(200)
        self.send_header("Content-Length", "0")
        self.end_headers()


def start():
    global _server
    if _server is not None:
        return
    _server = ThreadingHTTPServer((config.WEBHOOK_RECEIVER_BIND, config.WEBHOOK_RECEIVER_PORT), _Handler)
    _server.daemon_threads = True
    threading.Thread(target=_server.serve_forever, daemon=True).start()


def stop():
    global _server
    if _server is not None:
        _server.shutdown()
        _server = None


def is_running():
    return _server is not None


def configure(path, status=200, delay=0.0):
    with _lock:
        _behaviour[path] = {"status": status, "delay": delay}


def url_from_stack(path):
    return config.WEBHOOK_RECEIVER_URL_FROM_STACK + path


def calls(path):
    with _lock:
        return [c for c in _journal if c["path"] == path]
