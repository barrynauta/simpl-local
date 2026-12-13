# API fuzzing (step 70)

Schemathesis against `http://localhost:8296/v1`, contract `specs/api/schema_openapi.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 19. Failed checks: 10. Explained by a decision: 0. Findings: 10. Server errors: 0.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /schemas | ST202 Schema-valid request rejected | 400 | Invalid file extension. |
| POST /schemas/{schemaName}/versions | ST202 Schema-valid request rejected | 400 | Invalid file extension. |
| POST /vocabularies | ST103 Undocumented status code | 404 | The requested resource does not exist. |
| POST /vocabularies | ST204 Wrong response to undeclared method | 404 | The requested resource does not exist. |
| GET /schemas | ST108 Response violates schema | 200 | null is not of type "string" |
| GET /schemas/{schemaName}/{version} | ST202 Schema-valid request rejected | 400 | The request URL is not acceptable. |
| GET /vocabularies | ST103 Undocumented status code | 404 | The requested resource does not exist. |
| PATCH /schemas/{schemaName} | ST205 Allow header mismatch | 405 | Method OPTIONS is not supported for this resource. |
| DELETE /webhooks/{webhookId} | ST103 Undocumented status code | 400 | The request URL is not acceptable. |
| Stateful tests | ST202 Schema-valid request rejected | 415 | Server refused to accept the request because the message content format is not supported. |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
