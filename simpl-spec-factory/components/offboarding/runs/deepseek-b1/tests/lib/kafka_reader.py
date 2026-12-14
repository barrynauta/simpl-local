"""Reads the notifications topic. One consumer per suite run, started at the end of the topic."""
import json
import time

from lib import config


class Notifications:
    def __init__(self):
        self.consumer = None
        self.messages = []

    def start(self):
        """Remember where the topic ends now; only later messages are read."""
        if self.consumer is not None:
            return
        from kafka import KafkaConsumer, TopicPartition
        consumer = KafkaConsumer(bootstrap_servers=config.KAFKA_BOOTSTRAP, enable_auto_commit=False,
                                 group_id=None, consumer_timeout_ms=1000)
        partitions = None
        for _ in range(20):
            partitions = consumer.partitions_for_topic(config.KAFKA_TOPIC)
            if partitions:
                break
            time.sleep(0.5)
        topic_partitions = [TopicPartition(config.KAFKA_TOPIC, p) for p in sorted(partitions or {0})]
        consumer.assign(topic_partitions)
        consumer.seek_to_end(*topic_partitions)
        for tp in topic_partitions:
            consumer.position(tp)
        self.consumer = consumer

    def poll(self, millis=500):
        self.start()
        try:
            batches = self.consumer.poll(timeout_ms=millis)
        except Exception:  # broker restarting: try again on the next poll
            time.sleep(1)
            return
        for records in batches.values():
            for record in records:
                raw = record.value.decode("utf-8", "replace") if record.value else ""
                try:
                    value = json.loads(raw)
                except ValueError:
                    value = None
                self.messages.append({
                    "value": value, "raw": raw,
                    "headers": {k: (v.decode("utf-8", "replace") if v else "") for k, v in (record.headers or [])},
                })

    def about(self, participant_id):
        return [m for m in self.messages if participant_id in m["raw"]]

    def wait_for(self, participant_id, count=1, seconds=30):
        end = time.time() + seconds
        while time.time() < end and len(self.about(participant_id)) < count:
            self.poll()
        return self.about(participant_id)

    def watch(self, participant_id, seconds):
        end = time.time() + seconds
        while time.time() < end:
            self.poll()
        return self.about(participant_id)


notifications = Notifications()
