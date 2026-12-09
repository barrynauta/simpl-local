## UI scenarios (step 60)

`./run.sh ui` runs every `@ui` scenario with Playwright for Python (Chromium) and writes behave JSON to `reports/ui.json`. Each scenario opens a new browser context: no stored session is loaded or saved. Run of 4 Dec 2026 against the build (UI_URL http://localhost:4633, EIDAS_OFF_UI_URL http://localhost:4634):

- UI scenario runs (outline rows counted one by one, 8 accessibility checks included): 249
- Passed: 222. Failed: 17 (all differences between the build and the specs, listed below). Skipped: 10 (`@manual` 2, `@wip` 3, Keycloak admin unavailable 5).

### How elements are found

By the visible texts, labels and column names of the criteria and decisions, through generic HTML and WAI-ARIA semantics (button, labelled field, table header, dialog, tab, menu item). No test ids, CSS classes or accessible names are taken from the build. Routes are used only where a decision or criterion names them: `/` (D66) and the applicant routes `/onboarding/application/...` (D2, D67, SIMPL-22676, SIMPL-23304). The administration pages are reached as a user reaches them: start page, Keycloak login, the navigation entry named after the glossary term ('onboarding requests', 'onboarding procedure templates'), the list filter and the participant type tabs of D33.

Tolerances, and why they are not leaks:
- 'Organisation' and 'Organization' count as the same word (the criteria use both).
- A required-field asterisk after a label is ignored.
- A status value that starts with the label passes. D75 puts the 'Additional documents requested' badge next to the status.
- A button whose words are all words of the scenario's label (at least two) is accepted. The criteria describe 'request additional documents' as an action without fixing a label; the build says 'Request document'.
- A list entry that contains the label passes. 'Presence check' matches 'Presence check rule'.
- A button or field may sit on another tab of the same request page; the steps look through the tabs.
- Dates: no decision fixes the format, so any common form of the same day passes (the browser runs in UTC).
- The API has no expiry instant. The expected day is the last status change plus the template timeframe (D12).

### Changes made to scenarios in step 60

- `ui_applicant_access.feature`, 'After an eIDAS login a user without a request lands on the creation form': added `Given a fresh onboarding procedure template "T" for "CONSUMER"`. The scenario relied on a template left by another scenario (SIMPL-24286/AC1 hides the form when none exists). The criterion and decision tags are unchanged.
- `ui_governance_access.feature`: the examples tables of the two 'refused' outlines are split so that one row each can carry `@manual`. The tags are unchanged.
- New `ui_accessibility.feature` (`@ui @a11y @NFR-10`): 8 axe checks.

### `@manual` scenarios

| Scenario | Why it cannot be automated | Question for the owner |
|---|---|---|
| ui_governance_access: 'A user without the T2IAA_M role is refused the onboarding procedure template pages', row notary1 | notary1 has no link to the template pages, and no decision names their route | Q-UI-1: which routes do the request management and template management pages have (D27 names the pages, not their paths)? |
| ui_governance_access: 'A user without the NOTARY role is refused the request management dashboard', row manager1 | manager1 has no link to the request pages, and no decision names their route | Q-UI-1 |

Still `@wip` from step 40 (not UI-automatable): terms and conditions on the Keycloak registration page (a realm setting, D3), and the two deployment documentation checks (D68).

Skipped at run time: 5 applicant landing scenarios that need a new user with the APPLICANT role (`a new user "..." with the role "APPLICANT"`). The Keycloak admin API refuses the default credentials (KEYCLOAK_ADMIN_USER and KEYCLOAK_ADMIN_PASSWORD). Set those variables to run them. A new user without a role is now made through the public Keycloak registration page of D3. Such accounts stay in the realm.

### Failures: differences between the build and the specs (scenarios kept as they are)

| Scenario | What the build does | Spec or decision |
|---|---|---|
| ui_accessibility: template page | axe critical `aria-valid-attr-value` on the Documents tab of the template (`#tpl-CONSUMER-tab-documents`, an aria-controls or aria-labelledby value that points to no element) | NFR-10 (WCAG 2.1 AA) |
| ui_applicant_create: 'A failure loading the templates halts the creation' | shows the error, but still shows the Submit button | D14, D21 (no form when the templates cannot be read) |
| ui_applicant_documents_comments: 'While the request is in review the applicant is told the upload comes after the review' | no text 'only after the review has completed'; the badge is shown instead | SIMPL-13257/AC1, D10 |
| ui_applicant_documents_comments: 'An in progress request offers a plain text comment box and a submit button' | 'Add comment' is disabled while the box is empty | SIMPL-4690/AC2. Possibly intended; question Q-UI-2: may the submit button stay disabled until text is typed? |
| ui_applicant_eidas_delete: 'A session not logged in with eIDAS sees the note and cannot fetch' | shows the note, but never calls getUserSessionData (it decides from the token) | SIMPL-20243/AC5 names the call |
| ui_governance_request_detail: 'Retry Failed Rules sends a request with FAULT executions back to evaluation' | after the click the detail page shows only 'Loading...' for more than 20 s while the rules run | SIMPL-8226/AC1 (status Evaluating, rule shown running) |
| ui_governance_rules: content check form has its fields; endpoint refused (3 rows); composite whose content check child has no description | the field is labelled 'Validation service URL', not 'Validation endpoint', so the D22 checks of the endpoint could not run | SIMPL-7923/AC6, D22 |
| ui_governance_rules: 'Editing a child rule highlights it in the rule menu' | the child opens for editing, but no entry is marked as current (no aria-current or aria-selected), so the highlight is not exposed | SIMPL-8500/AC4 |
| ui_governance_templates: 'A document template used by a rule cannot be deleted' | the trash icon removes the form, Save Changes answers 200, the document stays and no message is shown | SIMPL-18911/AC1 |
| ui_governance_templates: 'The eIDAS document form is prefilled' | the read-only Document Type shows 'eIDAS' | D24 (UI label 'eIDAS document') |
| ui_governance_templates: 'Selected attributes are added and saved on the template' | the PUT succeeds (the API lists the attribute), but the read-only view then says 'No identity attributes are linked to this template' | SIMPL-8227/AC4 |
| ui_governance_templates: 'The documents and rules tabs warn ...' (2 rows) | the template's Edit page has no Documents or Rules tab. The warning appears only in the per-tab edit modes ('Edit Documents', 'Edit Rules') | SIMPL-18234/AC5 |

Test-writer bugs found and fixed during the runs (32 failures in the first run, 17 in the last): a status match that broke on the D75 badge; a list filter that kept the previous filter; buttons and fields on another tab of the request page; 'unavailable' missing from the error-text match; the expiry day without an API instant; the old document name matched in its description; the first instead of the newest document form; the nesting check closing its own menu; the eIDAS catalogue name 'CurrentFamilyName' for 'FamilyName' (`domain.eidas_attribute`); a missing template precondition.

Composite depth (D8, SR-36): the build refuses a composite rule as a child of a second-level composite. The scenario passes because two composite levels are accepted and no deeper composite can receive a child.

### Accessibility (rule NFR-10, axe-core, tags wcag2a, wcag2aa, wcag21a, wcag21aa)

| Page | Result |
|---|---|
| Public start page | no violations |
| Applicant request creation page | no violations |
| Applicant request list | no violations |
| Applicant request detail page | no violations |
| NOTARY request list | no violations |
| NOTARY request detail page | no violations |
| Onboarding procedure template page (T2IAA_M) | 1 critical violation: aria-valid-attr-value (1 node) |
| Access denied page | no violations |
