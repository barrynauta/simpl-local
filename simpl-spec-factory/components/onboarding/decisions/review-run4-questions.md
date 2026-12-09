# Run 4 spec questions, answered against upstream (9 Dec 2026)

The 15 questions of runs/run4/report/REPORT.md section 7, answered with Barry's rules of 8 Dec 2026: spec first, upstream closes the gaps, no new features; the most recent source wins; where upstream itself lacks something, it is escalated, not built. Journal O52.

Upstream read: onboarding-be (catalogue tree, governance/participant-management/onboarding), tier-1-gateway v3.0.5 `routes-authority.yml`, security-attributes-provider-be OpenAPI tier 1 v2.

| Q | Topic | Upstream | Answer | Change |
|---|---|---|---|---|
| 1 | Timeframe 0 | `RejectStaleOnboardingRequestsTask`: lastStatusUpdate + timeframe isBefore now; `Timeframe` @Min(0) | 0 = expires at the next job run | D12 amended; build drops "0 = never" |
| 2 | Roles under E2 | Route table 3.0.5: GET /onboardingStatus APPLICANT, NOTARY; PATCH T2IAA_M; no route for DELETE /onboardingRequests/{id} (authenticated only); backend `deleteOnboardingRequest` else 403 | The route table wins; backend 403 as upstream | D26 amended; route table published in specs/environment/iaa-slice/; **escalated** (see below) |
| 3 | SAP contract | `IdentityAttributeAdapterImpl` GET /tier1/v2/identityAttributes; `AbstractApproveHandler` PUT /tier1/v2/participants/{id}/identityAttributes | Use those two operations | specs/consumed-api/securityattributesprovider/ |
| 4 | PUT semantics | `MimeTypeServiceImpl.updateBy` maps the whole DTO | PUT replaces | CORRECTIONS.md |
| 5 | E-mail format | `.tlf` plain-text templates through Apprise, no escaping | Plain text, no HTML part | D20 amended; escape scenario dropped |
| 6 | eIDAS in test | Realm `onboarding-realm.json`: `idp` mapper on the UI client `frontend-cli`; `"identityProviders": []` | 6b: mapper on the UI client too. 6a: **owner choice** | build iaa/setup-extra.py; 6a open |
| 7 | Readiness | `application.yml`: probes enabled, no readiness group (Spring default) | Database in overall health, not readiness | D30 amended; build bug B5 falls away |
| 8 | identityAttributes on create | `CreateOnboardingTemplateArgs` @NotNull list, no size rule | Required, empty list valid | D17 amended; CORRECTIONS.md; test bug T1 |
| 9 | Error codes in the contract | | Add them (with Q12) | CORRECTIONS.md; fuzz-known.yaml rewritten |
| 10 | credentialId before APPROVED | `updateOnboardingRequest`: no status check | Any status | D18 amended |
| 11 | evaluateFaultRules state | `transitionForbidden()` = 400 | 400 | D7, D5 amended |
| 12 | Unknown template; template in use | GET 204 (`OnboardingTemplateController`); 422 (SIMPL-24176) | 204 and 422 | D5, D21 amended |
| 13 | Term for EVALUATING to IN_PROGRESS | `MailMapper` uses the status label | The status label in UI and mails | D7 amended |
| 14 | Backend API on host ports | No upstream demo compose found; slice README says the backend port must not be published (threat S1) | **Escalated** | none yet |
| 15 | Logging | 15a: `ParticipantAdapterImpl` log.warn on a failed IdP call. 15b: `BusinessLogger` only for state changes, creation, deletion, purge | 15a: build logs a warning with the trace id. 15b: **escalated** | build (15a) |

## For Barry

Escalations (upstream lacks it or it is a security weakness; not built):

1. **Q2.** tier-1-gateway 3.0.5 has no route for DELETE /onboardingRequests/{id}, so any authenticated user reaches the backend; only the backend's own role branch refuses it. Upstream added the route after 3.1.0. The same table refuses T2IAA_M on GET /onboardingStatus, which D26 and the stories grant.
2. **Q14.** The build profile publishes backend ports (8397 management, 8394 eIDAS-off API) while the backend accepts unsigned tokens (E2, as upstream). Anyone who reaches those ports can forge a token. The slice README already forbids publishing the backend port.
3. **Q15b.** Upstream writes no business log for template and rule changes (threat T4, SIMPL-32181).

Owner choice:

4. **Q6a.** The eIDAS link on the login page needs an eIDAS identity provider in the test realm. Upstream's realm has none. Options: add a stub eIDAS OIDC provider to the slice (beyond upstream), or mark the three link scenarios @manual. Recommendation: @manual, as upstream. **Answered 9 Dec 2026 (O53): manual.**
