"""Read the notification topic from the point where a scenario started."""
import json
import time

import factory as f


def _consumer():
    from kafka import KafkaConsumer
    return KafkaConsumer(bootstrap_servers=f.KAFKA_BOOTSTRAP, group_id=None,
                         enable_auto_commit=False)


def _partitions(consumer):
    from kafka import TopicPartition
    consumer.topics()
    parts = consumer.partitions_for_topic(f.KAFKA_TOPIC) or set()
    return [TopicPartition(f.KAFKA_TOPIC, p) for p in sorted(parts)]


def mark():
    consumer = _consumer()
    try:
        parts = _partitions(consumer)
        if not parts:
            return {}
        return {tp.partition: off for tp, off in consumer.end_offsets(parts).items()}
    finally:
        consumer.close()


def read_since(offsets, predicate, seconds):
    """Messages matching predicate; returns as soon as there is one, or after `seconds`."""
    found = []
    end = time.time() + seconds
    consumer = _consumer()
    try:
        parts = []
        while not parts and time.time() < end:
            parts = _partitions(consumer)
            if not parts:
                time.sleep(0.5)
        if not parts:
            return found
        consumer.assign(parts)
        for tp in parts:
            consumer.seek(tp, offsets.get(tp.partition, 0))
        while True:
            for records in consumer.poll(timeout_ms=500).values():
                for record in records:
                    headers = {k: (v or b"").decode("utf-8", "replace") for k, v in record.headers}
                    try:
                        value = json.loads(record.value)
                    except (ValueError, TypeError):
                        value = None
                    message = {"headers": headers, "value": value,
                               "raw": (record.value or b"").decode("utf-8", "replace")}
                    if predicate(message):
                        found.append(message)
            if found or time.time() >= end:
                return found
    finally:
        consumer.close()
