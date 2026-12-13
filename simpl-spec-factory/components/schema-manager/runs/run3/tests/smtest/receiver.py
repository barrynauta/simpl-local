"""Webhook receiver run on the host (D43).

Each scenario uses its own path /hook/<id>, so its journal holds only its own calls.
A path can be told to answer a status, to fail N times before answering 200, or to wait
before answering (to pass the 30 s read timeout of D24).
"""
import json
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


class Endpoint:
    def __init__(self):
        self.calls = []          # {"t", "headers", "body", "raw", "status"}
        self.status = 200
        self.fail_first = 0      # answer fail_status this many times first
        self.fail_status = 500
        self.delay = 0.0
        self.lock = threading.Lock()

    def next_status(self):
        with self.lock:
            if self.fail_first > 0:
                self.fail_first -= 1
                return self.fail_status
            return self.status


class Receiver:
    def __init__(self, port):
        self.port = port
        self.endpoints = {}
        self.lock = threading.Lock()
        self.server = None

    def endpoint(self, path):
        with self.lock:
            return self.endpoints.setdefault(path, Endpoint())

    def start(self):
        receiver = self

        class Handler(BaseHTTPRequestHandler):
            def log_message(self, *args):
                pass

            def do_POST(self):
                length = int(self.headers.get("Content-Length") or 0)
                raw = self.rfile.read(length) if length else b""
                ep = receiver.endpoint(self.path.split("?")[0])
                try:
                    body = json.loads(raw.decode("utf-8")) if raw else None
                except ValueError:
                    body = None
                status = ep.next_status()
                record = {"t": time.time(), "headers": {k.lower(): v for k, v in self.headers.items()},
                          "body": body, "raw": raw.decode("utf-8", "replace"), "status": status}
                with ep.lock:
                    ep.calls.append(record)
                if ep.delay:
                    time.sleep(ep.delay)
                try:
                    self.send_response(status)
                    self.send_header("Content-Length", "0")
                    self.end_headers()
                except (BrokenPipeError, ConnectionResetError):
                    pass

            def do_GET(self):
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(b"{}")

        self.server = ThreadingHTTPServer(("0.0.0.0", self.port), Handler)
        self.server.daemon_threads = True
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        return self

    def stop(self):
        if self.server:
            self.server.shutdown()
            self.server.server_close()
