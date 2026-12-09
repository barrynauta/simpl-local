# Addendum to the build (run 4 fixes)

Verification: backend `mvn verify` (24 integration tests plus unit tests, Postgres via Testcontainers) and the UI
unit tests (81, vitest in node:24) pass. UI bugs were also reproduced against the running stack with Playwright.
The stack was not rebuilt, so none of the fixes has run in the stack itself.

| Id | Cause | Fix (files) | Verified |
|---|---|---|---|
| B1 | The update method never checked that the body held a supported field | `RequestService.update`: 400 when no field is set | RequestFlowIT (notary and applicant) |
| B2 | A JSON number or boolean was coerced to text, and a code with trailing spaces was trimmed before the length check | `Dtos.IdentityAttributeInput` strict string reader, `TemplateService.codes` no trim | TemplateApiIT; live: `{"code":123}` gave 204 before |
| B3 | The duplicate check skipped REJECTED requests | `RequestService.create`; DEVIATIONS.md (D15 row removed), TRACEABILITY.md, docs/api-notes.md | RequestFlowIT |
| B4 | The notary mail had no status line, the REJECTED mail no cause | `Mails.notaries` adds "New status: IN REVIEW." (label from the status table), `Mails.statusChanged` adds "Rejection cause: ..." | Code review only, no test reads the mail text |
| B5 | Dropped by the owner: upstream has no readiness group, the database stays out of readiness. Nothing changed; overall /health keeps the Spring Boot database indicator (not tested with the database down) | none | none |
| B6 | Document rows (name, description, type) and the rule editor inputs had a label without `for` | `template-detail.html`, `rule-editor.ts`: label `for` and input `id` pairs | axe on the live page found 9 nodes (details) and 4 (rules); fix not re-run on the stack |
| B7 | The token is read correctly (T2IAA_M is in `client-roles`, both realms). The failing path is /onboarding/administration, which needs NOTARY: manager1 got Access denied there | `administrationRootGuard` in `guards.ts`, `app.routes.ts`: a manager without NOTARY goes to the template pages | guards.spec; live: login from the start page already landed on the templates |
| B8 | The applicant block of the summary was shown for the notary only | `request-summary.ts` shows it in both modes | build only, no unit test |
| B9 | The notary page does not know the template document ids (templates are 403 for NOTARY), and a notary-requested slot carries its own id as template id, so it was not seen as requested | `domain.ts isRequestedByNotary`: template id equal to slot id means requested | domain.spec |
| B10 | The create call sent no template `description` and the backend required it (400 "The field description is required"), so nothing was saved | `TemplateService.applyScalars`: optional (as in the OpenAPI) | Reproduced live with Playwright (POST 400); TemplateApiIT |
| Q1 | Timeframe 0 was skipped by the expiry job | `Jobs.expire`; DEVIATIONS.md row removed; JobsIT renamed `zeroTimeframeExpiresAtTheNextRun` | JobsIT |
| Q2 | No role branch on delete | `RequestService.delete`: 403 without APPLICANT or NOTARY | RequestFlowIT |
| Q6b | The UI client had no `idp` mapper | `iaa/setup-extra.py` adds it to `frontend-cli` in both realms, idempotent | Not run against Keycloak (stack untouched); run stack.sh or the script after the rebuild |

Commit note: the Q2 change needed two commits (a staging slip in the first). Integration tests for B1, B2, B3, B10, Q1
and Q2 are in one commit.
