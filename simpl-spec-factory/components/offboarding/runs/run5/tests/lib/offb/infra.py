"""Kafka notices, docker controls (E108, D118), container logs, metrics and the test clock (E117)."""
import datetime
import json
import re
import subprocess
import time

import requests

from . import config as C


# ------------------------------------------------------------------------------------------------ kafka
class Notices:
    """Reads the topic 'notifications' from an offset mark; messages are attributed by participant id."""

    def __init__(self):
        self._consumer = None

    def _c(self):
        if self._consumer is None:
            from kafka import KafkaConsumer
            # only options kafka-python 2.x accepts (lesson of Off-boarding run 1)
            self._consumer = KafkaConsumer(bootstrap_servers=C.KAFKA_BOOTSTRAP, enable_auto_commit=False,
                                           auto_offset_reset="earliest", consumer_timeout_ms=1000,
                                           request_timeout_ms=30000)
        return self._consumer

    def _tps(self):
        from kafka import TopicPartition
        c = self._c()
        parts = c.partitions_for_topic(C.KAFKA_TOPIC)
        if not parts:
            c.topics()
            parts = c.partitions_for_topic(C.KAFKA_TOPIC) or set()
        return [TopicPartition(C.KAFKA_TOPIC, p) for p in sorted(parts)]

    def mark(self):
        try:
            tps = self._tps()
            if not tps:
                return {}
            c = self._c()
            c.assign(tps)
            return {tp.partition: off for tp, off in c.end_offsets(tps).items()}
        except Exception as exc:  # noqa: BLE001
            raise AssertionError(f"Kafka at {C.KAFKA_BOOTSTRAP} cannot be read: {exc}")

    def read(self, mark, timeout=10.0, until=None):
        """All messages after mark; stops early when until(messages) is true."""
        from kafka import TopicPartition
        c = self._c()
        deadline = time.time() + timeout
        msgs = []
        positioned = set()
        while True:
            tps = self._tps()
            if tps:
                c.assign(tps)
                for tp in tps:
                    if tp.partition not in positioned:
                        c.seek(tp, mark.get(tp.partition, 0))
                        positioned.add(tp.partition)
                batch = c.poll(timeout_ms=500)
                for _tp, records in batch.items():
                    for rec in records:
                        msgs.append(_decode(rec))
            if until is not None and until(msgs):
                return msgs
            if time.time() >= deadline:
                return msgs
            if not tps:
                time.sleep(0.5)

    def for_participant(self, mark, pid, timeout=10.0, expect=None):
        def mine(ms):
            return [m for m in ms if m["value"] is not None and pid in json.dumps(m["value"])]
        if expect is None:
            msgs = self.read(mark, timeout)
        else:
            msgs = self.read(mark, timeout, until=lambda ms: len(mine(ms)) >= expect)
        return mine(msgs)


def _decode(rec):
    try:
        value = json.loads(rec.value.decode("utf-8")) if rec.value is not None else None
    except ValueError:
        value = {"_raw": rec.value.decode("utf-8", "replace")}
    headers = {}
    for k, v in rec.headers or []:
        headers[k] = v.decode("utf-8", "replace") if isinstance(v, (bytes, bytearray)) else v
    return {"value": value, "headers": headers, "offset": rec.offset, "partition": rec.partition,
            "timestamp": rec.timestamp}


# ----------------------------------------------------------------------------------------------- docker
def docker(*args, check=True, timeout=180):
    proc = subprocess.run(["docker", *args], capture_output=True, text=True, timeout=timeout)
    if check and proc.returncode != 0:
        raise AssertionError(f"docker {' '.join(args)} failed ({proc.returncode}): {proc.stderr.strip()[:400]}")
    return proc


def container_for_port(port):
    proc = docker("ps", "-a", "--filter", f"publish={port}", "--format", "{{.Names}}", check=False)
    names = [n for n in proc.stdout.split() if n]
    if not names:
        raise AssertionError(f"no container publishes port {port}; set LOCK_TTL_CONTAINER")
    return names[0]


def lock_ttl_container():
    if C.LOCK_TTL_CONTAINER:
        return C.LOCK_TTL_CONTAINER
    port = C.LOCK_TTL_API_URL.rsplit(":", 1)[-1].split("/")[0]
    return container_for_port(port)


def container_running(name):
    proc = docker("inspect", "-f", "{{.State.Running}}", name, check=False)
    return proc.stdout.strip() == "true"


def logs_since(name, since_epoch):
    """Structured (JSON) log lines of a container since a moment; non-JSON lines are skipped."""
    since = datetime.datetime.fromtimestamp(since_epoch - 2, datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    proc = docker("logs", "--since", since, name, check=False, timeout=60)
    lines = []
    for raw in (proc.stdout + "\n" + proc.stderr).splitlines():
        raw = raw.strip()
        i = raw.find("{")
        if i < 0:
            continue
        try:
            obj = json.loads(raw[i:])
        except ValueError:
            continue
        if isinstance(obj, dict):
            lines.append(obj)
    return lines


def values(obj):
    """Every scalar value in a nested structure (for robust log checks)."""
    if isinstance(obj, dict):
        for v in obj.values():
            yield from values(v)
    elif isinstance(obj, list):
        for v in obj:
            yield from values(v)
    else:
        yield obj


def find_key(obj, key):
    if isinstance(obj, dict):
        for k, v in obj.items():
            if k == key:
                yield v
            yield from find_key(v, key)
    elif isinstance(obj, list):
        for v in obj:
            yield from find_key(v, key)


def wait_http_ok(url, timeout=90, headers=None, ok=lambda r: r.status_code < 500):
    deadline = time.time() + timeout
    last = None
    while time.time() < deadline:
        try:
            r = requests.get(url, headers=headers or {}, timeout=5)
            if ok(r):
                return r
            last = f"{r.status_code}"
        except requests.RequestException as exc:
            last = str(exc)
        time.sleep(1)
    raise AssertionError(f"{url} not ready within {timeout}s (last: {last})")


# ---------------------------------------------------------------------------------------------- metrics
_METRIC = re.compile(r'^([a-zA-Z_:][a-zA-Z0-9_:]*)(\{([^}]*)\})?\s+([-+0-9.eEInfa]+)')


def metrics(url=None):
    resp = requests.get(f"{url or C.MANAGEMENT_URL}/metrics", timeout=15)
    if resp.status_code != 200:
        raise AssertionError(f"/metrics answered {resp.status_code}")
    out = []
    for line in resp.text.splitlines():
        if not line or line.startswith("#"):
            continue
        m = _METRIC.match(line)
        if not m:
            continue
        labels = dict(re.findall(r'([a-zA-Z_][a-zA-Z0-9_]*)="((?:[^"\\]|\\.)*)"', m.group(3) or ""))
        try:
            out.append((m.group(1), labels, float(m.group(4))))
        except ValueError:
            pass
    return out


def metric_sum(samples, name, **labels):
    return sum(v for n, lab, v in samples if n == name and all(lab.get(k) == str(val) for k, val in labels.items()))


# ------------------------------------------------------------------------------------------- test clock
def set_clock(instant):
    r = requests.put(C.TEST_CLOCK_URL, json={"instant": instant}, timeout=10)
    if r.status_code >= 300:
        raise AssertionError(f"PUT {C.TEST_CLOCK_URL} answered {r.status_code}: {r.text[:200]}")


def reset_clock():
    try:
        requests.delete(C.TEST_CLOCK_URL, timeout=10)
    except requests.RequestException:
        pass


# -------------------------------------------------------------------------------------------- postgres
def psql(sql, user=None, db=None, check=True):
    return docker("exec", C.POSTGRES_CONTAINER, "psql", "-v", "ON_ERROR_STOP=1", "-At", "-U",
                  user or C.POSTGRES_OWNER_USER, "-d", db or C.POSTGRES_DB, "-c", sql, check=check)
