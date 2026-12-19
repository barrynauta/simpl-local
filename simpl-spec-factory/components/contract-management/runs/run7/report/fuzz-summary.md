# API fuzzing (step 70)

Schemathesis against `http://localhost:8590/contract/v1`, contract `specs/api/contract-manager-be/openapi3-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 13. Failed checks: 16. Explained by a decision: 0. Findings: 16. Server errors: 0.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /agreements/search | ST108 Response violates schema | 401 | Missing or invalid credentials |
| GET /agreements/{contractAgreementId} | ST108 Response violates schema | 401 | Missing or invalid credentials |
| GET /health | ST201 Schema-violating request accepted | 200 | Invalid data should have been rejected |
| GET /health | ST203 Missing required header accepted | 200 | Got 200 when missing required 'X-Api-Key' header, expected 400, 401, 403, 406, 415, 422 |
| PATCH /agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status | ST108 Response violates schema | 401 | Missing or invalid credentials |
| GET /agreements/{contractAgreementId}/file | ST108 Response violates schema | 401 | Missing or invalid credentials |
| POST /agreements/{contractNegotiationId}/search | ST108 Response violates schema | 401 | Missing or invalid credentials |
| POST /contractOffers/{contractNegotiationId} | ST108 Response violates schema | 401 | Missing or invalid credentials |
| POST /credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create | ST108 Response violates schema | 401 | Missing or invalid credentials |
| POST /credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue | ST108 Response violates schema | 401 | Missing or invalid credentials |
| PUT /contractOffers/{contractNegotiationId}/update | ST108 Response violates schema | 405 | The method is not allowed for this resource. |
| PUT /contractOffers/{contractNegotiationId}/update | ST202 Schema-valid request rejected | 405 | The method is not allowed for this resource. |
| PUT /verifications/{contractNegotiationId} | ST108 Response violates schema | 401 | Missing or invalid credentials |
| PATCH /contractOffers/{contractNegotiationId}/{operation} | ST108 Response violates schema | 401 | Missing or invalid credentials |
| Stateful tests | ST202 Schema-valid request rejected | 400 | The request is not valid. |
| Stateful tests | ST103 Undocumented status code | 400 | The request is not valid. |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
