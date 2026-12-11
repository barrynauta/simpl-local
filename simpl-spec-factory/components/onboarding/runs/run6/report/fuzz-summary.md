# API fuzzing (step 70)

Schemathesis against `http://localhost:8396/onboardingManagementApi/v1`, contract `specs/api/onboarding-be/onboarding-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 43. Failed checks: 83. Explained by a decision: 71. Findings: 12. Server errors: 0.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | 400 | validTo must be after validSince |
| DELETE /onboardingRequests/{onboardingRequestId} | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| DELETE /onboardingRequests/{onboardingRequestId} | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |
| Stateful tests | ST202 Schema-valid request rejected | 400 | Invalid sort property: ????z |
| Stateful tests | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| Stateful tests | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |
| Stateful tests | ST202 Schema-valid request rejected | 400 | Valid data should have been accepted |
| Stateful tests | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| Stateful tests | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |
| Stateful tests | ST201 Schema-violating request accepted | 414 | Invalid data should have been rejected |
| Stateful tests | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| Stateful tests | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
| POST /onboardingProcedureTemplates | ST202 Schema-valid request rejected | D4 | PUT replaces the whole resource, so an absent required field is refused (CORRECTIONS.md, O52) |
| POST /onboardingProcedureTemplates | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /eidasAttributes | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /mimeTypes | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /mimeTypes/supported | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /mimeTypes/supported | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /onboardingRequests | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| GET /onboardingStatus | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /onboardingStatus | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| GET /participantTypes | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /user/onboardingData | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /user/onboardingData | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST202 Schema-valid request rejected | D4 | PUT replaces the whole resource, so an absent required field is refused (CORRECTIONS.md, O52) |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST202 Schema-valid request rejected | D4 | PUT replaces the whole resource, so an absent required field is refused (CORRECTIONS.md, O52) |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| PATCH /onboardingStatus/{onboardingStatusId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| PATCH /onboardingStatus/{onboardingStatusId} | ST202 Schema-valid request rejected | D4 | PUT replaces the whole resource, so an absent required field is refused (CORRECTIONS.md, O52) |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| POST /mimeTypes | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| POST /onboardingRequests/{onboardingRequestId}/approve | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/approve | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| POST /onboardingRequests/{onboardingRequestId}/comments | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/documents | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| POST /onboardingRequests/{onboardingRequestId}/evaluateFaultRules | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/evaluateFaultRules | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| POST /onboardingRequests/{onboardingRequestId}/reject | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/requestRevision | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/requestRevision | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| POST /onboardingRequests/{onboardingRequestId}/submit | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| POST /onboardingRequests/{onboardingRequestId}/submit | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| PUT /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| PUT /mimeTypes/{mimeTypeId} | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| PUT /mimeTypes/{mimeTypeId} | ST202 Schema-valid request rejected | D4 | PUT replaces the whole resource, so an absent required field is refused (CORRECTIONS.md, O52) |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST202 Schema-valid request rejected | D4 | PUT replaces the whole resource, so an absent required field is refused (CORRECTIONS.md, O52) |
| PUT /onboardingRequests/{onboardingRequestId}/identityAttributes | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| GET /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| GET /onboardingRequests/{onboardingRequestId} | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| GET /onboardingRequests/{onboardingRequestId} | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /onboardingRequests/{onboardingRequestId}/documents/{documentId} | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| GET /onboardingRequests/{onboardingRequestId}/documents/{documentId} | ST204 Wrong response to undeclared method | D62 | TRACE is refused by the gateway with 400, not 405 (gateway behaviour, not the build) |
| GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| GET /onboardingRequests/{onboardingRequestId}/identityAttributes | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| PATCH /onboardingRequests/{onboardingRequestId} | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| PATCH /onboardingRequests/{onboardingRequestId}/documents | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId} | ST105 Undocumented Content-Type | D26 | the gateway answers 403 with its own body for a role the route table refuses; the OpenAPI does not describe the gateway (CORRECTIONS.md, O52) |
| Stateful tests | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| Stateful tests | ST202 Schema-valid request rejected | D36 | createMimeType with an unsupported value answers 422 as published |
| Stateful tests | ST202 Schema-valid request rejected | D4 | PUT replaces the whole resource, so an absent required field is refused (CORRECTIONS.md, O52) |
| Stateful tests | ST202 Schema-valid request rejected | D36 | createMimeType with an unsupported value answers 422 as published |
| Stateful tests | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| Stateful tests | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| Stateful tests | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| Stateful tests | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
| Stateful tests | ST103 Undocumented status code | D5 | 400, 404, 409 and 422 answers decided in D4, D5 and D21 (as amended O52) are not listed in the published OpenAPI (CORRECTIONS.md) |
