# API fuzzing (step 70)

Schemathesis against `http://localhost:8396/onboardingManagementApi/v1`, contract `specs/api/onboarding-be/onboarding-v1.yaml`, 30 examples per operation, seed 1. Known failures from `fuzz-known.yaml` are explained by a decision; the rest are findings.

Operations: 43. Failed checks: 83. Explained by a decision: 1. Findings: 82. Server errors: 0.

## Findings

| Operation | Check | Status | Server answer |
|---|---|---|---|
| POST /onboardingProcedureTemplates | ST108 Response violates schema | 400 | Invalid value for participantType |
| POST /onboardingProcedureTemplates | ST202 Schema-valid request rejected | 400 | Invalid value for participantType |
| GET /eidasAttributes | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /mimeTypes | ST103 Undocumented status code | 400 | Invalid value for sort |
| GET /mimeTypes/supported | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /mimeTypes/supported | ST103 Undocumented status code | 400 | Received: 400 |
| GET /onboardingRequests | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| GET /onboardingStatus | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /onboardingStatus | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| GET /participantTypes | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /user/onboardingData | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /user/onboardingData | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | 404 | Onboarding template not found |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST108 Response violates schema | 404 | Onboarding template not found |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | 404 | Onboarding template not found |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | 400 | Invalid value for onboardingProcedureTemplateId |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | 404 | Onboarding template not found |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules | ST103 Undocumented status code | 404 | Onboarding template not found |
| PATCH /onboardingStatus/{onboardingStatusId} | ST108 Response violates schema | 404 | Onboarding status not found |
| PATCH /onboardingStatus/{onboardingStatusId} | ST103 Undocumented status code | 400 | The field label is required |
| PATCH /onboardingStatus/{onboardingStatusId} | ST202 Schema-valid request rejected | 400 | The field label is required |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST108 Response violates schema | 404 | Onboarding template not found |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | ST103 Undocumented status code | 400 | Invalid value for onboardingProcedureTemplateId |
| POST /mimeTypes | ST103 Undocumented status code | 409 | A MIME type with value application/pdf already exists |
| POST /mimeTypes | ST108 Response violates schema | 400 | The request body is required |
| POST /onboardingRequests/{onboardingRequestId}/approve | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/approve | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| POST /onboardingRequests/{onboardingRequestId}/comments | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/documents | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| POST /onboardingRequests/{onboardingRequestId}/evaluateFaultRules | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/evaluateFaultRules | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| POST /onboardingRequests/{onboardingRequestId}/reject | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/requestRevision | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/requestRevision | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| POST /onboardingRequests/{onboardingRequestId}/submit | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| POST /onboardingRequests/{onboardingRequestId}/submit | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| PUT /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 409 | A MIME type with value application/pdf already exists |
| PUT /mimeTypes/{mimeTypeId} | ST108 Response violates schema | 400 | The request body is required |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes | ST103 Undocumented status code | 404 | Onboarding template not found |
| PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 404 | Onboarding template not found |
| PUT /onboardingRequests/{onboardingRequestId}/identityAttributes | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| GET /mimeTypes/{mimeTypeId} | ST108 Response violates schema | 404 | MIME type not found |
| GET /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 400 | Invalid value for mimeTypeId |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 404 | Onboarding template not found |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 400 | Invalid value for validationRuleId |
| GET /onboardingRequests/{onboardingRequestId} | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| GET /onboardingRequests/{onboardingRequestId} | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /onboardingRequests/{onboardingRequestId}/documents/{documentId} | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| GET /onboardingRequests/{onboardingRequestId}/documents/{documentId} | ST204 Wrong response to undeclared method | 400 | Unsupported method TRACE returned 400, expected 405 Method Not Allowed |
| GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| GET /onboardingRequests/{onboardingRequestId}/identityAttributes | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| PATCH /onboardingRequests/{onboardingRequestId} | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| PATCH /onboardingRequests/{onboardingRequestId}/documents | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 409 | The MIME type is in use and cannot be deleted |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 400 | Invalid value for mimeTypeId |
| DELETE /mimeTypes/{mimeTypeId} | ST103 Undocumented status code | 404 | MIME type not found |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST103 Undocumented status code | 404 | Onboarding template not found |
| DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | ST108 Response violates schema | 400 | Invalid value for validationRuleId |
| DELETE /onboardingRequests/{onboardingRequestId} | ST108 Response violates schema | 404 | Onboarding request not found |
| DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId} | ST105 Undocumented Content-Type | 403 | The user does not have the roles to perform the operation |
| Stateful tests | ST202 Schema-valid request rejected | 422 | The MIME type DATA_PROVIDER is not supported |
| Stateful tests | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| Stateful tests | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |
| Stateful tests | ST202 Schema-valid request rejected | 400 | The field value is required |
| Stateful tests | ST202 Schema-valid request rejected | 400 | Valid data should have been accepted |
| Stateful tests | ST202 Schema-valid request rejected | 400 | The request body is malformed or has a wrong field type |
| Stateful tests | ST108 Response violates schema | 400 | Invalid value for onboardingProcedureTemplateId |
| Stateful tests | ST103 Undocumented status code | 400 | Received: 400 |
| Stateful tests | ST103 Undocumented status code | 400 | Received: 400 |
| Stateful tests | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| Stateful tests | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |
| Stateful tests | ST103 Undocumented status code | 400 | Received: 400 |
| Stateful tests | ST103 Undocumented status code | 400 | Received: 400 |
| Stateful tests | ST201 Schema-violating request accepted | 414 | Invalid data should have been rejected |
| Stateful tests | ST103 Undocumented status code | 414 | Received: 414 |
| Stateful tests | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| Stateful tests | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |
| Stateful tests | ST109 JSON deserialization error | 400 | Response must be valid JSON with 'Content-Type: application/json' header: |
| Stateful tests | ST104 Missing Content-Type header | 400 | The following media types are documented in the schema: |

## Explained by a decision

| Operation | Check | Decision | Reason |
|---|---|---|---|
| Stateful tests | ST202 Schema-valid request rejected | D5 | sort must name a sortable property and asc or desc; the OpenAPI types it as free strings |
