# API fuzzing (step 70)

Schemathesis against `http://localhost:8696/domeBridge/v1`, contract `specs/api/dome-bridge/dome-bridge-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 20. Failed checks: 10. Explained by a decision: 0. Findings: 10. Server errors: 0.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /onboarding | ST202 Schema-valid request rejected | 400 | Valid data should have been accepted |
| POST /onboarding/correction | ST202 Schema-valid request rejected | 400 | Valid data should have been accepted |
| POST /onboarding/deactivation | ST202 Schema-valid request rejected | 412 | Valid data should have been accepted |
| POST /onboarding/decision | ST202 Schema-valid request rejected | 412 | Valid data should have been accepted |
| POST /onboarding/profileDecision | ST202 Schema-valid request rejected | 412 | Valid data should have been accepted |
| POST /onboarding/withdrawal | ST202 Schema-valid request rejected | 412 | Valid data should have been accepted |
| PUT /discoveryConfiguration | ST202 Schema-valid request rejected | 428 | Valid data should have been accepted |
| PUT /onboarding/publicationConnection | ST202 Schema-valid request rejected | 412 | Valid data should have been accepted |
| PATCH /onboarding/profile | ST202 Schema-valid request rejected | 412 | Valid data should have been accepted |
| DELETE /discoveryConfiguration | ST202 Schema-valid request rejected | 412 | Valid data should have been accepted |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
