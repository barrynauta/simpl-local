# Changelog

All notable changes to this component are listed here. The format follows Keep a Changelog; versions follow Semantic Versioning.

## [1.0.0] - 2026-12-10

### Added
- POST /v1/participants/{participantId}/offboardings: checks, change flow, attempt record (OFFB-1 to OFFB-12).
- GET /v1/participants/{participantId}/offboardings/{offboardingId}: read back an attempt (OFFB-11).
- Forced off-boarding requests: create, list, cancel, confirm by a second operator (OFFB-25, OFFB-26).
- E-mail outbox relayed to the Kafka topic notifications (OFFB-12).
- Jobs for request expiry, recovery of open attempts, outbox relay and audit retention.
- Management port with health groups and Prometheus metrics.
