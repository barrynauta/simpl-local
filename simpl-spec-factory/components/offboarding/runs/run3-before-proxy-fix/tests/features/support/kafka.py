"""Background collector for the topic notifications (client: confluent-kafka)."""
import json
import threading
import time
import uuid

from . import config

_lock = threading.Lock()
_msgs = []
_state = {"started": False, "error": None, "assigned": False}


def _loop():
    from confluent_kafka import Consumer
    try:
        c = Consumer({"bootstrap.servers": config.KAFKA_BOOTSTRAP, "group.id": "tests-" + uuid.uuid4().hex,
                      "auto.offset.reset": "earliest", "enable.auto.commit": False})
        c.subscribe([config.KAFKA_TOPIC])
    except Exception as e:  # pragma: no cover
        _state["error"] = str(e)
        return
    while True:
        try:
            m = c.poll(1.0)
        except Exception as e:  # pragma: no cover
            _state["error"] = str(e)
            time.sleep(1)
            continue
        if m is None:
            continue
        if m.error():
            continue
        _state["assigned"] = True
        try:
            val = json.loads(m.value().decode("utf-8"))
        except Exception:
            val = None
        hdrs = {k: (v.decode() if isinstance(v, bytes) else v) for k, v in (m.headers() or [])}
        with _lock:
            _msgs.append({"value": val, "headers": hdrs, "t": time.time(), "offset": m.offset()})


def start():
    if _state["started"]:
        return
    _state["started"] = True
    threading.Thread(target=_loop, daemon=True).start()


def messages_to(address):
    with _lock:
        return [m for m in _msgs if isinstance(m["value"], dict) and m["value"].get("to") == address]


def wait_for(address, count=1, timeout=30.0, exact=False):
    start()
    end = time.time() + timeout
    while time.time() < end:
        got = messages_to(address)
        if len(got) >= count:
            break
        time.sleep(0.5)
    return messages_to(address)


def settle(address, seconds=8.0):
    """Wait a while and return what was published to the address (to check 'exactly one')."""
    time.sleep(seconds)
    return messages_to(address)
