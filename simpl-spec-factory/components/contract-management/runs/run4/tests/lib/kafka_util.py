"""Reading the notification topic (decisions D20, E4)."""
import json
import time

from . import config as C


def _consumer():
    from kafka import KafkaConsumer
    return KafkaConsumer(
        C.KAFKA_TOPIC,
        bootstrap_servers=C.KAFKA_BOOTSTRAP,
        group_id=None,
        auto_offset_reset="earliest",
        enable_auto_commit=False,
        consumer_timeout_ms=1500,
        request_timeout_ms=15000,
        session_timeout_ms=10000,
        api_version_auto_timeout_ms=10000,
    )


def find_messages(needle, timeout=10.0, min_count=1):
    """Poll the topic until at least min_count messages whose value contains `needle` are seen."""
    end = time.time() + timeout
    found = []
    seen_offsets = set()
    consumer = None
    try:
        consumer = _consumer()
        while True:
            for msg in consumer:
                key = (msg.partition, msg.offset)
                if key in seen_offsets:
                    continue
                seen_offsets.add(key)
                text = (msg.value or b"").decode("utf-8", "replace")
                if needle in text:
                    headers = {k: (v.decode("utf-8", "replace") if isinstance(v, bytes) else v)
                               for k, v in (msg.headers or [])}
                    try:
                        value = json.loads(text)
                    except ValueError:
                        value = None
                    found.append({"headers": headers, "value": value, "text": text})
            if len(found) >= min_count or time.time() >= end:
                return found
            time.sleep(0.3)
    finally:
        if consumer is not None:
            consumer.close()
