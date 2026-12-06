# API fuzzing (step 70)

Schemathesis against `http://localhost:8486/v1`, contract `specs/api/offboarding-be/offboarding-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 7. Failed checks: 6. Explained by a decision: 0. Findings: 6. Server errors: 1.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /participants/{participantId}/offboardings | ST204 Wrong response to undeclared method | 400 | The request path or query is not valid |
| POST /participants/{participantId}/forcedOffboardingRequests | ST204 Wrong response to undeclared method | 400 | The request path or query is not valid |
| POST /participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation | ST204 Wrong response to undeclared method | 400 | The request path or query is not valid |
| POST /participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation | ST204 Wrong response to undeclared method | 400 | The request path or query is not valid |
| GET /participants/{participantId}/offboardings/{offboardingId} | ST204 Wrong response to undeclared method | 400 | The request path or query is not valid |
| GET /participants/{participantId}/forcedOffboardingRequests | ST102 Server error on undeclared request Content-Type | 500 | An unexpected error occurred |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
