# The contract for run 4: the published OpenAPI, plus a few story-backed corrections

Decision D65 as settled on 8 December 2026 (journal O44): writers, tests and the fuzzer use the **published** files in `onboarding-be/` as the contract. The decided copy of runs 2 and 3 (177 added status codes, the D16 limits, the D4 type list) is retired: it is kept outside the input set, in `superseded/decided-api-run3/`.

Where the published file and a decision differ, the decision wins. These are the story-backed places (details in `decisions/decisions.json`):

| Where | Published OpenAPI | Build | Basis |
|---|---|---|---|
| All error answers | Problem schema, no list of types | `application/problem+json`; `type` as upstream `urn:problem-type:simpl:<badRequest, conflict, notFound, unprocessableEntity, ...>`; message in `detail`; `traceId` allowed; Spring's own 405 and 406 without a type | D4, D62 |
| The two eIDAS upload messages | not specified | also in `title`, with the story's exact text | SIMPL-20249, D4 |
| Illegal status moves (submit, approve, reject, requestRevision) | no 409 | 400, as the stories and upstream | SIMPL-6270, D36 |
| deleteValidationRule of a rule a request has run | 204 | 204: deleted for good, requests keep their snapshot | SIMPL-24263 AC1, D52 |
| expirationTimeframe | minimum 0 | 0 to 1000; a count of the unit; PATCH changes only the fields sent | SIMPL-22405, D12 |
| setLabel, getUserOnboardingData | declared | built | D36, D62 |
| createMimeType with an unsupported value | 422 | 422 as published (upstream answers 415: an upstream bug) | D36 |
| getOnboardingTemplate of an unknown id | 204 | 204 as published | D36 |

Not changed any more (dropped 8 December as beyond upstream and the requirements): array and text length limits of D16, the 17 problem types, the D15 caps, https-only and the host allow list for validation URIs, case-insensitive MIME uniqueness.

APIs that Onboarding **calls** (not serves) are in `specs/consumed-api/`: the Document Validation API v1 (D22, with a client-credentials token from the service account `onboarding-sa`) and the Identity Provider tier 1 v2 (participant creation on approval; CSR upload and credentials for D78).

## Added 9 December 2026 (journal O52, run 4 questions)

| Where | Published OpenAPI | Build | Basis |
|---|---|---|---|
| PUT /mimeTypes/{id}, PUT /onboardingProcedureTemplates/{id} | not stated | PUT replaces the whole resource: an absent `value` is refused (400), absent `applicationInstructions` are cleared | upstream `MimeTypeServiceImpl.updateBy` (whole DTO mapped), D4, D57 |
| POST /onboardingProcedureTemplates `identityAttributes` | required | required; an empty list is valid | upstream `CreateOnboardingTemplateArgs` (`@NotNull`, no size rule), D17 |
| Removing a document template that a rule uses | not stated | 422 unprocessableEntity | upstream, SIMPL-24176, D21 as amended |
| evaluateFaultRules outside IN_REVIEW, and the other illegal status moves | not stated | 400 ("Operation not permitted") | upstream `transitionForbidden()`, D7 as amended |
| DELETE /onboardingRequests/{id} by a user with neither APPLICANT nor NOTARY | not stated | 403 from the backend (business role branch on the decoded claims) | upstream `OnboardingRequestControllerV1.deleteOnboardingRequest`, D26 as amended |
| credentialId on PATCH | no status rule | allowed in any status; format check stays | upstream, SIMPL-22405 AC1, D18 as amended |
| Error answers | no 400, 404 or 409 listed on templates, rules and MIME types; no gateway 403 | the codes of D4, D5 and D21 as amended; the gateway's own 403 body; the problem body allows `traceId`; `participantType` is the closed list of D33 | D4, D5, D21, D33 |

The Tier 1 gateway route table that decides roles under E2 is now an input: `specs/environment/iaa-slice/routes-authority-3.0.5.yml` (tier-1-gateway v3.0.5). Where D26 and the table differ, the table wins (D26 as amended).

The Security Attributes Provider contract is in `specs/consumed-api/securityattributesprovider/`.
