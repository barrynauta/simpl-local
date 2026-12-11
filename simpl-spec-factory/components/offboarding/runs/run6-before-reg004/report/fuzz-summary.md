# API fuzzing (step 70)

Schemathesis against `http://localhost:8486/v1`, contract `specs/api/offboarding-be/offboarding-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 7. Failed checks: 1. Explained by a decision: 0. Findings: 1. Server errors: 1.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| GET /participants/{participantId}/forcedOffboardingRequests | ST102 Server error on undeclared request Content-Type | 500 | An unexpected error occurred |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
