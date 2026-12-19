# Pinned upstream Kafka with the Alpine packages upgraded (SECURITY-SCAN.md).
FROM apache/kafka:latest@sha256:77e3df9054047a88b520d0cc46e16696d3b22022e1d580aeccd2632df6532837
USER root
RUN apk upgrade --no-cache
USER appuser
