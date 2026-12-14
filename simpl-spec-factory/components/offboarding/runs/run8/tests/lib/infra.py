"""Kafka, containers and logs (decisions E105, E108)."""
import json
import os
import subprocess
import time
import requests
from lib import config

_names = {}


def docker(*args, check=True, input_=None, timeout=180):
    p = subprocess.run(["docker", *args], capture_output=True, text=True, timeout=timeout, input=input_)
    if check:
        assert p.returncode == 0, "docker %s failed: %s" % (" ".join(args), p.stderr.strip()[:400])
    return p


def _label(name, label):
    p = docker("inspect", "-f", '{{index .Config.Labels "com.docker.compose.%s"}}' % label, name, check=False)
    return p.stdout.strip() if p.returncode == 0 else None


def _find(*filters):
    args = ["ps", "-a", "--filter", "label=com.docker.compose.project=" + config.PROJECT]
    for f in filters:
        args += ["--filter", f]
    return docker(*args, "--format", "{{.Names}}", check=False).stdout.split()


def container(key):
    """Container of a service of this compose project. A named container of another project is never used."""
    if key not in _names:
        name = os.environ.get(config.CONTAINERS[key])
        if not name or _label(name, "project") != config.PROJECT:
            if key == "locktest":
                port = config.LOCK.split(":")[-1].split("/")[0]
                found = _find("publish=" + port) or _find("label=com.docker.compose.service=backend-short")
            else:
                found = _find("label=com.docker.compose.service=" + key)
            assert found, "no %s container in compose project %s (set COMPOSE_PROJECT)" % (key, config.PROJECT)
            name = found[0]
        _names[key] = name
    return _names[key]


def ready(base, seconds=90):
    """Wait until an API instance answers again: a call without a token gets 401."""
    end = time.time() + seconds
    while time.time() < end:
        try:
            if requests.get(base + "/participants/x/forcedOffboardingRequests", timeout=3).status_code == 401:
                return True
        except requests.RequestException:
            pass
        time.sleep(1)
    raise AssertionError("instance at %s not answering within %s s" % (base, seconds))


def logs(key, since):
    p = docker("logs", "--since", since, container(key), check=False)
    return (p.stdout + p.stderr).splitlines()


def json_logs(since, keys=("backend", "locktest")):
    out = []
    for key in keys:
        for line in logs(key, since):
            try:
                obj = json.loads(line[line.index("{"):])
                if isinstance(obj, dict):
                    out.append((obj, line))
            except ValueError:
                pass
    return out


def records(since, participant_id):
    """Attempt records in the logs: the nested object under 'offboarding' (A26)."""
    found = []
    for obj, _ in json_logs(since):
        rec = obj.get("offboarding")
        if isinstance(rec, dict) and participant_id in json.dumps(rec):
            found.append(rec)
    return found


class Kafka:
    """Reads the topic from the offsets marked at the start of the scenario."""

    def __init__(self):
        self.start = None

    def _consumer(self):
        from kafka import KafkaConsumer, TopicPartition
        c = KafkaConsumer(bootstrap_servers=config.KAFKA, group_id=None, enable_auto_commit=False,
                          consumer_timeout_ms=1000, request_timeout_ms=15000, session_timeout_ms=10000)
        parts = [TopicPartition(config.TOPIC, p) for p in (c.partitions_for_topic(config.TOPIC) or [])]
        c.assign(parts)
        return c, parts

    def mark(self):
        try:
            c, parts = self._consumer()
            self.start = {p.partition: o for p, o in c.end_offsets(parts).items()} if parts else {}
            c.close()
        except Exception:
            self.start = {}

    def read(self):
        c, parts = self._consumer()
        out = []
        for p in parts:
            c.seek(p, (self.start or {}).get(p.partition, 0))
        for m in (c if parts else []):
            out.append({"value": json.loads(m.value.decode()), "raw": m.value.decode(),
                        "headers": {k: (v or b"").decode() for k, v in (m.headers or [])}})
        c.close()
        return out

    def notices(self, p):
        return [m for m in self.read()
                if m["value"].get("to") == p.email or p.id in m["value"].get("message", "")]

    def wait(self, p, count=1, seconds=30):
        end = time.time() + seconds
        while True:
            found = self.notices(p)
            if len(found) >= count or time.time() > end:
                return found
            time.sleep(1)
