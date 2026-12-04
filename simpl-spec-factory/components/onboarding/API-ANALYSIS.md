# Onboarding API: specification, consistency and the reasons for failure

3 December 2026. Analysis by Claude (claude-opus-5-5) in the conversation, at Barry's request, after run 1 and its test-fix addendum (`runs/run1-testfix/ADDENDUM.md`). Sources: the three OpenAPI files of onboarding-be at 6b7b9d1 (`specs/api/onboarding-be/`), the step 21a/21b API checks (`validation/api-checks.md`, `validation/api-review.md`), the decisions (`decisions/decisions.json`), the run 1 report, the Simpl API guidelines (`guidelines/sources/architecture/api-guidelines.md`, rules API-01 to API-80) and the OpenAPI files of the four other components in this project (Vocabulary Manager, Schema Manager, Contract Management, Catalogue). Public and project data only.

## 1. In one paragraph

The Onboarding API is the largest and oldest contract in the project (46 operations, about 8,200 lines), and it is **readable but not buildable as published**. It meets the form rules well: every operation has an id, a tag, roles and RFC 9457 errors. It leaves open most of what a builder or tester needs: which error comes when, what a bulk replace does to omitted items, which fields the client may send, the limits. To build it at all, the factory had to take 51 decisions. One of them (D36) lists every place where the decided behaviour now differs from the published contract, and that list runs to more than 60 items. Every one of the 9 remaining API failures traces back to a place where the specification is silent, contradicts itself or contradicts a story. Six of them are also build mistakes against a decision, but the decision was only needed because the spec said nothing. Compared with the other Simpl APIs, Onboarding follows the same guidelines and still looks different on errors, paging and security. The guidelines allow that, because they offer several forms for problem types and say nothing about paging.

## 2. The specification itself

| Measure | Value |
|---|---|
| Files | `onboarding-v1.yaml` (42 operations, management and applicant), `onboarding-tier1-v2.yaml` (3 operations, applicant entry), `applicationinfo-v1.yaml` (1 operation) |
| Versions | 1.7.2, 2.2.2, 1.0.0; major in the path (`/v1`, `/tier1/v2`) |
| Step 21b review | 25 findings: 1 blocker, 13 major, 11 minor; rule verdicts 108 met, 47 partly, 27 not met |
| Strings with a maximum length | 34 of 96 (v1), 27 of 68 (tier1) |
| Operations with an id in the path but no 404 | 13 |
| Operations stories name that do not exist | 30 (old kebab-case paths such as `/onboarding-request/{id}/approve`) |
| Operations no story covers | 6 (3 plumbing, 3 with a missing story) |
| Decided behaviour that differs from the contract (D36) | more than 60 places: new status codes on almost every operation, 4 changed codes, about 17 stricter checks, 4 role changes, 2 operations not built, 4 reinterpretations |

### What is good

- One error format everywhere: `application/problem+json` with a `urn:problem-type:simpl:` type.
- Roles per operation in `x-simpl-roles`. Only Onboarding and the Catalogue tier 1 gateway do this. It made the access tests straightforward.
- lowerCamelCase paths and properties, as API-06 and API-13 ask; operationIds unique; request bodies marked required.

### Where it leaves the builder alone

These are the gaps that cost the most decisions. Each is in the 21b review; the decision that closed it is in brackets.

1. **Error behaviour is undefined.** Thirteen id operations declare no 404. No operation declares 406, 413 or 415. Many 400s say only "Bad request". No order of checks is given, so two correct builds can answer the same bad call differently (D5, D36).
2. **Request bodies are the full resource.** Request schemas are `allOf` of the response representation, so they accept ids, timestamps and other fields the server owns. The v1 `OnboardingApplicant` even carries a `password`. The create body requires neither the participant type nor the template, and it does not say which of the two binds (P-001, the only blocker; D14, D31, D33).
3. **Limits are missing or wrong.** There is no `maxItems` anywhere. `expirationTimeframe` has `minimum: 0`, while the stories and D12 need at least 1. The page size has no maximum (D12, D16).
4. **Semantics stop at the summary.** `PUT .../validationRules` is summarised as "Replaces the validation rules" but described only as create-or-update. What happens to rules left out is not said (R-001, see section 5).
5. **Copy errors.** `fetchEidasAttributes` answers 404 with the `Forbidden` response. A Problem example uses `urn:problem-type:exampleOrganization:exampleProblem`. Several examples break their own schema (P-021).
6. **Things the guidelines require but the files do not state:** a correlation id (MSV-09, API-75 `traceparent`) and health endpoints (MACH-08) (D30).

## 3. Internal consistency (the three Onboarding files)

| Aspect | v1 (management) | tier1 v2 (applicant entry) | Consistent? |
|---|---|---|---|
| Shared schema names | 62 schemas | 24 schemas, 20 with the same name | 4 of the 20 differ: `OnboardingRequest` and `OnboardingRequestResponse` point to `OnboardingApplicant` (username, first and last name, e-mail, **password**) in v1 and `Applicant` (first and last name, e-mail) in tier1; `DocumentType` has a default only in v1 |
| Shared definitions | none: each file defines its own copies, no shared or CDM file is referenced (API-02 not met) | same | No |
| Security schemes | mtls, mtlsWithEphemeralProof, oauth2AuthCode, oauth2ClientCredentials; the root lists all, every operation overrides | oauth2AuthCode, oauth2ClientCredentials | Partly; dead root security in all three (P-007) |
| PATCH style | three PATCH operations in three styles: a partial object, a query parameter, a patch on a collection | n/a | No (P-015) |
| Collections | paged requests and mime types (Spring page with `totalElements`, `totalPages`, `empty`), but 8 bare arrays elsewhere | bare | No (P-003) |
| Problem types | `simpl:badRequest`, `simpl:badRequest:<subtype>` (5 subtypes), `simpl:conflict`, `simpl:notFound`, `simpl:mimeTypeNotSupported` | `simpl:badRequest`, `simpl:conflict`, `simpl:gatewayTimeout` | Mostly, but two levels mixed |
| Path parameter names | `onboardingRequestId`, `onboardingProcedureTemplateId` and so on, prefixed even when a path has one id (API-52) | n/a | Consistent with itself, not with the guideline |
| Status collection | `/onboardingStatus` (singular) | n/a | No, every other collection is plural |

The duplicated, slightly different request model across v1 and tier1 is the clearest internal problem. A client reads an `OnboardingRequest` from two APIs of the same component and gets two different applicant shapes, one of them with a password field.

## 4. Consistency with the other Simpl APIs

Compared with the 13 other OpenAPI files in this project (Vocabulary Manager, Schema Manager, Contract Management x3, Catalogue x8; ITB test copies left out).

| Aspect | Onboarding | The others | Guideline |
|---|---|---|---|
| Problem type form | `simpl:<type>` and `simpl:<type>:<subtype>` (`simpl:badRequest:invalidReference`) | `simpl:<type>` (Contract, Schema), `simpl:<api>:<type>` (Catalogue `simpl:catalogue:invalidInput`), **`belgif:*`** (Vocabulary Manager uses `urn:problem-type:belgif:input-validation:invalidInput`), `iana:notFound` (Schema Manager) | API-46 allows three forms, so all Simpl variants are "compliant"; `belgif:` and `iana:` are not. No shared list of types exists |
| Problem type names | `badRequest`, `notFound`, `conflict` | for the same meaning: `badRequest`, `validationError`, `invalidInput`, `argumentTypeMismatch`; `notFound`, `resourceNotFound`, `schemaNotFound`, `transferProcessNotFound` | Not regulated |
| Paging parameters | `page`, `size`, `sort` | `page`, `pageSize`, `sort` (Vocabulary, Schema, Catalogue); `limit`, `offset` (Catalogue common) | **None in the Simpl guidelines** (only Belgif BLG-col-paging in the engine rules) |
| Page response | Spring page: `content`, `page.totalElements`, `totalPages`, `empty` | `total`, `totalPages`, `next` links (Vocabulary, Schema, Catalogue) | None in the Simpl guidelines |
| Security scheme names | `oauth2AuthCode`, `oauth2ClientCredentials`, `mtls` | `OAuth2Auth`, `bearerAuth`, `ApiKeyAuth`, `jwt` | API-40 only asks that schemes are defined |
| Roles in the contract | `x-simpl-roles` on every operation | only the Catalogue tier 1 gateway; others name no roles | Not in the guidelines |
| 406 and 415 | not declared | declared on most operations by Schema Manager, Vocabulary Manager, Contract Management | API-37 and API-38 (SHOULD) |
| Path segment case | lowerCamelCase | Vocabulary Manager and parts of the Catalogue use kebab-case | API-06 says lowerCamelCase |
| License and contact | EUPL 1.2, contact present | same, except the upstream XFSC Catalogue files (Apache 2.0, no contact) | API-42, API-43 |
| Servers | `https://localhost:8084/v1` | dev hostnames (`*.dev.simpl-europe.eu`), localhost, or `{baseUrl}` | Not regulated |

**What this means.** A client that calls several Simpl components cannot handle errors or paging in one way. It needs a separate mapping per component. The cause is in the guidelines, not only in Onboarding:
- API-46 permits three problem-type forms, and there is no shared catalogue of types.
- Paging is not covered at all.
- Roles in the contract are not required.

Onboarding is neither the worst nor the best case. Its paging is the Spring shape (`size`, `totalElements`, `empty`), which no other component uses.

**Not checked here:** whether the deployed onboarding-be at 6b7b9d1 behaves like its own OpenAPI, and whether Onboarding's calls to the Identity Provider, Users and Roles and the Security Attributes Provider match those components' contracts. The build stubbed them (decision E6), so the run says nothing about those interfaces. That is the next check worth doing.

## 5. The reasons for failure

After the test fixes, 9 API scenarios fail. For each one: what the spec says, what filled the gap, and who got it wrong.

| Scenario | What the spec says | What filled the gap | Failure | Root cause |
|---|---|---|---|---|
| `03:211`, `03:251` bulk PUT of validation rules leaves rules out | Summary: "**Replaces** the validation rules". Description: a rule without id is created, with id is updated; nothing about omitted rules | No decision; SIMPL-24263/AC2 implies replacement; the build chose to keep omitted rules (BUILD-LOG G2) | Build keeps rules the test expects deleted | **Spec contradicts itself** (summary against description). Step 45 raised it (R-001) |
| `01:339` template with an unknown identity attribute code | No validation of identity attribute codes on POST `/onboardingProcedureTemplates`; the problem type `badRequest:invalidIdentityAttribute` exists, but only on the PUT of identity attributes | D5 step 6: an unknown id inside a body is 400 | Build answers 201 | **Spec silent; build bug against the decision** |
| `06:69` upload with `mimeType` sent as a string | `UploadDocumentRequest` is `allOf` the full `Document`, so `mimeType` is an allowed (object) field in the upload body | D11 says the mime type comes from the template; D31 says server-owned fields are ignored; D5 step 6 says a body that fails the schema is 400 | Build ignores the field and answers 200 | **Spec lets a server-owned field into the request (P-004); two decisions then overlap** and the build applied D31 where the test applied D5 |
| `12:55`, `12:56`, `12:59` reading eIDAS attributes too early or on a non-eIDAS document | "400 Bad request, invalid input data", no problem type | D5 step 9 names `preconditionNotMet` for the non-eIDAS case; no decision covers "before any fetch" | Build answers `invalidInput`, test expects `preconditionNotMet` | **Spec gives the status but not the type**; decided problem types do not exist in the spec at all (see below) |
| `14:9`, `14:100` trace id in the business log | Nothing (P-011) | D30, after the guideline API-75 `traceparent` | Business log lines have no trace id | **Spec silent on a guideline MUST; build bug against the decision** |

Three patterns behind all nine:

1. **Silence that forces a decision.** 7 of 9 fail on behaviour the spec does not state. The build and the tests each read the decision, and the build missed it or read it more loosely.
2. **The spec contradicting itself.** 2 of 9: summary against description.
3. **The decisions invent a vocabulary the spec does not have.** D4 and D36 make every error `urn:problem-type:simpl:onboarding:<type>` with names like `invalidInput`, `resourceNotFound`, `preconditionNotMet` and `invalidState`. The published spec uses `simpl:badRequest:<subtype>`, `simpl:notFound` and `simpl:conflict`. The decision was sensible: it follows API-46's `<api>` form and gives each case its own type. But it is a new contract, and the 3 eIDAS failures sit exactly on a type that neither the spec nor the decisions fixed.

The fuzzing findings (46, no server errors) follow the same line. 35 are status codes the decisions added that the OpenAPI does not list (400, 404, 409, 415). 8 are limits the decisions or the build enforce that the schema does not state, such as `minimum: 0` against "at least 1". 3 are a small build bug in the `Allow` header. **None points to a crash. All of them point to a contract that describes less than the component must do.**

## 6. What would fix it, and who owns it

| Fix | Owner | Effect |
|---|---|---|
| Publish the D36 list as an OpenAPI update: declared 400, 404, 406, 409, 413, 415 per operation, `readOnly` server fields, separate request schemas, `maxItems`, `maxLength`, `minimum: 1` | Onboarding spec owner | Removes 43 of 46 fuzz findings and most decisions for the next run |
| Say what a bulk PUT does to omitted rules | Onboarding spec owner (R-001) | 2 failures |
| Give each 400 and 409 case a named problem type, in the spec | Onboarding spec owner (R-002, D4) | 3 failures, and clients can tell the cases apart |
| One request model across v1 and tier1, no password in a representation | Onboarding spec owner | Internal consistency, security |
| A shared catalogue of problem types and one form instead of three (API-46) | API guideline owners | Cross-component consistency |
| A paging rule: parameter names and the page envelope | API guideline owners | Cross-component consistency |
| Roles in the contract (`x-simpl-roles`) as a rule | API guideline owners | Testable access control everywhere |
| Fix the 6 build bugs | Next factory run (run 2) | 6 failures |

## 7. Generic or specific

| Finding | Generic | Specific |
|---|---|---|
| Contract describes form, not behaviour (errors, limits, omitted items) | yes: Vocabulary Manager needed 221 decisions for the same reason | |
| Request schemas reuse the response model, so server fields are writable | likely; seen in Onboarding, not yet checked elsewhere | |
| Problem types differ in form and name per component | yes, allowed by API-46 | |
| No paging rule, so each component pages its own way | yes | |
| The same resource defined twice in one component with differences | | Onboarding (v1 against tier1) |
| A password field in a representation | | Onboarding |
| Summary and description of one operation disagree | pattern | the bulk PUT |
