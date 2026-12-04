# Deviations and assumptions

Nobody could answer questions during the build, so every open point was decided here and written down.
"Deviation" means the build does something other than a decision or the contract says. "Assumption" means
the sources leave the point open.

## Backend

| # | Kind | Topic | What the build does | Why |
|---|---|---|---|---|
| B1 | Deviation | D72 Keycloak rights | The `onboarding-be` service account has realm-management `view-users`, `query-users`, `manage-users` and `view-realm`, and the client has the `kc-admin-api` default scope. Fine-grained permissions limited to the group `applicants` are not configured; users are still put in that group. | Keycloak 26.8 refuses admin API calls without the admin scope, and fine-grained permissions v2 need extra realm setup that the realm import does not cover. The rights are wider than D72 asks; listed in SECURITY-SCAN.md as a residual risk. |
| B2 | Assumption | D69 trust list | The trust list is a PEM file of trusted CA certificates (`ONBOARDING_EIDAS_TRUST_LIST`), not an ETSI TSL XML. | The stack has no TSL publisher; DSS takes either. |
| B3 | Addition | eIDAS document response | Documents carry `eidasSignatureVerified` (boolean, only on eIDAS slots). | The UI and the notary need to see that the signature was checked (D69). The field is additive; no client breaks. |
| B4 | Assumption | D54 order | The request lookup (404) comes before the check of the slot id in the body (400). | D5 puts resource lookup before business checks. |
| B5 | Assumption | Application instructions | A request shows the instructions of its template as they are now, not a copy from creation time. | D21 does not snapshot instructions; a fix to the text then reaches open requests. |
| B6 | Assumption | Approval with an unknown attribute code | 400 preconditionNotMet before any external call. | D17 and D73 check codes against SAP; an unknown code cannot be assigned. |
| B7 | Assumption | PATCH body | One PATCH may set the timeframe (NOTARY, open statuses) and `credentialId` (after approval) together; each part is checked against its own rule, and a body with neither answers 400. | The contract allows both properties in one schema. |
| B8 | Assumption | Comment author | The author is the caller's first and last name, or the username when the token has no name. | The contract has one `author` string; stories ask for the "username" but show names. |
| B9 | Assumption | MIME and template references | References accept `id` (and ignore read-only `value`, `label`); a reference by value alone answers 400. | D31: server-owned properties are ignored, not used to look up. |
| B10 | Assumption | eIDAS fetch while eIDAS is off | Fetching on an existing eIDAS slot is not blocked by the switch; the switch blocks eIDAS templates, rules and `/eidasAttributes`. | D68 speaks of templates and rules; a running request keeps working. |
| B11 | Addition | DSS policy | `dss-policy-jaxb` is on the classpath. | DSS 6.5 needs it to load its default validation policy. |
| B12 | Assumption | Refused URLs | A URL the HTTP firewall refuses answers 400 on a built operation, 404 when no built operation matches; a non-standard method such as `QUERY` on a known path answers 405. | Keeps every answer within the documented codes of the operation (found by Schemathesis). |
| B13 | Assumption | Huge page numbers | A page whose offset does not fit an int is answered as past the end: empty content, real totals. | D64; found by Schemathesis (was a 500). |
| B14 | Assumption | NUL in strings | Any string property with a NUL character answers 400. | PostgreSQL cannot store NUL in text (was a 500). |
| B15 | Not built | D76 load test | No load test and no 10,000-request seed script. | Out of the time box; Q1 and Q2 are not measured (QUALITY.md). |
| B16 | Not built | D19, D18 | No monetisation; no credential issuing (only `credentialId` storage). | Out of scope by decision. |
| B17 | Assumption | Database down at start | The store-down backend starts with Flyway off and Hibernate schema validation off (`SPRING_JPA_HIBERNATE_DDL_AUTO=none`). | Without it the application cannot start without a database, so D55 could not be shown. |

## UI conflicts (from the story analysis, C1 to C29)

| # | Resolution |
|---|---|
| C1 | `/` is the public page (D66); `/onboarding/application/info` redirects to it. |
| C2 | Canonical routes `/onboarding/application/onboarding-requests/{id}` (applicant) and `/onboarding/administration/{id}` (notary). The variants `application/onboarding-requests/{id}`, `onboarding/onboarding-requests/{id}` and `identity-provider/onboarding-requests/{id}` redirect. |
| C3 | D67 decides the landing. The empty-state text shows when the list is opened directly with no requests. |
| C4 | A user without a Simpl role counts as an applicant with no request and lands on the create form. A user with another role (other1) gets Access denied on applicant and admin pages. |
| C5 | both1 lands on the notary list; the navigation offers both areas. |
| C6 | `/onboarding/application/request` runs the D67 landing logic (0: create, 1: detail, more: list). |
| C7 | Create and submit stay separate (D9); no upload at creation. The type list comes from the templates, so the SIMPL-5698 message is not shown; if a template disappears in between, the API's 400 detail is shown. |
| C8 | After Submit the status is `Evaluating` or `In review`, depending on rules. |
| C9 | The notary list has a `Last update date` column next to `Status`, `Applicant email`, `Organisation name`, `Participant Type`, `Request Date`, and sorts on both dates. |
| C10 | The eIDAS rule form uses the story labels verbatim (`Applicable To`, `Natural Person`, `Legal Person`, `IS PRESENT`, `CONTAINS`, `Valid From`, `Valid To`, `Rule Name`, `Rule Description`, `Document`, `eIDAS Attribute`, `Condition`, `Value`, `enabled`, `Autoapprove`, `Required`). Read-only views use the glossary labels. |
| C11 | Menu item `eIDAS document`; once one exists the item reads `eIDAS Document`, is disabled, and shows `Only one eIDAS document is allowed for each onboarding procedure template`. Default name `eIDAS Document`. |
| C12 | Composite children can be Presence check, Content check or Composite in the UI. The API also accepts an eIDAS child. |
| C13 | Own texts where none is given: notary empty list `No onboarding requests are available.`, access denied body `You do not have the permissions to see this page.`, rules without documents `Rules cannot be created before the procedure has at least one document.`, upload-after-review and not-uploaded notes. |
| C14 | `Retry Failed Rules` shows only when the request is In review and at least one execution is FAULT. |
| C15 | The SIMPL-13256 example text is used verbatim, including `"Request review"`. |
| C16 | `Approve` and `Reject` are visible and disabled outside In review, like `Request Revision`. |
| C17 | With no identity attributes the Approve dialog explains that at least one is needed and its confirm button is disabled, because the API refuses (D17). |
| C18 | No separate dialog. Codes no longer in the catalogue make the API answer 400; the UI shows that error. |
| C19 | Units `Hours`, `Days`, `Years`. |
| C20 | The default is eIDAS on (E6); the second UI on 4634 runs with it off. |
| C21 | A simple MIME types page: list, create, edit, delete; description is required (contract). |
| C22 | The badge is inferred from a mandatory slot with no document template and no content. The notary sees a note next to such a slot, not a badge. |
| C23 | Comments follow D10: applicant in In progress, notary in In review. |
| C24 | Requested documents pick a MIME type from the managed list. |
| C25 | No UI for changing the expiration timeframe or entering a credential id. |
| C26 | No "remove file" control; a new upload replaces the content. |
| C27 | Both labels kept as quoted: `Organization contact email` on the form, `Organisation contact email` on detail pages. |
| C28 | No UI test for SIMPL-257. |
| C29 | D66: the portal button shows regardless of the eIDAS switch. |

## Other UI points

| # | Kind | What and why |
|---|---|---|
| U1 | Deviation | E7 names participant-fe-components. The build uses the same stack (PrimeVue unstyled, Tailwind) from npm, because that library is published only in the programme's repositories, which this build may not read (REUSE.md). |
| U2 | Assumption | The identity attribute picker is a text field with suggestions (codes used by templates). The contract gives the UI no catalogue endpoint; the API checks every code against SAP. |
| U3 | Assumption | A user without a role cannot list templates (D26 route table), so the create form offers the four participant types for that user; the API answers 400 when no template exists. |
| U4 | Assumption | Times are shown in UTC. |
