# Quality

How each quality decision (Q101 to Q108) is met in this build, and the rules that are not applicable (D124, D158). Measured results (tests, load, scan) are filled in by others: see BUILD-LOG.md.

## Quality decisions

| Decision | Target | How it is met | Evidence |
|---|---|---|---|
| Q101 Response time | p95: offboard and confirm at most 3 s; reads at most 300 ms; create and cancel at most 500 ms; error rate below 0.1 percent | Checks run in parallel with the Catalogue read; one lock row; indexed reads; the database pool is sized 10; timing metrics per operation | Load test TBD. Metric `http_server_requests_seconds` |
| Q102 Throughput | 5 requests per second for 10 minutes on one instance | Stateless service; 50 Tomcat threads; a pool of 64 for checks | Load test TBD |
| Q103 Limits | 16 KiB body, reason 20 to 2000, one pending request, time limits, breaker, pool 10, 20 agents, 1 vCPU and 1 GiB | 413 in `ApiGate`; `ReasonRule`; unique index `forced_request_one_pending`; `Settings`; breaker in `AgentClient`; Hikari `maximum-pool-size=10`; `maxAgents`; compose limits `cpus: 1`, `memory: 1g` | `docker-compose.yml`, `application.properties` |
| Q104 Availability and recovery | 99.5 percent in working hours, RTO 4 h, RPO 24 h, daily dump kept 30 days | Documented as provisional (D157); commands for dump and restore as `offboarding_owner` (E122); the recovery job closes cut-off attempts | `docs/operations.md` |
| Q105 Design load and scaling | 1,000 participants, 200 attempts a year, 5 concurrent operators | Stateless; state, lock and outbox in PostgreSQL; jobs take a lock; two instances in the stack | `docs/operations.md` |
| Q106 Maintainability | Line coverage 80 percent, mutation score 60 percent on domain logic, static analysis without HIGH, complexity at most 10 per method, 50 lines | JaCoCo and PIT are configured in `backend/pom.xml`. Domain logic is in small classes (`domain/`). Results are not measured in this document. | `backend/pom.xml`; Tests section of BUILD-LOG.md (TBD) |
| Q107 Recoverability and shutdown | Graceful stop within 20 s; recovery after a crash; outbox publishes after restart | `server.shutdown=graceful`, timeout 20s; `stop_grace_period: 25s`; `Jobs.recovery`; outbox relay with at-least-once and eventId | `application.properties`, `jobs/Jobs.java` |
| Q108 Observability | JSON logs with trace id, attempt record in the log, metrics per operation, refused counter, job metrics | Logstash encoder; `Audit` writes the record under `offboarding`; Micrometer; counters per D139 and D144 | `docs/operations.md` |

## Rules not applicable (D124, D158)

This is a stack-only build: there is no gateway, no Helm chart, no pipeline and no platform service registry.

| Rule | Reason | Decision |
|---|---|---|
| SEC-12 Tier 1 authorisation at the Spring Cloud Gateway | No gateway in the stack. The service validates the token and the role itself (ARCH-31, defence in depth). | D124 |
| SEC-13 Tier 2 authorisation at the Spring Cloud Gateway | No gateway in the stack. The service calls agents with mutual TLS. | D124 |
| CODE-45 Clients reach the REST APIs only through the API gateway | No gateway in the stack. | D124, D158 |
| ARCH-22 Every deployed service is registered in the service registry | No platform registry in a stack-only build. | D124 |
| ARCH-23 Every service has a service description | Covered by the OpenAPI and `docs/` only; the registry entry does not exist. | D124 |
| OPS-17 Main and develop branches are protected | No repository platform in this build. | D124, D158 |
| OPS-29 Chart values can be overridden from the agent-level chart | No Helm chart. | D124, D158 |
| API-79 Topic-owner-id part of a topic name is the namespace of the publisher | No Kubernetes namespace; the topic name `notifications` is fixed by E105 and the Notification Service. | D158 |
| API-80 Topic names are prefixed with the Kubernetes namespace on the shared dev cluster | No shared dev cluster. | D158 |
| ARCH-14 Scales vertically through configurable resources | No chart. Resources are set in `docker-compose.yml` instead (CPU and memory limits). | D158 |
| OPS-37 Guideline enforcement is in the pipeline from the first version | No pipeline in a stack-only build. | D158 |

Data models are delivered (D141): `docs/data-model.md` is not marked not applicable.
