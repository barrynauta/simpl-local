# Schema Manager (build of 13 December 2026)

This folder documents the Schema Manager built from the specs and decisions in `input/`.

| Document | Content |
|---|---|
| [architecture.md](architecture.md) | components, stack, data flow, store model, security |
| [api-notes.md](api-notes.md) | the decided contract, how it differs from the frozen OpenAPI, calls to other services |
| [../TRACEABILITY.md](../TRACEABILITY.md) | decisions and stories to code and tests |
| [../REUSE.md](../REUSE.md) | reuse decisions per capability |
| [../QUALITY.md](../QUALITY.md) | tests, coverage, static checks, fuzzing |
| [../DEVIATIONS.md](../DEVIATIONS.md) | rules and stack items not followed, with reasons |
| [../SECURITY-SCAN.md](../SECURITY-SCAN.md) | Trivy results before and after fixes |
| [../BUILD-LOG.md](../BUILD-LOG.md) | gaps, choices, problems, what does not work |

## Quick start

```
bash stack.sh up       # build and start everything, wait until healthy
bash smoke.sh          # finish-line smoke test
bash stack.sh down     # stop and remove containers and volumes
```

| Service | URL |
|---|---|
| API | http://localhost:8296/v1 (contract at /v1/openapi.yaml) |
| UI | http://localhost:4533 (log in as ga-admin or ga-viewer, password `Password1!`) |
| Keycloak | http://localhost:8293 (realm simpl; token endpoint /realms/simpl/protocol/openid-connect/token, client schema-tests) |
| Mailpit | http://localhost:8295 (API /api/v1) |
| Backend with unreachable store | http://localhost:8299/v1 after `bash stack.sh store-down-up` |

Webhook receivers on the host are reached by the backend as `http://host.docker.internal:8298`.

## Repositories

- `backend/`: schema-manager-be (Java 21, Spring Boot 3.5.14, Jena 6.3.0), `./mvnw verify`.
- `frontend/`: schema-manager-fe (Vue 3, Vite, TypeScript, PrimeVue, Tailwind), `npm ci && npm test`.
- `infra/`: Fuseki image, Keycloak realm, stubs of the Identity Provider, Authentication Provider and
  Vocabulary Manager, Apprise image.
