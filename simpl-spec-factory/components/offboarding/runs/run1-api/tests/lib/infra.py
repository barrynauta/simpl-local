"""Kafka reader (decision E105) and container controls (decision E108)."""
import json
import subprocess
import time

import requests

from . import config


# ---- Kafka -------------------------------------------------------------------------------------------------------
def read_notifications(timeout_s=20):
    """Every message on the notifications topic, from the beginning up to the end offsets read at the start, as
    (value dict or raw text, headers). Fails when the topic cannot be read (SR-46), so an unreadable topic never
    looks like "no message"."""
    import time as _t
    from kafka import KafkaConsumer, TopicPartition

    consumer = KafkaConsumer(bootstrap_servers=config.KAFKA_BOOTSTRAP, group_id=None, enable_auto_commit=False,
                             request_timeout_ms=15000, api_version_auto_timeout_ms=10000)
    try:
        parts = None
        end = _t.time() + 10
        while not parts and _t.time() < end:
            parts = consumer.partitions_for_topic(config.KAFKA_TOPIC)
            if not parts:
                consumer.topics()  # refreshes the metadata
                _t.sleep(0.5)
        if not parts:
            raise AssertionError(f"cannot read the metadata of topic {config.KAFKA_TOPIC}")
        tps = [TopicPartition(config.KAFKA_TOPIC, p) for p in parts]
        consumer.assign(tps)
        consumer.seek_to_beginning(*tps)
        ends = consumer.end_offsets(tps)
        out = []
        deadline = _t.time() + timeout_s
        while any(consumer.position(tp) < ends[tp] for tp in tps):
            if _t.time() > deadline:
                raise AssertionError("could not read the notifications topic up to its end offsets")
            for recs in consumer.poll(timeout_ms=1000).values():
                for rec in recs:
                    raw = rec.value.decode("utf-8", "replace") if rec.value is not None else ""
                    try:
                        value = json.loads(raw)
                    except ValueError:
                        value = raw
                    out.append({"value": value, "raw": raw, "headers": dict(rec.headers or [])})
        return out
    finally:
        consumer.close()


def notifications_for(participant_id, timeout_s=20):
    return [m for m in read_notifications(timeout_s) if participant_id in m["raw"]]


# ---- containers ----------------------------------------------------------------------------------------------------
def docker(*args, check=True, timeout=120):
    proc = subprocess.run(["docker", *args], capture_output=True, text=True, timeout=timeout)
    if check and proc.returncode != 0:
        raise AssertionError(f"docker {' '.join(args)} failed: {proc.stderr.strip()}")
    return proc


def wait_ready(base=None, timeout=180):
    base = base or config.MANAGEMENT_URL
    end = time.time() + timeout
    while time.time() < end:
        try:
            if requests.get(base + "/health/readiness", timeout=3).status_code == 200:
                return True
        except requests.RequestException:
            pass
        time.sleep(1)
    raise AssertionError("the Offboarding service did not become ready within %ss" % timeout)


def wait_kafka(timeout=120):
    from kafka import KafkaConsumer
    end = time.time() + timeout
    while time.time() < end:
        try:
            c = KafkaConsumer(bootstrap_servers=config.KAFKA_BOOTSTRAP, request_timeout_ms=5000,
                              api_version_auto_timeout_ms=5000)
            c.topics()
            c.close()
            return True
        except Exception:  # noqa: BLE001
            time.sleep(1)
    raise AssertionError("Kafka did not come back within %ss" % timeout)


def backend_logs(since_epoch):
    proc = docker("logs", "--since", str(int(since_epoch) - 1), config.BACKEND_CONTAINER, check=False)
    lines = (proc.stdout + "\n" + proc.stderr).splitlines()
    out = []
    for line in lines:
        line = line.strip()
        if not line.startswith("{"):
            continue
        try:
            out.append(json.loads(line))
        except ValueError:
            continue
    return out
