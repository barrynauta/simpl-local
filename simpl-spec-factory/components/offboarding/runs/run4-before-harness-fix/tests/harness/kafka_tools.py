"""Read the notifications topic (decision E105). Options chosen for kafka-python 3.x (checked with the installed client)."""
import json
import time

from . import config


class Reader:
    """Consumer without group: sees only messages written after it was created (seeks to the end)."""

    def __init__(self):
        from kafka import KafkaConsumer, TopicPartition
        self.TopicPartition = TopicPartition
        self.consumer = KafkaConsumer(
            bootstrap_servers=config.KAFKA_BOOTSTRAP,
            group_id=None,
            enable_auto_commit=False,
            auto_offset_reset="latest",
            consumer_timeout_ms=1000,
            request_timeout_ms=30000,
            session_timeout_ms=10000,
        )
        end = time.time() + 20
        parts = None
        while time.time() < end and not parts:
            parts = self.consumer.partitions_for_topic(config.KAFKA_TOPIC)
            if not parts:
                time.sleep(0.5)
        if not parts:
            raise AssertionError("topic %s not found on %s" % (config.KAFKA_TOPIC, config.KAFKA_BOOTSTRAP))
        self.tps = [TopicPartition(config.KAFKA_TOPIC, p) for p in sorted(parts)]
        self.consumer.assign(self.tps)
        self.consumer.seek_to_end(*self.tps)
        for tp in self.tps:
            self.consumer.position(tp)

    def wait_for(self, needle, timeout=40):
        """All messages (decoded) whose value contains needle seen within timeout seconds."""
        found = []
        end = time.time() + timeout
        while time.time() < end:
            batch = self.consumer.poll(timeout_ms=1000)
            for msgs in batch.values():
                for m in msgs:
                    text = m.value.decode("utf-8", "replace") if m.value else ""
                    if needle in text:
                        found.append({"value": json.loads(text), "headers": {k: (v.decode() if v else None) for k, v in (m.headers or [])}, "raw": text})
            if found:
                time.sleep(1.5)
                batch = self.consumer.poll(timeout_ms=1000)
                for msgs in batch.values():
                    for m in msgs:
                        text = m.value.decode("utf-8", "replace") if m.value else ""
                        if needle in text:
                            found.append({"value": json.loads(text), "headers": {k: (v.decode() if v else None) for k, v in (m.headers or [])}, "raw": text})
                return found
        return found

    def close(self):
        try:
            self.consumer.close()
        except Exception:
            pass
