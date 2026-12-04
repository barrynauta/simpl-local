# API fuzzing (step 70)

Schemathesis against `http://localhost:8396/v1`, contract `specs/api/decided/onboarding-be/onboarding-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 43. Failed checks: 10. Explained by a decision: 1. Findings: 9. Server errors: 0.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /onboardingProcedureTemplates | ST202 Schema-valid request rejected | 400 | Unknown participant type id e3e70682-c209-1cac-a29f-6fbed82c07cd |
| POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | 400 | Property 'validTo' must be after validSince |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | 400 | Property 'content[0].eidasAttribute.id' is required |
| GET /mimeTypes | ST202 Schema-valid request rejected | 400 | Query parameter 'page' must be an integer |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST202 Schema-valid request rejected | 400 | Unknown participant type id e3e70682-c209-1cac-a29f-6fbed82c07cd |
| PUT /mimeTypes/{mimeTypeId} | ST202 Schema-valid request rejected | 400 | Property 'id' must equal the mimeTypeId of the path |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST202 Schema-valid request rejected | 400 | Unknown identity attribute code: 000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000 |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST202 Schema-valid request rejected | 400 | Property 'eidasAttribute.id' is required |
| Stateful tests | ST202 Schema-valid request rejected | 400 | Property 'description' must not contain NUL characters |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | D5 | sort must name a sortable property and asc or desc; the OpenAPI types it as free strings |
