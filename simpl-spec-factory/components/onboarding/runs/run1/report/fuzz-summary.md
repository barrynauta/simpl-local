# API fuzzing (step 70)

Schemathesis against `http://localhost:8396/v1`, contract `specs/api/onboarding-be/onboarding-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 43. Failed checks: 46. Explained by a decision: 0. Findings: 46. Server errors: 0.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /onboardingProcedureTemplates | ST202 Schema-valid request rejected | 400 | 'expirationTimeframe' must be greater than or equal to 1 |
| POST /onboardingProcedureTemplates | ST103 Undocumented status code | 415 | The request body must be application/json |
| GET /mimeTypes | ST103 Undocumented status code | 400 | 'sort' must be property,(asc/desc) with a supported property |
| GET /mimeTypes | ST202 Schema-valid request rejected | 400 | 'page' must be 0 or more and 'size' 1 to 100 |
| GET /mimeTypes/supported | ST205 Allow header mismatch | 200 | `Allow: GET,HEAD,DELETE,PUT,POST,PATCH,OPTIONS` does not match the schema. Undocumented methods advertised: DELETE, PATCH, POST, PUT |
| GET /mimeTypes/supported | ST103 Undocumented status code | 400 | A path or query parameter is missing or invalid |
| GET /user/onboardingData | ST205 Allow header mismatch | 200 | `Allow: GET,HEAD,POST,PUT,PATCH,DELETE,OPTIONS` does not match the schema. Undocumented methods advertised: DELETE, PATCH, POST, PUT |
| GET /user/onboardingData | ST103 Undocumented status code | 404 | The resource does not exist |
| POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | 400 | 'validTo' must be after 'validSince' |
| POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | 415 | The request body must be application/json |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST202 Schema-valid request rejected | 400 | 'expirationTimeframe' must be greater than or equal to 1 |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | 415 | The request body must be application/json |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | 400 | 'content' must not be null |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | 415 | The request body must be application/json |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | 400 | A path or query parameter is missing or invalid |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | 400 | A path or query parameter is missing or invalid |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | 400 | 'sort' must be property,(asc/desc) with a supported property |
| PATCH /onboardingStatus/{onboardingStatusId} | ST205 Allow header mismatch | 200 | `Allow: GET,HEAD,POST,PUT,PATCH,DELETE,OPTIONS` does not match the schema. Undocumented methods advertised: DELETE, GET, POST, PUT |
| PATCH /onboardingStatus/{onboardingStatusId} | ST103 Undocumented status code | 400 | The request could not be processed |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | 400 | A path or query parameter is missing or invalid |
| POST /mimeTypes | ST103 Undocumented status code | 415 | The request body must be application/json |
| POST /mimeTypes | ST202 Schema-valid request rejected | 400 | 'value' must match \ |
| POST /onboardingRequests/{onboardingRequestId}/approve | ST103 Undocumented status code | 400 | The request could not be processed |
| POST /onboardingRequests/{onboardingRequestId}/reject | ST103 Undocumented status code | 400 | The request could not be processed |
| POST /onboardingRequests/{onboardingRequestId}/requestRevision | ST103 Undocumented status code | 400 | The request could not be processed |
| POST /onboardingRequests/{onboardingRequestId}/submit | ST103 Undocumented status code | 400 | The request could not be processed |
| PUT /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 415 | The request body must be application/json |
| PUT /mimeTypes/{mimeTypeId} | ST202 Schema-valid request rejected | 400 | The request body is missing, is not valid JSON or does not match the schema |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | 415 | The request body must be application/json |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 415 | The request body must be application/json |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST202 Schema-valid request rejected | 400 | 'name' must not be blank |
| GET /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 400 | A path or query parameter is missing or invalid |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 400 | A path or query parameter is missing or invalid |
| GET /onboardingRequests/{onboardingRequestId}/identityAttributes | ST103 Undocumented status code | 400 | The request could not be processed |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 409 | The mime type is still used |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 400 | A path or query parameter is missing or invalid |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 404 | The mime type does not exist |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |
| DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId} | ST103 Undocumented status code | 400 | The request could not be processed |
| Stateful tests | ST103 Undocumented status code | 404 | The onboarding procedure template does not exist |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
