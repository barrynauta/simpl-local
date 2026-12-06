"""Fault steps (docker CLI, decision E108/D118) and the Kafka reader for the notifications topic."""
import json, subprocess, time
import requests
from . import config

def docker(*args, check=True):
    r = subprocess.run(["docker", *args], capture_output=True, text=True, timeout=120)
    if check and r.returncode != 0:
        raise RuntimeError(f"docker {' '.join(args)} failed: {r.stderr[:300]}")
    return r

def wait_ready(base=None, seconds=120):
    base = base or config.MANAGEMENT_URL
    end = time.time() + seconds
    while time.time() < end:
        try:
            if requests.get(base + "/health/readiness", timeout=3).status_code == 200:
                return True
        except Exception:
            pass
        time.sleep(1)
    raise RuntimeError("the backend did not become ready again")

def kafka_messages(to=None, timeout=20.0, contains=None):
    """Reads the topic from the start and returns the decoded messages for the address `to`
    (and containing `contains` in the message text) found within `timeout` seconds."""
    from kafka import KafkaConsumer
    c = KafkaConsumer(config.KAFKA_TOPIC, bootstrap_servers=config.KAFKA_BOOTSTRAP, auto_offset_reset="earliest",
                      enable_auto_commit=False, consumer_timeout_ms=3000)
    found = []
    end = time.time() + timeout
    try:
        while time.time() < end:
            for rec in c:
                try:
                    msg = json.loads(rec.value.decode("utf-8"))
                except Exception:
                    continue
                if to and msg.get("to") != to:
                    continue
                if contains and contains not in (msg.get("message") or ""):
                    continue
                msg["_headers"] = {k: v for k, v in (rec.headers or [])}
                found.append(msg)
                if len(found) >= 1:
                    pass
            if found:
                break
            time.sleep(1)
    finally:
        c.close()
    return found
