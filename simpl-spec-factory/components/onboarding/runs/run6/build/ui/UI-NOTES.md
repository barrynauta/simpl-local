# UI notes: assumptions, spec gaps, not built

## Assumptions

- Landing after login is the applicant's request list (D67); `/onboarding/application/request` redirects to the creation page, `additional-request` to the list.
- A request that is not the applicant's (404 or 403) shows "You do not have the permissions to see this page." (SIMPL-22676 AC5).
- Lists sort newest first by default, so new requests are on page 1.
- A document is a NOTARY-requested one when it has no `documentTemplate` id. The D75 badge "Additional documents requested" shows when such a mandatory document has no content.
- "Retry Failed Rules" shows only when the request is IN REVIEW and at least one rule execution is FAULT. After the 204 the page shows the status EVALUATING and the FAULT executions as IN PROGRESS at once, without waiting; Refresh reloads (REG-009).
- Access denied: role guards with `canMatch` and a fall-through route keep the URL (REG-010, REG-017).
- A document linked to a rule cannot be removed: the page says "The document cannot be deleted because it is linked to one or more validation rules." and keeps it (SIMPL-18911, REG-014). A server 422 detail is shown as well.
- The eIDAS document form is prefilled (name "eIDAS Document", description "eIDAS Document. Upload your eID identity", Mandatory off) with the read-only Document Type "eIDAS document" (D24, REG-015). The API needs a MIME type for it: the UI uses `application/json` when configured, else the first MIME type.
- The template `description` field (required by the API) has no input in the stories; the UI sends "Onboarding procedure for <participant type>".
- Identity attribute catalogue: SAP `GET /identityAttributes?enabled=true&unpaged=true` with the authority token. If it fails the picker accepts a code typed by hand.
- The creation call `POST /tier1/v2/onboardingRequests` sends only `{organization, contactEmail, onboardingProcedureTemplate: {id}}`; the participant type follows from the template (SIMPL-24286 AC3).
- After a template is created the UI goes back to the summary page on the tab of that participant type (`?participantType=<id>`), with a success message (SIMPL-4747 AC6). Each tab lists the documents with name, description, MIME type value (for example `application/pdf`), mandatory flag and type (SIMPL-4746 AC5, SIMPL-4747 AC7). When the API gives only a MIME id, the value is looked up in the MIME type list.
- Composite rule editing (SIMPL-8500 AC4 to AC9): child rules show first as read-only rows with an icon-only "Edit rule <name>" and "Remove rule <name>" button. The edit icon opens that child as a nested form; a side "Rule menu" lists every rule as a tree and marks the selected one (`aria-current="true"`, highlighted). A new rule or child opens at once and is selected. A closed child with errors says "This rule has errors"; any error at any level disables Save Changes. A composite rule needs at least two child rules (D8).
- Rule dates are entered as dates and sent as `yyyy-MM-ddT00:00:00Z`.
- The tooltip trigger next to "Organisation contact email" is named "More information on the contact email", so that a label lookup of the field finds only the input.
- keycloak-js stores only its transient login callback state (`kc-callback-*`) in localStorage during the redirect; tokens are never stored.
- CSP needs `style-src 'unsafe-inline'` (Angular and EUI component styles); `inlineCritical` is off so no inline event handler is emitted.

## Test notes

- Unit tests: class fields that copy an imported constant are written as getters. In the Vitest bundle of `ng test`, a class field initialised from a constant in a shared chunk read `undefined` when several spec files shared the chunk; the production build is not affected.

## Found against the stack (not UI issues)

- Resolved: through the gateway, some endpoints used to answer with two `Access-Control-Allow-Origin` values (the gateway and the backend both added CORS headers), so browsers refused them. The backend no longer adds CORS headers behind the gateway.

## Accessible names

- EUI gives `select[euiSelect]` a default `ariaLabel` of "Select an option" and `span[euiBadge]` a default of "badge". Both override the visible label. Every select now has `ariaLabel` equal to its visible label text, and every badge has `ariaLabel` equal to its text. A unit test in `a11y.spec.ts` checks that each select's accessible name equals its label.
- Every button or link with both an aria-label and visible text has an aria-label that starts with the visible text (axe `label-content-name-mismatch`), for example "Delete file" is named "Delete file of Statutes". Icon-only buttons carry only an aria-label. The unit axe audit enables that experimental rule.
- Lists of validation errors sit inside a `div role="alert"`, so the `ul` keeps its list role.
- Playwright and screen readers match labels by substring. So the tooltip button next to the contact email field is named "More information on the contact email", and the Comments section is not labelled by its heading, so that "Comment" names only the comment field.

## Not built

- Automatic CSR generation in the browser (the applicant uploads a CSR file or pastes it).
- A configurable maximum nesting level for composite rules (D8: no maximum depth, so Add child rule is always offered).
- Internationalisation: English only.
