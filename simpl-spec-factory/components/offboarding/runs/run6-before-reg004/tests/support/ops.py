"""Docker, logs and Kafka helpers (lazy: nothing here runs unless a scenario needs it)."""
import json
import subprocess
import time

import requests

from . import config


def docker(*args, timeout=180, check=True):
    p = subprocess.run(["docker"] + list(args), capture_output=True, text=True, timeout=timeout)
    if check and p.returncode != 0:
        raise AssertionError("docker %s failed: %s" % (" ".join(args), (p.stderr or p.stdout).strip()[:300]))
    return p


def container_on_port(port):
    p = docker("ps", "--filter", "publish=%s" % port, "--format", "{{.Names}}", check=False)
    names = [n for n in p.stdout.split() if n]
    if not names:
        raise AssertionError("no container publishes port %s; set LOCKTEST_CONTAINER" % port)
    return names[0]


_locktest = []


def locktest_container():
    if config.LOCKTEST_CONTAINER:
        return config.LOCKTEST_CONTAINER
    # Remember the name: a stopped container publishes no port, and the lock tests look it up again after
    # stopping it (run 6 fix).
    if not _locktest:
        _locktest.append(container_on_port(config.LOCK_TTL_API_URL.rsplit(":", 1)[-1]))
    return _locktest[0]


def wait_http(url, seconds=90, ok=lambda r: r.status_code < 500):
    end = time.time() + seconds
    last = None
    while time.time() < end:
        try:
            r = requests.get(url, timeout=5)
            if ok(r):
                return r
            last = r.status_code
        except Exception as e:
            last = str(e)[:80]
        time.sleep(1.5)
    raise AssertionError("%s did not answer within %s seconds (last: %s)" % (url, seconds, last))


def wait_ready(base, seconds=90):
    """A backend that answers any HTTP answer below 500 on the API root is up (a 401 or 404 is an answer)."""
    return wait_http(base + "/v1/participants/00000000-0000-0000-0000-000000000000/offboardings/00000000-0000-0000-0000-000000000000",
                     seconds, ok=lambda r: r.status_code < 500)


def log_records(container, since_iso):
    """Attempt records the service logged (m27, A26): JSON lines with a nested object 'offboarding'."""
    p = docker("logs", "--since", since_iso, container, check=False, timeout=120)
    out = []
    for line in (p.stdout + "\n" + p.stderr).splitlines():
        a, b = line.find("{"), line.rfind("}")
        if a < 0 or b <= a:
            continue
        try:
            j = json.loads(line[a:b + 1])
        except Exception:
            continue
        if isinstance(j, dict):
            out.append(j)
    return out


def attempt_records(container, since_iso, participant_id):
    # Both backends share the store and both run the recovery job, so a recovered record can be logged by either
    # (run 6 fix: REG-002 was recovered and logged by the main backend while the test read only the lock-test one).
    containers = [container]
    if container in (config.BACKEND_CONTAINER, config.LOCKTEST_CONTAINER or "", *(_locktest or [])):
        for other in (config.BACKEND_CONTAINER, config.LOCKTEST_CONTAINER or (_locktest[0] if _locktest else None)):
            if other and other not in containers:
                containers.append(other)
    res = []
    for j in (r for c in containers for r in log_records(c, since_iso)):
        o = j.get("offboarding")
        if isinstance(o, dict) and (o.get("participant") or {}).get("id") == participant_id:
            res.append(o)
    return res


def kafka_messages(timeout_s=0, match=None):
    """Read the whole topic with a fresh consumer; poll until match(list) is truthy or the time is up."""
    from kafka import KafkaConsumer, TopicPartition  # imported here: only scenarios that read Kafka need it
    end = time.time() + timeout_s
    while True:
        msgs = []
        c = None
        try:
            c = KafkaConsumer(bootstrap_servers=[config.KAFKA_BOOTSTRAP], group_id=None, enable_auto_commit=False,
                              auto_offset_reset="earliest", request_timeout_ms=15000, api_version_auto_timeout_ms=15000)
            parts = c.partitions_for_topic(config.KAFKA_TOPIC) or set()
            tps = [TopicPartition(config.KAFKA_TOPIC, p) for p in parts]
            c.assign(tps)
            c.seek_to_beginning(*tps)
            ends = c.end_offsets(tps)
            while any(c.position(tp) < ends[tp] for tp in tps):
                for tp, recs in c.poll(timeout_ms=1000).items():
                    for r in recs:
                        try:
                            val = json.loads(r.value.decode())
                        except Exception:
                            val = {"raw": r.value.decode(errors="replace")}
                        msgs.append({"value": val, "headers": {k: (v or b"").decode(errors="replace") for k, v in (r.headers or [])},
                                     "partition": r.partition, "offset": r.offset})
        except Exception as e:
            if time.time() >= end:
                raise AssertionError("cannot read Kafka at %s: %s" % (config.KAFKA_BOOTSTRAP, str(e)[:200]))
        finally:
            if c:
                try:
                    c.close()
                except Exception:
                    pass
        found = match(msgs) if match else msgs
        if found or time.time() >= end:
            return found if match else msgs
        time.sleep(1.5)
