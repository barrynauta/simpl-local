# API fuzzing (step 70)

Schemathesis against `http://localhost:8396/v1`, contract `specs/api/decided/onboarding-be/onboarding-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 43. Failed checks: 11. Explained by a decision: 2. Findings: 9. Server errors: 1.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /mimeTypes | ST101 Server error | 500 | An unexpected error occurred |
| POST /onboardingProcedureTemplates | ST202 Schema-valid request rejected | 400 | Property participantType.id names an unknown participant type |
| POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | 400 | Property validTo must be after validSince |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | 400 | Property content[0].eidasAttribute.id is required |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST202 Schema-valid request rejected | 400 | Property participantType.id names an unknown participant type |
| PATCH /onboardingStatus/{onboardingStatusId} | ST103 Undocumented status code | 400 | Invalid input |
| PUT /mimeTypes/{mimeTypeId} | ST202 Schema-valid request rejected | 400 | Property id must match the path parameter mimeTypeId |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST202 Schema-valid request rejected | 400 | Unknown identity attribute codes: 00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000 |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST202 Schema-valid request rejected | 400 | Property eidasAttribute.id is required |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
| GET /mimeTypes | ST202 Schema-valid request rejected | D5 | sort must name a sortable property and asc or desc; the OpenAPI types it as free strings |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | D5 | sort must name a sortable property and asc or desc; the OpenAPI types it as free strings |
