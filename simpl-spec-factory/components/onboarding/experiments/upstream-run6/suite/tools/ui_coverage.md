## UI scenarios (step 60)

`./run.sh ui` runs every `@ui` scenario that is not `@manual` or `@wip` in Chromium (Playwright for Python),
with a new browser context for every session and no stored state. Results: `reports/ui.json`; screenshots
of failed steps: `reports/ui-screens/`. How the steps find elements and wait: README.md, "UI steps".

### How the generic scenarios are read

- The step `the UI shows` runs the case of the scenario's AC tag (`lib/onbtest/ui_cases_templates.py`,
  `lib/onbtest/ui_cases_requests.py`). The case follows the actor the criterion names. Where the user of the
  generic `Given` line differs (the generator guessed it from words in the criterion), the criterion wins:
  SIMPL-13257/AC1 and AC2, SIMPL-4650/AC1, AC2 and AC5, SIMPL-4690/AC5, SIMPL-4699/AC2 and AC3, SIMPL-264/AC2,
  SIMPL-266/AC2, SIMPL-259 and SIMPL-260 run as an applicant; SIMPL-18329/AC1 and SIMPL-5698/AC5 run as an
  applicant; SIMPL-8228/AC6 and AC7 run as notary1 (the criterion says NOTARY; the line says other1).
- Applicant criteria run as a throw-away applicant of the onboarding realm, so landing pages and lists see
  only the scenario's requests. eIDAS criteria run as eidas1 (the only account with idp=eidas).
- Readings taken from the decisions (the scenario keeps its text and tags):
  - D35: the name or role of the approving or rejecting user is not shown; SIMPL-264/AC3, SIMPL-4637/AC1,
    SIMPL-4697/AC5 and SIMPL-4699/AC3 check the cause and the timestamps only.
  - D67 (build: after login the request list): applied where the scenario carries the decision reading
    (SIMPL-22684/AC5, AC6, SIMPL-23302/AC1). SIMPL-21608/AC3, SIMPL-21608/AC4 and SIMPL-23304/AC3 carry no
    reading and are checked as written; see the failures below.
  - D78: "button not displayed" and "button disabled" are both accepted for SIMPL-17945/AC3 (the user cannot
    download); SIMPL-22408/AC5 and SIMPL-5594/AC3 ask for "not displayed" and get exactly that check.
    SIMPL-17750/AC2 (disabled once installed) is checked as written although D78 keeps the button enabled.
  - D75: SIMPL-4649/AC4 looks for the badge 'Additional documents requested'.
  - SIMPL-273/AC2 (no requests at all): the store is shared and may not be reset, so the list is filtered to
    an organisation that does not exist.
  - SIMPL-24286/AC1 (no template for any type): the UI's own call for the templates is answered with an empty
    list in the browser; deleting every template would delete every request in the shared store.
  - SIMPL-22684/AC4: the test realm has the terms and conditions on, with Keycloak's default text. The case
    checks that the registration form shows them and refuses to register without the tick; the customised
    termsText and acceptTerms labels of the precondition are not checked.
  - Credential ids in the IdP stubs: the contract describes credentialId as a base58btc sha384 digest
    (48 bytes) with maxLength 64, and its own example is not 48 bytes. The stubs use a 48-byte digest with
    one leading zero byte, which encodes to exactly 64 characters, so it meets both.
  - SIMPL-8226/AC2 ("SUCCESS or FAULT"): read as SUCCESS or REJECTED, as REG-008 does; a FAULT execution is
    the one Retry Failed Rules re-runs (D7, D8).
  - SIMPL-5698/AC1: the template's documents must show once the participant type is chosen, on the creation
    form or, as D9 and D14 make creation a separate step, on the new request's page.

### @manual UI scenarios

| Scenario | Why it is not automated |
|---|---|
| SIMPL-246/AC1, SIMPL-255/AC1, SIMPL-22684/AC2 (external identity provider part) | D66 amended: the test realm has no external identity provider, as upstream. |
| SIMPL-20250/AC9, SIMPL-20516/AC5 | They check the deployment documentation of the UI, not the UI. The test step may not read the build. |
| SIMPL-8500/AC10 | D8 drops the maximum depth of composite rules ("no max 10 or depth 3"), so there is no configured maximum to reach. Question: retire the criterion, or name the maximum? |

### UI failures: differences between the build and the specs or decisions

Each scenario is kept as written. None of these is a test-writer bug; screenshots are in `reports/ui-screens/`.

| Scenario | What the build does | Against |
|---|---|---|
| SIMPL-21608/AC3 | After an eIDAS first login the UI shows the request list, not the creation form. | criterion (D67 explains the build) |
| SIMPL-21608/AC4 | After an eIDAS login with an open request the UI shows the request list, not the request. | criterion (D67) |
| SIMPL-23304/AC3 | The legacy route `/onboarding/application/request` opens the creation form although the applicant has a request. | criterion (D67) |
| SIMPL-17750/AC2 | The Download Credentials button stays enabled after the credential is installed. | criterion (D78 keeps it enabled) |
| SIMPL-24286/AC3 | The creation call sends the template id and also the participant type id; the criterion says "instead of". | criterion; D14 lets the API accept either, but does not settle what the UI sends |
| SIMPL-4746/AC5, SIMPL-4747/AC7 | The participant type tab of the procedures page shows only "Documents: N", not the documents with description and MIME type. | criterion |
| SIMPL-8500/AC4 | Child rules of a composite rule are always open forms; there is no edit icon and no rule menu on the side. | criterion; no decision |
| SIMPL-8228/AC7 | Approving with an attribute that the catalogue marks disabled shows only the plain confirmation, with no "no longer valid for this data space" warning. | criterion; no decision |
| REG-006, accessibility "approved request with credentials" | axe rule label-content-name-mismatch (WCAG 2.5.3, level A): the "Delete file" button of a document is named "Delete the file of Statutes", which does not contain its visible text. | NFR-10 |

### Accessibility (NFR-10)

`features/ui/ui_accessibility.feature` (`@a11y`) runs axe-core with the tags wcag2a, wcag2aa, wcag21a and
wcag21aa on eight main pages; REG-006 and REG-007 cover the applicant detail, the NOTARY list and detail, the
template detail and the rules tab. A violation fails the scenario and lists the rule, impact and elements.
Result: one violation, on the applicant request page with documents (REG-006 and the approved request page):
label-content-name-mismatch, serious, one element. All other checked pages report no violations.
