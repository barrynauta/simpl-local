# API notes

The contract is offboarding-v1.yaml, served unchanged at GET /v1/openapi.yaml (no token needed).

- Refusal order (D153): 401, 403, 404 unknown path, 405 with Allow (any method, TRACE included), 415, 413 (body over
  16 KiB), 406, 400 (path, then query, then body). A body-less request with an unreadable Content-Type is 400
  (D161). Unknown query parameters are ignored; malformed ones are 400 (D143).
- Every problem has exactly type, title, status, detail and instance (instance is a fresh urn:uuid). Types start with
  urn:problem-type:simpl:offboarding:.
- Tokens: issuer http://localhost:8483/realms/simpl, audience offboarding-be, zero clock skew (D122), role IATTR_M as
  realm role or as client role of offboarding-be (E114, D154).
- Location headers are paths (D137). Timestamps carry microseconds (D159).
- X-Correlation-Id: 1 to 64 characters of [A-Za-z0-9-] is kept, anything else is replaced by a UUID; the id is on the
  answer, on every outgoing call, on the Kafka message and in every log line (D127).
- Management port: /health/liveness, /health/readiness, /metrics (Prometheus), /test/clock (PUT {"instant"} and
  DELETE; only when OFFBOARDING_TEST_CLOCK is true; moves domain time only, E117, E120).
- Metrics: http_server_requests_seconds, offboarding_refused_requests_total{operation,status,reason},
  offboarding_attempts_total{result}, offboarding_job_runs_total, offboarding_job_items_total and
  offboarding_job_failures_total{job}; all registered at 0 at start.
