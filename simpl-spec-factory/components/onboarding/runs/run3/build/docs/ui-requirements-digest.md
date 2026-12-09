# UI requirements digest: Onboarding (Vue 3)

Built from `build/input/` only: the 71 UI stories in `specs/stories/`, `decisions/decisions.json` (D1 to D77, E1 to E7), `decisions/glossary.md` and the decided OpenAPI in `specs/api/decided/onboarding-be/`. Decisions win over stories. Retired criteria (D74 field `retires`) are listed in section 4 and are not built.

Conventions in this file:

- `"..."` in a criterion quote means the exact text, character for character. Where a decision changes it, the **decided text** is given and marked.
- "Suggested" text is not quoted by any live criterion; the developer may choose it, but the suggestion keeps pages consistent and gives the tests a stable anchor.
- API operations are given as `METHOD path (operationId)`. Base paths: `/v1` (onboarding v1) and `/tier1/v2` (tier1 v2), port 8080 (E5).
- AC ids: ACn = n-th acceptance criterion of the story (top-level numbered item or Given block), counting from 1.

---

## 0. Global rules (apply to every page)

### 0.1 Authentication and roles

- Login is the Keycloak login of realm `simpl`, public client `onboarding-fe` (E1). Roles are read from the token claim `realm_access.roles`. Relevant roles: `APPLICANT`, `NOTARY`, `T2IAA_M`. Test users (E1): applicant1, applicant2 (APPLICANT); newuser1, newuser2 (no role); notary1 (NOTARY); manager1 (T2IAA_M); both1 (NOTARY and T2IAA_M); other1 (SD_PUBLISHER only); eidas1 (no role, token claim `authProvider = EIDAS`).
- Registration is the Keycloak registration page (username, first name, last name, e-mail, password). The UI builds **no** registration form, **no** greetings page, **no** password rules (D3).
- Every protected route, opened without a session, redirects to the Keycloak login page (SIMPL-259/AC1, SIMPL-260/AC1, SIMPL-271/AC1, SIMPL-272/AC1, SIMPL-23304/AC2).
- The token is refreshed before it expires. **After a successful create** the server may have just given the caller the APPLICANT role (D14); the UI must force a token refresh (for example `keycloak.updateToken(-1)`) before calling any APPLICANT operation, otherwise the next GET answers 403.
- The eIDAS login state of the session: token claim `authProvider` (`EIDAS`, `SIMPL_AUTH` or absent = SIMPL_AUTH, E1), or `GET /tier1/v2/user (getUserSessionData)` (SIMPL-20243/AC5). Value shown nowhere (glossary: "not shown").

### 0.2 Page access per role (D27, D14, D6)

| Area | Who may open it | Everyone else |
|---|---|---|
| Public start page `/` | everyone without a session | users with a session are sent to their landing route (0.3) |
| Applicant pages `/onboarding/application/...` | APPLICANT, and a user with **no** Simpl role (may create, D14) | NOTARY-only, T2IAA_M-only or other-role users see the 'Access denied' page |
| Request management pages (NOTARY) `/onboarding/administration...` | NOTARY | 'Access denied' page (SIMPL-271/AC3) |
| Template pages (T2IAA_M) `/onboarding/administration/management/onboarding-procedures...` | T2IAA_M | 'Access denied' page (SIMPL-255/AC3) |

A user with NOTARY and T2IAA_M reaches both admin areas (D27).

**'Access denied' page (D27, decided text):** heading text `Access denied`. Suggested body: `You do not have the permissions to access this page.` (covers SIMPL-271/AC3 "indicating that I do not have the necessary permissions" and SIMPL-22676/AC5 "a page stating that the user does not have the permissions to see the page"). The same page is shown when an APPLICANT opens the detail of a request that does not exist or is not theirs (API answers 404 for both, D6) and when any API call answers 403 accessDenied for page data.

### 0.3 Landing route after login (D67, D27, D2 as refined by D67)

Applied when the login started from the public start page (or `/`, or a legacy route). A deep link opened without a session returns to that deep link after login.

| Token roles | Landing |
|---|---|
| APPLICANT or no Simpl role, **0** requests | `/onboarding/application/create-onboarding-request` (creation form) |
| APPLICANT, exactly **1** request | `/onboarding/application/onboarding-requests/{onboardingRequestId}` (its detail) |
| APPLICANT, **more than 1** request | `/onboarding/application/onboarding-requests` (list) |
| NOTARY (with or without T2IAA_M) | `/onboarding/administration` (request list) (suggested for both-role users) |
| T2IAA_M only | `/onboarding/administration/management/onboarding-procedures` (SIMPL-246 note) |
| any other role only (for example SD_PUBLISHER) | 'Access denied' page |

How to count: `GET /v1/onboardingRequests (search)` with `size=2`, read `page.totalElements`. A user with **no Simpl role** cannot call search (403, roles APPLICANT and NOTARY only): treat as 0 requests and go to the creation form without calling it.

Live criteria behind this: SIMPL-21608/AC3, AC4; SIMPL-22684/AC5, AC6, AC7; SIMPL-23302/AC1; SIMPL-23304/AC3, AC4; SIMPL-260/AC3. SIMPL-22676/AC1 and AC2 stay live for the list page content (see 5, open point OP-1).

### 0.4 Fixed labels and value sets (decided)

| Value set | API values | UI label (decided) | Source |
|---|---|---|---|
| Request status | IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED | `In progress`, `Evaluating`, `In review`, `Approved`, `Rejected` | D28 ('accepted', 'new', 'pending', 'closed' are retired) |
| Participant type | CONSUMER, DATA_PROVIDER, INFRASTRUCTURE_PROVIDER, APPLICATION_PROVIDER | `Consumer`, `Data Provider`, `Infrastructure Provider`, `Application Provider` | D33 |
| Expiration time unit | HOUR, DAY, YEAR | `Hours`, `Days`, `Years` | D12, glossary |
| Document type | UPLOAD, EIDAS | `User Upload`, `eIDAS document` | D24 (EIDAS_REMOTE_FETCH retired) |
| Rule type | DOCUMENT_PRESENCE_CHECK, DOCUMENT_CONTENT_CHECK, COMPOSITE, EIDAS | `Presence check`, `Content check`, `Composite`, `eIDAS` | glossary (PRESENCE, CONTENT, PRESENCE CHECK, CONTENT CHECK retired) |
| Composite strategy | ALL, AT_LEAST_ONE | `All`, `At least one` | glossary |
| eIDAS person type | NATURAL_PERSON, LEGAL_PERSON | `Natural person`, `Legal person` | D24, glossary |
| eIDAS attribute condition | IS_PRESENT, CONTAINS | `Is present`, `Contains` | D24, glossary |

Use the status label everywhere a status is shown, including inside criteria that quote "in progress", "approved", "rejected", "accepted", "IN REVIEW" and so on.

### 0.5 Terms (glossary; retired synonyms must not be used in text we author)

Use: onboarding request, organisation name, organisation contact email, applicant email, request date, last update date, rejection cause, expiration timeframe, comment, document, eIDAS document, submit, request revision, onboarding procedure template, application instructions, document template, validation rule, required (rule), auto approval, validity interval, enabled (rule), rule execution, retry failed rules, identity attribute, eIDAS attribute, notary, participant type.

Do not use: application (for the request), organization name, company name, contact email, requester email, last change date, rejection reason, onboarding template, onboarding procedure (as a noun alone), onboarding instructions, mandatory (for rules), autoapprove, Valid From, validation interval, Applicable To, active (in prose), eIDAS identity attribute, Security Identity Attributes, ERROR (for FAULT), request a review (for revision), temporary reject.

Quoted strings from live criteria that contain a retired word are listed with the decided reading in section 5.

### 0.6 Dates and fields (D34, D35)

- 'Request date' = `creationTimestamp`.
- 'Last update date' = `lastStatusUpdateTimestamp` (also what 'Last change date' meant; the decided label is 'Last update date', see OP-6).
- `updateTimestamp` of the request is never shown in lists.
- 'Applicant email' = `applicant.email` (D34). 'Organisation contact email' = `contactEmail` (D34).
- Who approved, rejected or manages a request is **not shown** (D35): drop "name and role of the approving authority user" (SIMPL-264/AC3), "Dataspace Authority username that manages the onboarding request" (SIMPL-4637/AC1), "username" of the rejecter (SIMPL-4697/AC5, SIMPL-4699/AC3). The decision time is `lastStatusUpdateTimestamp`.
- Expiration date of an IN_PROGRESS request = `lastStatusUpdateTimestamp` + `expirationTimeframe` x unit (HOUR 3600 s, DAY 86400 s, YEAR 365 days) (D12).

### 0.7 Text rendering (D25, D77)

- Comments, application instructions, rejection cause and eIDAS attribute values are plain text: render as text (never `v-html`), keep newlines (`white-space: pre-wrap`).
- Comment author = `comment.author` = the commenter's username (preferred_username), not a display name (D77). Comments listed newest first.

### 0.8 Errors from the API (D4, D5)

Every 4xx/5xx is `application/problem+json` with `type, title, status, detail, instance`. Show `detail` to the user in an error message area (toast or inline alert) unless a page below names a specific text. Decided detail texts the user can see:

| When | Status | detail |
|---|---|---|
| Submit without all mandatory documents | 400 preconditionNotMet | `Missing mandatory documents` (D9) |
| Create with an organisation name the applicant already used | 409 duplicateResource | `It is not possible to create multiple onboarding requests with the same organisation name` (D15) |
| Write in a status that does not allow it | 409 invalidState | `Operation not permitted` (D10) |
| Fetch eIDAS data from a non-eIDAS session | 409 authenticationMethodNotAllowed | `Only users authenticated via eIDAS can upload this document` (D10) |
| Retry failed rules with no FAULT execution | 400 preconditionNotMet | `Validation rule executions in FAULT status not found` (D5) |
| Fetch eIDAS on a non-EIDAS document | 400 preconditionNotMet | `This operation is allowed only on a document of type eIDAS` (D5) |

Other codes to expect: 409 limitReached (more than 10 requests per applicant, 21st submit), 409 resourceInUse (rule, mime type or document template still used), 403 featureDisabled (eIDAS off), 413 payloadTooLarge (document above 10 MiB), 503 dependencyUnavailable, 504 dependencyTimeout.

### 0.9 Runtime configuration (D68)

The UI reads at container start (not at build time) `ONBOARDING_EIDAS_ENABLED` and the Keycloak URL, written to a runtime config file served with the UI (suggested `/config.json`: `{ "eidasEnabled": true, "keycloakUrl": "...", "keycloakRealm": "simpl", "keycloakClientId": "onboarding-fe", "apiBaseUrl": "..." }`). One image serves every environment; the eIDAS-off case runs a second UI from the same image (port `ui_eidas_off`). The deployment documentation names the property (SIMPL-20250/AC9, SIMPL-20516/AC5). Default: see OP-14.

### 0.10 Lists and paging (D16, D64)

Page size default 10, maximum 100. Page index 0-based. A page past the end returns an empty list with real totals. Sort parameter `sort=property,asc|desc`; default `creationTimestamp,ASC`. Filter parameters (query, exploded): `status` (one of the five values, exact), `email` (substring, ignores case, matches applicant.email), `organization` (substring, ignores case).

---

## 1. Route table

| Path | Who | What it shows | Redirects / notes | Criteria and decisions |
|---|---|---|---|---|
| `/` | visitor without session | Public start page: a title, a short text on onboarding, one button `Access the onboarding portal` that starts the Keycloak login (and from there registration) | With a session: redirect to the landing route (0.3) | D66; SIMPL-256/AC1; SIMPL-246/AC1; SIMPL-255/AC1; SIMPL-22684/AC1, AC2; SIMPL-23304/AC1 |
| `/onboarding/application/info` | visitor without session | Same public start page as `/` (the "public onboarding page" / "Onboarding home page" of the criteria) | Render the same component (no redirect needed); with a session: landing route | SIMPL-21608, SIMPL-22676/AC1, AC2, SIMPL-22684, SIMPL-23302, SIMPL-23304 (all name this path) |
| `/onboarding/application/create-onboarding-request` | APPLICANT or no Simpl role | Onboarding request creation form | Without session: Keycloak login. After create: `/onboarding/application/onboarding-requests/{id}` | SIMPL-31308/AC1 (path); SIMPL-21608/AC3, AC7; SIMPL-22684/AC5 to AC9; SIMPL-23302; SIMPL-24271; SIMPL-24286/AC1, AC2; SIMPL-5698; SIMPL-261; D9, D14 |
| `/onboarding/application/onboarding-requests` | APPLICANT | Applicant's request list (own requests only) | Without session: Keycloak login | SIMPL-22676/AC1 to AC4; SIMPL-31018/AC4 |
| `/onboarding/application/onboarding-requests/{onboardingRequestId}` | APPLICANT (owner) | Applicant's request detail (summary page) | Unknown or other's id: 'Access denied' page (SIMPL-22676/AC5, D6). After delete: list | SIMPL-22676/AC3, AC5, AC6; SIMPL-31018; SIMPL-31476; SIMPL-4637, 4650, 4653, 4690, 4699, 6284, 13257, 18329, 20243, 263, 264, 266 |
| `/application/onboarding-requests/{onboardingRequestId}` and `/onboarding/onboarding-requests/{onboardingRequestId}` | APPLICANT | Aliases written in SIMPL-31018 and SIMPL-31476 | Redirect to `/onboarding/application/onboarding-requests/{onboardingRequestId}` (see OP-2) | SIMPL-31018/AC1, AC2; SIMPL-31476/AC1 |
| `/onboarding/application/request` (legacy) | anyone | nothing | No session: Keycloak login (SIMPL-23304/AC2). Applicant with requests: detail of the request when exactly 1, list when more than 1 (SIMPL-23304/AC3 read with D67). Applicant (or no role) with none: creation form (SIMPL-23304/AC4) | SIMPL-23304/AC2 to AC4; D67 |
| `/onboarding/application/additional-request` (legacy) | APPLICANT | nothing | Always redirect to `/onboarding/application/onboarding-requests` | SIMPL-22676/AC4 |
| `/onboarding/administration` | NOTARY | Request management dashboard: list of all requests, filters, sorting, paging | Without NOTARY: 'Access denied' | SIMPL-272/AC3; SIMPL-273 to 277; SIMPL-24268/AC1 (path); D27 |
| `/onboarding/administration/{onboardingRequestId}` | NOTARY | Request information page (detail and review actions) | Unknown id: suggested 'Access denied'-style "not found" message (API 404). After delete: `/onboarding/administration` | SIMPL-24268/AC2 (path); SIMPL-277/AC2; SIMPL-278; SIMPL-4649; 4652; 4655; 4697; 6283; 8226; 8228; 13256; 21599; 31016; 31019 |
| `/identity-provider/onboarding-requests/{onboardingRequestId}` | NOTARY | Alias written in SIMPL-31016 and SIMPL-31019 | Redirect to `/onboarding/administration/{onboardingRequestId}` (see OP-2) | SIMPL-31016/AC1; SIMPL-31019/AC1, AC2 |
| `/onboarding/administration/management/onboarding-procedures` | T2IAA_M | Onboarding procedure templates page: one tab per participant type; each tab shows the template (Documents, Rules, Identity Attributes sub-tabs) or the creation interface | Without T2IAA_M: 'Access denied' | SIMPL-246 note; SIMPL-4746; 4747; 7923; 8227; 8500; 8887; 9746; 10511; 18234; 18911; 20250; 20516; 20517; 24262; D27 |
| (optional) `/onboarding/administration/management/onboarding-procedures/{onboardingProcedureTemplateId}` | T2IAA_M | Deep link to one template's tab | No criterion names it; suggested only | none |
| any other path | anyone | Suggested: simple "Page not found" page | none | none |

Not built: registration form and greetings page (D3), SIMPL-256 info page with "Register for this dataspace" button (D2, D66), CSR link and credential download (D18), any page calling `GET /v1/user/onboardingData` (D26, SIMPL-24271), mime type admin UI and template description (no live UI criterion; D27 allows a mime types page for T2IAA_M, optional).

---

## 2. Exact UI strings per page

Notation: **[decided]** = text set or changed by a decision; **[quoted]** = verbatim from a live criterion; **[suggested]** = no live criterion quotes a text.

### 2.1 Public start page (`/`, `/onboarding/application/info`)

| Element | Text | Source |
|---|---|---|
| Login button | `Access the onboarding portal` [decided, quoted] | D66; SIMPL-22684/AC1, AC2; SIMPL-23304/AC1. The variants "Access Onboarding Portal" (SIMPL-22676/AC1, AC2; SIMPL-23302/AC1) and "Keycloak login button" (SIMPL-246/AC1) / "login button" (SIMPL-255/AC1) all mean this button |
| Title | suggested `Dataspace onboarding` [suggested] | D66 ("the title") |
| Short text | suggested: `Apply to join this data space. Log in or register, then create an onboarding request for your organisation, upload the documents the onboarding procedure template asks for and submit the request for review.` [suggested] | D66; SIMPL-256/AC1 ("views a summary of the onboarding procedure") |
| eIDAS login button | none on this page. "Login with eIDAS" (SIMPL-21608/AC1) is retired; the eIDAS link appears on the Keycloak login page if configured (SIMPL-22684/AC1, AC2) | D74, SIMPL-22684/AC1 |

### 2.2 'Access denied' page

| Element | Text | Source |
|---|---|---|
| Heading | `Access denied` [decided] | D27; SIMPL-271/AC3 ("access denied" message); SIMPL-255/AC3; SIMPL-22676/AC5 |
| Body | `You do not have the permissions to access this page.` [suggested] | SIMPL-271/AC3, SIMPL-22676/AC5 |

### 2.3 Applicant: creation form (`/onboarding/application/create-onboarding-request`)

| Element | Text | Source |
|---|---|---|
| Organisation name field label | `Organisation name` [decided term] | D14; glossary (criteria write "organisation name" / "organization name"); SIMPL-22684/AC7; SIMPL-23302/AC1; SIMPL-24271/AC1 |
| Organisation contact email field label | `Organisation contact email` [decided, see OP-5] (criterion quotes "Organization contact email") | SIMPL-31308/AC1; D34; glossary |
| Tooltip on that label | `This email will be used to contact your organisation once onboarded, and can differ from your own account email.` [quoted] | SIMPL-31308/AC1 |
| Participant type field label | `Participant type` [suggested, glossary term] | SIMPL-22684/AC7, SIMPL-24286/AC2 |
| Participant type options | only the labels of participant types that have a template: `Consumer`, `Data Provider`, `Infrastructure Provider`, `Application Provider` [decided] | D33; SIMPL-24286/AC2 |
| Submit button | `Submit` [quoted] | SIMPL-31308/AC2; SIMPL-22684/AC8, AC9; SIMPL-21608/AC7 |
| No template at all | `The onboarding application has not been configured yet. Please try again later` [quoted] (form hidden) | SIMPL-24286/AC1 |
| Template cannot be loaded for the selected type | `No onboarding procedure is defined for the selected participant type at the moment` [quoted] (see OP-7) | SIMPL-5698/AC5 |
| Success feedback after create | suggested `The onboarding request has been created.` [suggested] | SIMPL-5698/AC4 ("confirmation message"), read with D9 (create only) |
| Not shown | no First name, Last name, Email fields; no prefill | SIMPL-23302/AC1; SIMPL-24271/AC1; D14 |

### 2.4 Applicant: request list (`/onboarding/application/onboarding-requests`)

| Element | Text | Source |
|---|---|---|
| Empty state message | `There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info.` [quoted] | SIMPL-22676/AC1 |
| Create button (empty and non-empty list) | `Create onboarding request` [suggested] | SIMPL-22676/AC1 ("a button to create my first onboarding request"), AC2 ("a button to create a new onboarding request") |
| Column headers, in this order | `Request Status`, `Organisation Name`, `Participant Type`, `Request Date`, `Last update date` [decided, see OP-6; criterion quotes "Last change date"], `Actions` [quoted] | SIMPL-22676/AC2; D34; glossary |
| Status cell | status label (0.4) plus, when D75 applies, a badge `Additional documents requested` [decided] next to it | D28; D75 |
| View action | eye icon button in the Actions column; accessible name suggested `View` [suggested] | SIMPL-22676/AC3 |
| Filters | `Request Status` (select with the five labels) and `Organisation name` (text) [suggested labels taken from the criterion] | SIMPL-22676/AC2; D34 |
| Sorting | by `Organisation Name`, `Request Date`, `Last update date` | SIMPL-22676/AC2 |

### 2.5 Applicant: request detail (`/onboarding/application/onboarding-requests/{id}`)

| Element | Text | Source |
|---|---|---|
| Status | label from 0.4 (`In progress`, `Evaluating`, `In review`, `Approved`, `Rejected`) | D28; SIMPL-263/AC2; SIMPL-264/AC2; SIMPL-266/AC2; SIMPL-4699/AC1 ("Rejected") |
| Badge | `Additional documents requested` [decided] while a NOTARY-requested mandatory slot has no content; hidden once every requested slot has content | D75 |
| Field labels | `Organisation name`, `Participant type`, `Organisation contact email` [decided, quoted in SIMPL-31476/AC1], `Request date`, `Last update date` [suggested from glossary terms] | SIMPL-4637/AC1; SIMPL-31476/AC1; D34 |
| Expiration date (IN_PROGRESS only) | label `Expiration date` [suggested] with a hint such as `Submit the request to the governance authority before this date to start the review.` [suggested] | SIMPL-6284/AC6; D12 |
| Application instructions (only when present) | section heading `Application instructions` [suggested, glossary term]; content = `onboardingTemplate.applicationInstructions` as plain text | SIMPL-18329/AC1; D21, D25, D57 |
| Rejection cause (REJECTED only) | section heading `Rejection cause` [suggested, glossary term]; content = `rejectionCause`; date = `lastStatusUpdateTimestamp` | SIMPL-4699/AC2, AC3; SIMPL-266/AC3; SIMPL-4637/AC3; D35 |
| Expiry cause | `Closed due to inactivity` (value of rejectionCause after expiry, shown as is) [decided] | D12 |
| Submit button | `Submit` [quoted] | SIMPL-6284/AC1 to AC5, AC7 |
| Submit confirmation dialog | suggested title `Submit onboarding request`, text `Do you want to submit this onboarding request for review?`, buttons `Cancel` and `Submit` [suggested] | SIMPL-6284/AC2, AC3 ("confirm the action by clicking on the "Submit" button") |
| Submit success feedback | suggested `The onboarding request has been submitted.` [suggested] | SIMPL-6284/AC4 |
| Delete button | `Delete` [quoted] | SIMPL-31018/AC1 to AC3 |
| Delete confirmation modal | `You are about to delete this onboarding request for the organisation {organizationName}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?` [quoted; `{organizationName}` replaced by the request's organisation name] | SIMPL-31018/AC3 |
| Delete modal buttons | `Cancel` and `Delete` [suggested] | SIMPL-31018/AC4, AC5 |
| Documents section | suggested heading `Documents` | SIMPL-4653/AC1; SIMPL-4650/AC1 |
| Upload error | `Error uploading file, try again` [quoted] | SIMPL-4650/AC6 |
| Requested document waiting for revision (status IN_REVIEW) | suggested `You will be able to upload this document only after the review has been completed.` [suggested] | SIMPL-13257/AC1 |
| eIDAS document: retrieve button | `Retrieve My eIDAS Data` [quoted] | SIMPL-20243/AC2, AC3, AC6 |
| eIDAS document: view button | `View My eIDAS Data` [quoted] | SIMPL-20243/AC3, AC4, AC7 |
| eIDAS document note for non-eIDAS sessions | `Only users authenticated via eIDAS can upload this document.` [quoted] | SIMPL-20243/AC5 (same as D10 detail without the full stop) |
| eIDAS attributes pop-up | suggested title `My eIDAS data`; rows: attribute human readable name and value [suggested] | SIMPL-20243/AC4 |
| eIDAS errors | suggested `The eIDAS data could not be retrieved. Please try again.` and `The eIDAS data could not be loaded. Please try again.`, or the problem `detail` [suggested] | SIMPL-20243/AC6, AC7 |
| Comments section | text area (suggested label `Comment`), submit button suggested `Add comment` (see OP-9) | SIMPL-4690/AC1 to AC5; SIMPL-4637/AC4, AC5 |
| Comment entry | author username, timestamp, content | SIMPL-4690/AC4; D77 |

### 2.6 NOTARY: request list (`/onboarding/administration`)

| Element | Text | Source |
|---|---|---|
| Column headers | `Status`, `Organisation name`, `Applicant email` [decided, replaces "Requester Email"], `Participant Type`, `Request Date`, `Last update date` | SIMPL-273/AC1; SIMPL-274/AC1; SIMPL-24268/AC1 ("Organisation name"); D34 ('Applicant email', 'Last update date'); SIMPL-275/AC1 |
| Status cell | status label (0.4) | D28 |
| Empty table message | suggested `No onboarding requests available` [suggested] | SIMPL-273/AC2 |
| Filter section | fields `Status` (select of the five labels), `Applicant email` (text), `Organisation name` (text); buttons suggested `Apply` and `Reset` [suggested] | SIMPL-276/AC1 to AC4; SIMPL-24268/AC1; D34 |
| Sort | `Request Date` and `Last update date` columns sortable ascending and descending | SIMPL-275/AC1 to AC4 |

### 2.7 NOTARY: request information page (`/onboarding/administration/{id}`)

| Element | Text | Source |
|---|---|---|
| Tabs | `Recap`, `Documents`, `Identity Attributes` [quoted tab names] | SIMPL-8228/AC1 ("Recap tab"), SIMPL-8226/AC1 ("Documents tab"), SIMPL-8228/AC2 ("Identity Attributes tab") |
| Recap fields | `Status`, `Organisation name`, `Applicant email`, `Participant type`, `Request date`, `Last update date`, `Organisation contact email` [decided label for contact email; others suggested from terms] | SIMPL-277/AC3; SIMPL-24268/AC2; SIMPL-31016/AC1; D34 |
| Approve button | `Approve` [quoted] | SIMPL-278/AC1 to AC3 |
| Reject button | `Reject` [quoted] | SIMPL-278/AC1, AC4, AC5; SIMPL-4697/AC1, AC2 |
| Request revision button | `Request Revision` [quoted] | SIMPL-6283/AC1 to AC3, AC5 |
| Approve confirmation dialog | suggested text `Do you want to approve this onboarding request?`, buttons `Cancel` and `Approve` [confirm button text quoted] | SIMPL-278/AC2, AC3 |
| Reject dialog | text area for the cause (suggested label `Rejection cause`), buttons `Cancel` and `Reject` [confirm button text quoted] | SIMPL-278/AC4, AC5; SIMPL-4697/AC2 to AC4 |
| Request revision confirmation dialog | suggested text `Do you want to request a revision of this onboarding request? The applicant will be able to change it again.`, buttons `Cancel` and `Request Revision` [confirm text quoted] | SIMPL-6283/AC2, AC3 |
| Feedback after approve / reject / revision | suggested `The onboarding request has been approved.`, `The onboarding request has been rejected.`, `A revision of the onboarding request has been requested.` [suggested] | SIMPL-278/AC6; SIMPL-6283/AC4 |
| No identity attributes at approval | pop-up warning, suggested text `The participant will be onboarded without identity attributes. Add at least one identity attribute before approving.` (see OP-11) | SIMPL-8228/AC6; D17 |
| Identity attributes no longer valid at approval | `Attributes X, Y, Z are no longer valid for this data space. Do you wish to continue without these attributes?` [quoted; X, Y, Z replaced by the codes, comma-separated] (see OP-12) | SIMPL-8228/AC7 |
| Retry button (Documents tab) | `Retry Failed Rules` [quoted] | SIMPL-8226/AC1 to AC3 |
| Request additional document button | suggested `Request document` [suggested] | SIMPL-4649/AC1 |
| Request additional document pop-up: fields | `Description` and `MIME type` [suggested labels]; message `Make sure to click the "Request Revision" button to allow the applicant to upload this document.` [decided reading of the quoted example, see OP-8] | SIMPL-4649/AC2, AC3; SIMPL-13256/AC1 |
| Requested document in the list, status IN_REVIEW, no content | same text: `Make sure to click the "Request Revision" button to allow the applicant to upload this document.` | SIMPL-13256/AC2 |
| Requested document in the list, other status, no content | suggested `The applicant has not uploaded this document yet.` [suggested] | SIMPL-13256/AC3 |
| Badge (optional, see OP-10) | `Additional documents requested` [decided text] | D75; SIMPL-4649/AC4 |
| eIDAS document view button | `View eIDAS Data` [quoted] | SIMPL-21599/AC1 |
| eIDAS pop-up | suggested title `eIDAS data`; rows: attribute name and value | SIMPL-21599/AC1 |
| Download control per document | suggested `Download` [suggested] | SIMPL-4652/AC2 |
| Delete button | `Delete` [quoted] | SIMPL-31019/AC1 to AC4 |
| Delete modal, REJECTED | `You are about to delete a rejected onboarding request for the organisation {organizationName}. Do you wish to proceed?` [quoted] | SIMPL-31019/AC3 |
| Delete modal, APPROVED | `You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {organizationName} will keep operating in the data space. Do you wish to proceed?` [quoted] | SIMPL-31019/AC4 |
| Delete modal buttons | `Cancel` and `Delete` [suggested] | SIMPL-31019/AC5, AC6 |
| Identity Attributes tab | buttons `Add Attribute` [quoted], `Save` [suggested for the quoted "SAVE"], trash icon (accessible name suggested `Remove`) | SIMPL-8228/AC2 to AC5 |
| Comments | text area, suggested button `Add comment`; entries show author username and timestamp | SIMPL-4655/AC1 to AC5; D77 |
| Rejection cause shown after reject | heading suggested `Rejection cause`; date = `lastStatusUpdateTimestamp`; no username (D35) | SIMPL-4697/AC5 |

### 2.8 T2IAA_M: onboarding procedure templates (`/onboarding/administration/management/onboarding-procedures`)

| Element | Text | Source |
|---|---|---|
| Page heading | suggested `Onboarding procedure templates` [suggested, glossary term] | SIMPL-4746 |
| Participant type tabs | `Consumer`, `Data Provider`, `Infrastructure Provider`, `Application Provider` [decided] | SIMPL-4746/AC1, AC2, AC5; D33 |
| Create button on a tab with no template | `Define Onboarding Procedure` [quoted] (see OP-7) | SIMPL-9746/AC1; SIMPL-4747/AC1 |
| Template sub-tabs | `Documents`, `Rules`, `Identity Attributes` [quoted tab names] | SIMPL-8887/AC1; SIMPL-7923/AC1; SIMPL-8227/AC1 |
| Expiration timeframe fields | number field (suggested label `Expiration timeframe`) and mandatory select (suggested label `Time unit`) with options `Hours`, `Days`, `Years` [decided labels] | SIMPL-9746/AC1 to AC3; D12 |
| Application instructions | textarea, optional, multiline (suggested label `Application instructions`) | SIMPL-18234/AC1, AC3, AC6 |
| Warning on Documents and Rules tabs (update page) | `Make sure the application instructions info accurately explains the required documents and rules defined in this section.` [quoted] | SIMPL-18234/AC5 |
| Save button (templates, documents, rules) | `Save Changes` [quoted] | SIMPL-7923/AC8; SIMPL-10511/AC8; SIMPL-8500/AC11; SIMPL-20250/AC5 to AC7; SIMPL-20516/AC3 |
| Documents tab buttons | `Edit Documents`, `Add Documents` [quoted] | SIMPL-20516/AC1, AC3; SIMPL-20517/AC1 |
| Add Documents dropdown items | `User Upload` [quoted, decided], `eIDAS document` [decided, see OP-13] (only when eIDAS is enabled) | SIMPL-20517/AC1; SIMPL-20516/AC1, AC4; D24 |
| Document template form labels | `Document Name` [quoted], `Document Description` [quoted], `Mandatory` [quoted], `Document Type` [quoted], MIME type select (suggested label `MIME type`) | SIMPL-20516/AC2; SIMPL-8887/AC1; SIMPL-4747/AC3, AC4 |
| eIDAS document template defaults | Document Name `eIDAS Document` [quoted]; Document Description `eIDAS Document. Upload your eID identity` [quoted]; Mandatory toggle off; Document Type read-only `eIDAS` [quoted] | SIMPL-20516/AC2 |
| eIDAS document already present | item disabled, message below it: `Only one eIDAS document is allowed for each onboarding procedure template` [quoted] | SIMPL-20516/AC3 |
| Delete a document template used by a rule | suggested `This document cannot be deleted because it is linked to one or more validation rules.` [suggested wording of SIMPL-18911/AC1] | SIMPL-18911/AC1; D21 |
| Rules tab, no rules | `No rules have been created` [quoted] | SIMPL-7923/AC1; SIMPL-10511/AC1 |
| Rules tab, no document templates | suggested `No rules can be created if there are no documents` [suggested wording] | SIMPL-7923/AC3; SIMPL-10511/AC3 |
| Rules tab buttons | `Edit Rules` [quoted], `Add Rules` [quoted] | SIMPL-7923/AC4, AC5, AC7; SIMPL-10511/AC4, AC5, AC7; SIMPL-20250/AC1 |
| Add Rules dropdown items | `Presence check rule`, `Content check rule`, `Composite rule` [suggested from glossary labels], `eIDAS rule` [quoted] | SIMPL-10511/AC5; SIMPL-7923/AC5; SIMPL-8500/AC12; SIMPL-20250/AC1 |
| eIDAS rule item disabled | message below it: `Please create an eIDAS document template to enable eIDAS rules` [quoted] | SIMPL-20250/AC2 |
| Rule form labels | `Rule Name` [quoted], `Rule Description` [quoted], `Document` [quoted], validity start and end (see OP-15: decided reading `Valid since` and `Valid to`; criterion quotes "Valid From" and "Valid To"), `Enabled`, `Required` [quoted], `Auto approval` [decided term; criterion quotes "Autoapprove"], content check endpoint suggested `Validation service URL` | SIMPL-20250/AC4; SIMPL-7923/AC6; SIMPL-10511/AC6; SIMPL-8500/AC3, AC12 |
| eIDAS rule extra labels | person type (decided reading `eIDAS person type`, options `Natural person`, `Legal person`; criterion quotes "Applicable To", "Natural Person", "Legal Person", see OP-15), `eIDAS Attribute` [quoted], `Condition` [quoted] with options `Is present`, `Contains` [decided; criterion quotes "IS PRESENT", "CONTAINS"], `Value` [quoted] | SIMPL-20250/AC4; D24; glossary |
| Composite extras | strategy select (suggested label `Strategy`, options `All`, `At least one`), add child button suggested `Add child rule`, child types `Presence check`, `Content check`, `Composite` | SIMPL-8500/AC5; glossary |
| Child rule removal confirmation | suggested `Do you want to remove this child rule?` with `Cancel` and `Remove` | SIMPL-8500/AC6 |
| Rule deletion confirmation | suggested `Do you want to delete this rule?` with `Cancel` and `Delete` | SIMPL-24262/AC1 |
| Identity Attributes tab buttons | `Edit Attributes` [quoted], `Add Attribute` [quoted], `Save` [suggested for "SAVE"], pop-up confirm button suggested `Add` [for "the add button"] | SIMPL-8227/AC1 to AC5 |

---

## 3. Behaviour per page

### 3.1 Public start page

- Static. The button calls `keycloak.login()` with a redirect back into the UI; after return the app applies 0.3.
- From the Keycloak page the user can register (Keycloak registration form: username, first name, last name, email, password; terms and conditions if enabled in Keycloak) or use an external identity provider link such as eIDAS (SIMPL-22684/AC2 to AC4). Nothing to build for this beyond the redirect.
- The button is shown whether eIDAS is enabled or not (SIMPL-23304/AC1).

### 3.2 Applicant: creation form

On open:
1. `GET /v1/onboardingProcedureTemplates (getOnboardingTemplates)` (APPLICANT allowed, D6, SIMPL-24290). Do **not** call `GET /v1/user/onboardingData` (SIMPL-24271/AC1) nor `GET /v1/participantTypes` for the options.
2. If the list is empty: show `The onboarding application has not been configured yet. Please try again later` and hide the form (SIMPL-24286/AC1).
3. Else: the participant type select lists only the participant types of the returned templates, with D33 labels (SIMPL-24286/AC2).
4. When a participant type is selected, show a read-only preview of its template from the same response: the application instructions (if present) and the documents to provide (name, description, mandatory, MIME type) (SIMPL-5698/AC1 read with D9). If the template for the selected type cannot be found or the call failed: show `No onboarding procedure is defined for the selected participant type at the moment` and keep Submit disabled (SIMPL-5698/AC5).

Fields (D14):

| Field | Rule | Validation message (suggested) |
|---|---|---|
| Organisation name | required, 1 to 255 characters after trimming; entered manually, never prefilled (SIMPL-24271/AC1) | `Organisation name is required.` / `Organisation name must be at most 255 characters.` |
| Organisation contact email | required, valid e-mail, at most 255 characters (SIMPL-31308/AC1, SIMPL-31459) | `Organisation contact email is required.` / `Enter a valid email address.` |
| Participant type | required, one of the listed types | `Participant type is required.` |

- `Submit` is disabled while any field is empty or invalid (SIMPL-22684/AC9), enabled when all are valid (SIMPL-31308/AC2).
- Mark required fields visibly (SIMPL-261/AC1).
- No first name, last name or e-mail fields: they come from the token (SIMPL-23302/AC1, AC2).
- On Submit: `POST /tier1/v2/onboardingRequests (createOnboardingRequest)` with body `{ "organization": "...", "contactEmail": "...", "participantType": { "value": "CONSUMER" } }`. Send nothing else (unknown properties answer 400, D31; `applicant.username` and `applicant.password` answer 400, D59; template id is not sent, SIMPL-24286/AC3 retired).
- 201: force a token refresh (0.1), show the success feedback, navigate to `/onboarding/application/onboarding-requests/{id}` (SIMPL-22676/AC6, SIMPL-22684/AC8, SIMPL-21608/AC7, SIMPL-261/AC3, AC4). The request is IN_PROGRESS; documents are uploaded and the request is submitted on the detail page (D9).
- 409 duplicateResource: show the detail `It is not possible to create multiple onboarding requests with the same organisation name` near the organisation name field (D15). 409 limitReached, 403, 400, 503: show the problem detail; stay on the form.

### 3.3 Applicant: request list

- Data: `GET /v1/onboardingRequests (search)` with `page`, `size` (10), `sort`, and filters `status`, `organization`. The API returns only the caller's requests (D6).
- Empty (no request at all, no filter): show the empty-state message and the create button (SIMPL-22676/AC1). With a filter that matches nothing: suggested `No onboarding requests match the filters.`
- Non-empty: create button, paginated table with the 6 columns (SIMPL-22676/AC2).
- Filters: Request Status (exact, five values) and Organisation name (substring, ignores case) (SIMPL-22676/AC2; D34). Both may be combined.
- Sorting: Organisation Name (`organization`), Request Date (`creationTimestamp`), Last update date (`lastStatusUpdateTimestamp`), ascending or descending; the sort is kept across pages.
- Eye icon in Actions opens `/onboarding/application/onboarding-requests/{id}` (SIMPL-22676/AC3).
- Create button opens `/onboarding/application/create-onboarding-request`.
- Badge `Additional documents requested` next to the status when D75 applies (needs the documents of each row; the search response carries `documents`).

### 3.4 Applicant: request detail

Data: `GET /v1/onboardingRequests/{id} (getOnboardingRequest)`. 404 or 403: 'Access denied' page (SIMPL-22676/AC5). Reading is allowed in every status (D10).

Shown always: status label (+ D75 badge), organisation name, participant type, Organisation contact email (SIMPL-31476/AC1), request date, last update date (SIMPL-4637/AC1; SIMPL-263/AC3; SIMPL-264/AC3; SIMPL-266/AC3), documents, comments. Application instructions when `onboardingTemplate.applicationInstructions` is present (SIMPL-18329/AC1). Rejection cause section when REJECTED (SIMPL-4699/AC2, AC3; SIMPL-266/AC3). Expiration date when IN_PROGRESS (SIMPL-6284/AC6). Nothing about CSR or credential download (D18), nothing about who decided (D35).

Enable rules (APPLICANT, owner):

| Control | IN_PROGRESS | EVALUATING | IN_REVIEW | APPROVED | REJECTED | Source |
|---|---|---|---|---|---|---|
| `Submit` | visible; enabled only when every mandatory document has content | visible, disabled | visible, disabled | visible, disabled | visible, disabled | SIMPL-6284/AC1, AC5, AC7; D7 |
| `Delete` | enabled | enabled | enabled | visible, disabled | visible, disabled | SIMPL-31018/AC1, AC2; D13 |
| Comment box and its button | enabled | disabled | disabled | disabled | disabled | D10; SIMPL-6284/AC8; SIMPL-4690/AC1 |
| Upload / replace / remove document content | enabled | disabled | disabled (with the SIMPL-13257 message on requested slots) | disabled | disabled | D10; SIMPL-6284/AC8; SIMPL-13257/AC1, AC2 |
| `Retrieve My eIDAS Data` | enabled for an eIDAS session | disabled | disabled | disabled | disabled | SIMPL-20243/AC2, AC3; D10 |
| `View My eIDAS Data` | shown once the eIDAS document has content (any status) | same | same | same | same | SIMPL-20243/AC3, AC4; D10 |
| Download document | enabled when it has content | enabled | enabled | enabled | enabled | SIMPL-4653/AC2, AC3 |

Submit (SIMPL-6284): click `Submit` -> confirmation dialog -> confirm -> `POST /v1/onboardingRequests/{id}/submit (submit)` -> 200 with the full request; the new status is `Evaluating` or `In review` (D7, D9); show feedback and the updated status on the same page (AC4). Cancel closes the dialog, nothing changes. 400 `Missing mandatory documents`, 409 (wrong status, or 21st submit limitReached): show detail. Suggested: while the status is `Evaluating`, refresh the request every few seconds until it changes.

Delete (SIMPL-31018): click `Delete` -> modal with the quoted text -> confirm -> `DELETE /v1/onboardingRequests/{id} (deleteOnboardingRequest)` -> 204 -> navigate to `/onboarding/application/onboarding-requests` (AC4). Cancel or dismiss: no call, stay on the page (AC5). 409 invalidState: show detail.

Documents (SIMPL-4650, SIMPL-4653, SIMPL-13257, D10, D11):
- List every document slot: name (from `documentTemplate.name` when present), description, MIME type (`mimeType.value`), mandatory marker, and when it has content the file name and the upload date (`updateTimestamp` of the document) (SIMPL-4650/AC2, AC4). Includes slots from the template and slots the NOTARY requested (SIMPL-4637/AC1 last item).
- Upload: file picker restricted to the slot's MIME type (`accept` attribute) and a client check that refuses other types (SIMPL-4650/AC3); maximum 10 MiB (D11, 413 beyond). Read the file, base64-encode, `PATCH /v1/onboardingRequests/{id}/documents (uploadDocument)` with `{ "id": "<slot id>", "filename": "<1 to 255 chars>", "content": "<base64>" }`. On success refresh the request and show the file name and date. On any failure show `Error uploading file, try again` (SIMPL-4650/AC6).
- Remove content (allowed by D10, no criterion): `DELETE /v1/onboardingRequests/{id}/documents/{documentId} (deleteDocument)`; the slot stays with no content.
- Download: `GET /v1/onboardingRequests/{id}/documents/{documentId} (getDocument)`, decode `content` from base64, save with the original `filename` and MIME type (SIMPL-4653/AC2, AC3).
- Requested slot without content and status IN_REVIEW: show the SIMPL-13257/AC1 message and no upload control. In IN_PROGRESS: no message, upload enabled (SIMPL-13257/AC2).

eIDAS document (SIMPL-20243, D10, D24): a slot with `type = EIDAS`.
- Always listed among the documents (AC1).
- eIDAS session and IN_PROGRESS: enabled `Retrieve My eIDAS Data` (AC2). Click: `POST /v1/onboardingRequests/{id}/documents/{documentId}/eidasAttributes (fetchEidasAttributes)`; on success refresh, show `View My eIDAS Data` (AC3). A second fetch overwrites the stored data (D10). Error: show an error message (AC6).
- `View My eIDAS Data`: `GET .../eidasAttributes (getEidasDocumentAttributes)`, show a pop-up with the attributes as text (AC4; D25). Error: show an error message (AC7).
- Non-eIDAS session: no retrieve button (or disabled), note `Only users authenticated via eIDAS can upload this document.` (AC5).

Comments (SIMPL-4690, SIMPL-4637/AC4, AC5, D10, D25, D77):
- Plain-text area (1 to 5000 characters); button enabled only when the text is not blank and the status is IN_PROGRESS.
- `POST /v1/onboardingRequests/{id}/comments (addComment)` with `{ "content": "..." }`; on success clear the box and show the comment at the top of the list below the box with author username and timestamp.
- History shows all comments of the applicant and NOTARY users, newest first (SIMPL-4690/AC5).

### 3.5 NOTARY: request list

- Data: `GET /v1/onboardingRequests (search)` with `page`, `size`, `sort`, `status`, `email`, `organization`.
- Table with the 6 columns; rows show status label, organisation name, applicant e-mail, participant type label, request date, last update date (SIMPL-274/AC2; SIMPL-24268/AC1).
- Empty: table with the empty message (SIMPL-273/AC2).
- Paging: page controls; all requests reachable (SIMPL-274/AC3).
- Sort: Request Date and Last update date, ascending and descending, kept while paging (SIMPL-275/AC1 to AC4). Default `creationTimestamp,ASC` (API default) or descending, developer's choice.
- Filters: Status (exact), Applicant email (substring, ignores case), Organisation name (substring, ignores case); combined with AND (SIMPL-276/AC1 to AC4; SIMPL-24268/AC1; D34). Applying a filter resets to page 0.
- Every row is clickable and opens `/onboarding/administration/{id}` (SIMPL-277/AC1, AC2).

### 3.6 NOTARY: request information page

Data: `GET /v1/onboardingRequests/{id} (getOnboardingRequest)`; identity attributes: `GET /v1/onboardingRequests/{id}/identityAttributes (getOnboardingRequestIdentityAttributes)`.

Recap tab: status, organisation name, applicant e-mail, participant type, request date, last update date, Organisation contact email, rejection cause (if REJECTED), overview of the request's identity attributes (SIMPL-8228/AC1), comments.

Enable rules (NOTARY):

| Control | IN_PROGRESS | EVALUATING | IN_REVIEW | APPROVED | REJECTED | Source |
|---|---|---|---|---|---|---|
| `Approve`, `Reject` | visible, disabled | visible, disabled | enabled | visible, disabled | visible, disabled | SIMPL-278/AC1; SIMPL-4697/AC1; D7 |
| `Request Revision` | visible, disabled | visible, disabled | enabled | visible, disabled | visible, disabled | SIMPL-6283/AC1, AC5 |
| Comment box | disabled | disabled | enabled | disabled | disabled | SIMPL-6283/AC6; D10; SIMPL-4655/AC1 read with D10 |
| Request additional document | disabled | disabled | enabled | disabled | disabled | SIMPL-6283/AC6; D10; SIMPL-4649/AC1 |
| Identity attributes edit (`Add Attribute`, trash, `Save`) | disabled | disabled | enabled | disabled | disabled | D17 |
| `Retry Failed Rules` | hidden | hidden | shown only when at least one rule execution is FAULT | hidden | hidden | SIMPL-8226/AC1 to AC3 |
| `Delete` | visible, disabled | visible, disabled | visible, disabled | enabled | enabled | SIMPL-31019/AC1, AC2; D13 |
| Download document | enabled when content | enabled | enabled | enabled | enabled | SIMPL-4652/AC2, AC3 |
| `View eIDAS Data` | shown when the eIDAS document has content, any status | | | | | SIMPL-21599/AC1 |

Approve (SIMPL-278/AC2, AC3, AC6; SIMPL-8228/AC6, AC7; D17): click `Approve`.
1. If the request has no identity attribute: show the warning pop-up (OP-11) and do not call the API.
2. If some attribute codes are no longer in the data space catalogue (when the UI can know it, OP-12): show the SIMPL-8228/AC7 pop-up; "continue" first saves the list without those codes (`PUT .../identityAttributes`), then goes on.
3. Confirmation dialog; confirm -> `POST /v1/onboardingRequests/{id}/approve (approve)` -> show feedback and the updated status `Approved`. 400 preconditionNotMet, 409, 503, 504: show detail; the request stays `In review`.

Reject (SIMPL-278/AC4, AC5, AC6; SIMPL-4697/AC2 to AC5; D7): click `Reject` -> dialog with a required rejection cause text area (1 to 255 characters; confirm disabled while empty or too long; suggested message `The rejection cause is required.` / `The rejection cause must be at most 255 characters.`) -> confirm -> `POST /v1/onboardingRequests/{id}/reject (reject)` with `{ "rejectionCause": "..." }` -> feedback, status `Rejected`, the cause shown on the page with `lastStatusUpdateTimestamp`.

Request Revision (SIMPL-6283/AC2 to AC4; D7): click -> confirmation -> `POST /v1/onboardingRequests/{id}/requestRevision (requestRevision)` -> feedback, status `In progress`.

Delete (SIMPL-31019; D13; D2): click `Delete` -> modal (text depends on REJECTED or APPROVED) -> confirm -> `DELETE /v1/onboardingRequests/{id} (deleteOnboardingRequest)` -> 204 -> navigate to `/onboarding/administration` (AC5). The redirect happens only after confirmation **and** success (D2 reading of AC3). Cancel or dismiss: no call, stay (AC6).

Documents tab (SIMPL-4652, SIMPL-8226, SIMPL-4649, SIMPL-13256, SIMPL-21599):
- All documents of the request with name, description, MIME type, mandatory, file name, upload date, download control (SIMPL-4652/AC1 to AC3).
- Per document, its rule executions with status (see OP-16 for labels) and remarks.
- `Retry Failed Rules`: `POST /v1/onboardingRequests/{id}/evaluateFaultRules (evaluateFaultRules)` -> refresh; status becomes `Evaluating` and the former FAULT executions show as running (SIMPL-8226/AC1). Hidden when no FAULT execution exists or when the request has no rules (AC2, AC3).
- Request additional document: button opens a pop-up with Description (required, 1 to 255) and MIME type (required, select from the managed list `GET /v1/mimeTypes (getAllMimeTypes)`, NOTARY allowed; not free text, D11), plus the SIMPL-13256/AC1 message. Confirm is disabled until both are filled (SIMPL-4649/AC3). Confirm -> `POST /v1/onboardingRequests/{id}/documents (requestAdditionalDocument)` with `{ "description": "...", "mimeType": { "id": "..." } }`. The request status does **not** change (D10); the new slot appears in the list with the SIMPL-13256/AC2 message.
- eIDAS document: `View eIDAS Data` -> `GET .../eidasAttributes (getEidasDocumentAttributes)` -> pop-up with attribute names and values as text (SIMPL-21599/AC1; D25).

Identity Attributes tab (SIMPL-8228/AC2 to AC5; D17; D73):
- List of the request's identity attribute codes. In IN_REVIEW: `Add Attribute` opens a pop-up listing the data space identity attributes not yet on the request (catalogue source: OP-12); select one or more, confirm, the pop-up closes and they are added locally; trash icon removes one locally; `Save` sends `PUT /v1/onboardingRequests/{id}/identityAttributes (updateOnboardingRequestIdentityAttributes)` with the full list (at most 100). 400 (unknown code), 409 (status), 503, 504: show detail.

Comments: as for the applicant, but enabled only in IN_REVIEW (SIMPL-4655; D10). History includes all NOTARY and applicant comments, newest first.

Optional (no live UI criterion): change the expiration timeframe with `PATCH /v1/onboardingRequests/{id} (updateOnboardingRequest)` in IN_PROGRESS, EVALUATING, IN_REVIEW (D12).

### 3.7 T2IAA_M: onboarding procedure templates

Data: `GET /v1/onboardingProcedureTemplates (getOnboardingTemplates)`; per template `GET /v1/onboardingProcedureTemplates/{id} (getOnboardingTemplate)`, `GET .../validationRules (getValidationRules)`, `GET .../identityAttributes (getOnboardingProcedureTemplateIdentityAttributes)`; MIME types `GET /v1/mimeTypes/supported (getAllAvailableMimeTypes)`; eIDAS attributes `GET /v1/eidasAttributes (getEidasAttributes)` (only when eIDAS is enabled).

Tabs (SIMPL-4746): one tab per participant type (four tabs, D33 labels). Selecting a tab shows that type's template (participant type name, expiration timeframe and unit, application instructions, documents with name, description and MIME type) in read-only mode with an editing entry point (AC2, AC3, AC5; SIMPL-4747/AC7; SIMPL-9746/AC3; SIMPL-18234/AC6), or, when the type has no template, the creation entry `Define Onboarding Procedure` (SIMPL-4747/AC1; SIMPL-9746/AC1).

Create a template (SIMPL-4747, SIMPL-9746, SIMPL-18234, D12, D21):
- Fields: expiration timeframe (integer 1 to 1000, required), time unit (required select Hours/Days/Years), application instructions (optional textarea, at most 2000 characters, plain text), one or more document templates (SIMPL-4747/AC2).
- `Save Changes` -> `POST /v1/onboardingProcedureTemplates (createOnboardingTemplate)`; participant type = the tab's type. On success the template shows under its tab (SIMPL-4747/AC5, AC6). 409 duplicateResource if the type already has one.
- Empty or whitespace-only instructions are absent (D57): show nothing on the detail when absent.

Update a template (SIMPL-18234/AC3, AC4; SIMPL-9746/AC2): same fields, `PUT /v1/onboardingProcedureTemplates/{id} (updateOnboardingTemplate)` with the full template including documentTemplates (existing ones keep their id). Show the SIMPL-18234/AC5 warning on the Documents and Rules tabs of the update page.

Documents tab (SIMPL-8887, SIMPL-20516, SIMPL-20517, SIMPL-18911, D21, D24):
- Read-only list: name, description, mandatory, type label, MIME type (SIMPL-8887/AC3; SIMPL-4747/AC7).
- `Edit Documents` -> edit mode; `Add Documents` -> dropdown with `User Upload` always, and `eIDAS document` only when eIDAS is enabled (SIMPL-20517/AC1; SIMPL-20516/AC1, AC4).
- User Upload form: Document Name (required, 1 to 50 characters, SIMPL-8887/AC1, AC2), Document Description (required, 1 to 255), Mandatory toggle, MIME type (required select), Document Type read-only `User Upload`.
- eIDAS document form: prefilled as in 2.8; Document Type read-only `eIDAS`. When the template already holds a saved eIDAS document template, the dropdown item is disabled with the quoted message (SIMPL-20516/AC3; D21 at most one).
- Remove (trash icon): if any rule of the template references the document template, do not remove it and show the SIMPL-18911 message (client check against the rules list); the server also answers 409 resourceInUse (D5, D21), which shows the same message.
- `Save Changes` sends `PUT` of the template. 403 featureDisabled when eIDAS is off: show detail.

Rules tab (SIMPL-7923, SIMPL-10511, SIMPL-8500, SIMPL-20250, SIMPL-24262, D8, D22, D24, D52):
- No document templates: show the "no rules without documents" message and no `Edit Rules` (SIMPL-7923/AC3, SIMPL-10511/AC3).
- No rules: `No rules have been created` (AC1); otherwise the rule list (AC2): name, type label, document name, enabled, required, auto approval, validity. Composite rules can be expanded to show children; clicking a composite title shows its detail preview with children (SIMPL-8500/AC1, AC2).
- `Edit Rules` (shown when at least one document template exists, AC4) -> edit mode with `Add Rules` and the editable form of every existing rule; rule type is not editable for existing rules (SIMPL-7923/AC7; SIMPL-10511/AC7).
- `Add Rules` dropdown: presence check, content check, composite, and `eIDAS rule` only when eIDAS is enabled (SIMPL-20250/AC1, AC8); `eIDAS rule` is not clickable, with the quoted message, while the template has no eIDAS document template (AC2), clickable when it has one (AC3).
- Common fields: Rule Name (required, at most 255), Rule Description (required, at most 500), Document (required select of the template's document template **names**, SIMPL-8887 description; not for composite), validity start (required date) and end (optional, must be after start, D24), Enabled, Required, Auto approval checkboxes (SIMPL-20250/AC4; SIMPL-7923/AC6; SIMPL-10511/AC6).
- Content check: validation service URL, required, must start with `https://` and contain no user information; the server also checks the allow list (D22, 400 otherwise).
- eIDAS rule: Document prefilled with the eIDAS document template name; person type radio (required); eIDAS Attribute select (required, filtered by the selected person type, show `humanReadableName`); Condition select (required, Is present / Contains); Value enabled and required only when Condition = Contains (SIMPL-20250/AC4).
- Composite: name, description, enabled, required, auto approval, strategy; 2 to 10 child rules; children may be presence check, content check or composite (SIMPL-8500/AC5); nesting depth at most 3, at the limit the add-child control is disabled (AC10; D8); edit icon of a child opens it and highlights it in the side menu (AC4); trash icon on a child asks for confirmation (AC6).
- Any invalid field at any level is highlighted and `Save Changes` is disabled (SIMPL-8500/AC7 to AC9); `Save Changes` becomes enabled when all required fields are valid (SIMPL-20250/AC5, AC6).
- `Save Changes` -> `PUT /v1/onboardingProcedureTemplates/{id}/validationRules (updateValidationRules)` with the whole list: rules with id are updated, rules without id are created, rules left out are deleted (D52); back to read-only on success (SIMPL-8500/AC11; SIMPL-7923/AC8; SIMPL-10511/AC8; SIMPL-20250/AC7).
- Delete a rule (SIMPL-24262/AC1): trash icon in edit mode -> confirmation -> for a saved rule `DELETE /v1/onboardingProcedureTemplates/{id}/validationRules/{validationRuleId} (deleteValidationRule)`; for an unsaved rule remove it locally. 409 resourceInUse (D5, D52): show detail and keep the rule (see OP-17).

Identity Attributes tab (SIMPL-8227, D73):
- Read-only: list of the template's attribute codes (empty for a new template) and `Edit Attributes` (AC1).
- Edit mode: `Add Attribute` opens a pop-up to choose a subset of the data space identity attributes (catalogue: OP-12); its add button closes it and adds them locally (AC3, AC4); trash icon removes locally (AC5); `Save` -> `PUT /v1/onboardingProcedureTemplates/{id}/identityAttributes (updateOnboardingProcedureTemplateIdentityAttributes)` -> back to read-only with `Edit Attributes` (AC5). 400 (unknown code, D73): show detail.

---

## 4. Traceability: every UI story and acceptance criterion

LIVE = build and test; RETIRED = not built (decision in brackets). "Reading" notes how a decision changes a live criterion.

**SIMPL-246** Admin dashboard access granted (T2IAA_M)
- AC1 LIVE: login started from the public page button `Access the onboarding portal` (D66).
- AC2 LIVE: Keycloak login form with username and password.
- AC3 LIVE: T2IAA_M lands on `/onboarding/administration/management/onboarding-procedures` (D27).

**SIMPL-255** Admin dashboard access denied (no T2IAA_M)
- AC1 LIVE: login via the public page button (D66).
- AC2 LIVE: Keycloak login form.
- AC3 LIVE: without T2IAA_M the template pages show 'Access denied' (D27).

**SIMPL-256** Public site resources
- AC1 LIVE: public start page shows a short summary of onboarding (D66).
- AC2 RETIRED (D2): register button.

**SIMPL-257** Legacy request credentials: no acceptance criteria in the story (description only: Keycloak registration then create, covered by SIMPL-22684).

**SIMPL-259** Applicant access denied
- AC1 LIVE: protected route without session redirects to Keycloak login.
- AC2 LIVE: invalid credentials are not authenticated (Keycloak).
- AC3 LIVE: login rejected (Keycloak).

**SIMPL-260** Applicant access granted
- AC1 LIVE: redirect to Keycloak login.
- AC2 LIVE: valid credentials authenticate.
- AC3 LIVE: after login, directed to the onboarding request form; reading: landing per D67.

**SIMPL-261** Complete the request form
- AC1 LIVE: required fields clearly labelled.
- AC2 LIVE: valid input creates the request; reading: create only, IN_PROGRESS (D9).
- AC3 LIVE: redirect to the summary page = request detail (D9).
- AC4 LIVE: the new request is shown with its details.

**SIMPL-263** View "in progress" request
- AC1 LIVE: applicant reaches the summary page (detail).
- AC2 LIVE: status shown as `In progress` (D28).
- AC3 LIVE: details with dates (request date, last update date).

**SIMPL-264** View "approved" request
- AC1 LIVE: summary page reachable.
- AC2 LIVE: status shown as `Approved` (D28).
- AC3 LIVE: timestamps shown; name and role of approver dropped (D35).

**SIMPL-266** View "rejected" request
- AC1 LIVE: summary page reachable.
- AC2 LIVE: status `Rejected` after refresh.
- AC3 LIVE: rejection cause and timestamps; no approver name (D35).

**SIMPL-271** NOTARY dashboard access denied
- AC1 LIVE: without session, redirect to Keycloak.
- AC2 LIVE: valid credentials authenticate.
- AC3 LIVE: without NOTARY, 'Access denied' page (D27).

**SIMPL-272** NOTARY dashboard access granted
- AC1 LIVE: redirect to Keycloak.
- AC2 LIVE: authenticate.
- AC3 LIVE: NOTARY lands on the request list `/onboarding/administration`.

**SIMPL-273** NOTARY dashboard, no requests
- AC1 LIVE: table headers `Status`, `Applicant email` (D34 rename of "Requester Email"), `Participant Type`, `Request Date`.
- AC2 LIVE: empty-table message.

**SIMPL-274** NOTARY dashboard, requests present
- AC1 LIVE: same headers (D34).
- AC2 LIVE: rows with status label, applicant e-mail, participant type, request date (D28: no 'accepted').
- AC3 LIVE: pagination.

**SIMPL-275** NOTARY ordering
- AC1 LIVE: sort by request date or last update date.
- AC2 LIVE: ascending.
- AC3 LIVE: descending.
- AC4 LIVE: sort kept across pages.

**SIMPL-276** NOTARY filtering
- AC1 LIVE: filter section present.
- AC2 LIVE: status filter (five values, D28).
- AC3 LIVE: applicant e-mail filter (substring, D34).
- AC4 LIVE: combined filters.

**SIMPL-277** NOTARY request detail
- AC1 LIVE: rows clickable.
- AC2 LIVE: row opens the detail page.
- AC3 LIVE: detail shows applicant e-mail, participant type, request date, status.

**SIMPL-278** NOTARY approve and reject
- AC1 LIVE: `Approve` and `Reject` buttons.
- AC2 LIVE: approve asks confirmation.
- AC3 LIVE: confirm approves, status updated.
- AC4 LIVE: reject asks confirmation.
- AC5 LIVE: confirm rejects, status updated (cause required, D7).
- AC6 LIVE: feedback and updated status.

**SIMPL-1148** RETIRED AC1, AC2, AC3 (D2): paginated identity attribute table.

**SIMPL-1152** RETIRED AC1, AC2, AC3 (D2): unselect identity attributes.

**SIMPL-2815** RETIRED AC1 to AC5 (D3): registration form.

**SIMPL-3910** RETIRED AC1 to AC6 (D3): registration form with password rules.

**SIMPL-4637** Request summary page
- AC1 LIVE: participant type, status, last update date, all documents; reading: CSR link dropped (D18), manager username dropped (D35).
- AC2 RETIRED (D18): credential download link.
- AC3 LIVE: rejection cause when rejected.
- AC4 LIVE: comment input and submit button; plain text (D25), enabled in IN_PROGRESS (D10).
- AC5 LIVE: saved comment shown with timestamp.

**SIMPL-4649** NOTARY requests more documents
- AC1 LIVE: form to request documents (IN_REVIEW only, D10).
- AC2 LIVE: description and MIME type per document; MIME type from the managed list (D11).
- AC3 LIVE: cannot confirm with empty fields.
- AC4 LIVE: indication that documents are requested; reading: status unchanged (D10), badge text (D75), see OP-10.

**SIMPL-4650** Applicant provides requested documents
- AC1 LIVE: section with document descriptions and upload form.
- AC2 LIVE: list of requested documents with MIME type and description.
- AC3 LIVE: only files of the expected MIME type can be chosen.
- AC4 LIVE: after upload show upload date and file name.
- AC5 LIVE: after uploading all required documents the applicant can submit.
- AC6 LIVE: upload error `Error uploading file, try again`.

**SIMPL-4652** NOTARY views documents
- AC1 LIVE: documents section.
- AC2 LIVE: download control.
- AC3 LIVE: original format and content.
- AC4 LIVE: after review the NOTARY can change status, comment or request documents (IN_REVIEW).

**SIMPL-4653** Applicant views documents
- AC1 LIVE: documents section.
- AC2 LIVE: download control.
- AC3 LIVE: original format and content.

**SIMPL-4655** NOTARY comments
- AC1 LIVE: comment box on requests not decided; reading: enabled only in IN_REVIEW (D10), plain text (D25).
- AC2 LIVE: can type.
- AC3 LIVE: save and see it below the box.
- AC4 LIVE: shown with timestamp and username (D77).
- AC5 LIVE: full comment history.

**SIMPL-4690** Applicant comments
- AC1 LIVE: comment box; reading: enabled only in IN_PROGRESS (D10), plain text (D25).
- AC2 LIVE: can type.
- AC3 LIVE: save and see it below the box.
- AC4 LIVE: timestamp and username (D77).
- AC5 LIVE: full history.

**SIMPL-4697** NOTARY rejection cause
- AC1 LIVE: `Reject` button.
- AC2 LIVE: clicking shows a text area for the cause.
- AC3 LIVE: can type the cause.
- AC4 LIVE: submit sets status `Rejected`.
- AC5 LIVE: cause shown with timestamp; username dropped (D35).

**SIMPL-4699** Applicant sees rejection cause
- AC1 LIVE: status `Rejected`.
- AC2 LIVE: rejection cause section.
- AC3 LIVE: timestamp shown; rejecter username dropped (D35).

**SIMPL-4746** Templates summary page
- AC1 LIVE: one tab per participant type.
- AC2 LIVE: tab shows that type's template.
- AC3 LIVE: editing interface.
- AC4 LIVE: creation interface.
- AC5 LIVE: tab shows the type name and template details such as documents.

**SIMPL-4747** Create a template
- AC1 LIVE: creation interface for a type without template.
- AC2 LIVE: one or more documents.
- AC3 LIVE: description per document.
- AC4 LIVE: MIME type per document (managed list).
- AC5 LIVE: save associates it with the type.
- AC6 LIVE: shown under the type's tab.
- AC7 LIVE: document description and MIME type shown.

**SIMPL-5698** Create and submit a request
- AC1 LIVE: selecting a participant type shows its template; reading: preview on the creation form (D9).
- AC2 LIVE: request created and stored; reading: create, then documents on the detail page (D9).
- AC3 LIVE: without required documents submit is not possible (Submit disabled on detail).
- AC4 LIVE: confirmation message; reading: create confirmation, then submit confirmation (D9).
- AC5 LIVE: message `No onboarding procedure is defined for the selected participant type at the moment` and halt.

**SIMPL-6283** NOTARY requests revision
- AC1 LIVE: `Request Revision` button in IN_REVIEW.
- AC2 LIVE: confirmation.
- AC3 LIVE: status updated to `In progress`.
- AC4 LIVE: feedback and updated status.
- AC5 LIVE: visible but disabled outside IN_REVIEW.
- AC6 LIVE: outside IN_REVIEW no comments and no document requests.

**SIMPL-6284** Applicant submits
- AC1 LIVE: `Submit` in IN_PROGRESS.
- AC2 LIVE: confirmation.
- AC3 LIVE: status updated; reading: to `Evaluating` or `In review` (D7).
- AC4 LIVE: feedback and updated status.
- AC5 LIVE: disabled without all mandatory documents.
- AC6 LIVE: expiration date shown in IN_PROGRESS (D12).
- AC7 LIVE: disabled when not IN_PROGRESS.
- AC8 LIVE: comments and uploads disabled when not IN_PROGRESS.

**SIMPL-7923** Content check rules
- AC1 LIVE: `No rules have been created`.
- AC2 LIVE: list of rules.
- AC3 LIVE: message when no document templates.
- AC4 LIVE: `Edit Rules` when a document template exists.
- AC5 LIVE: create content check rule control in edit mode.
- AC6 LIVE: content check form fields (name, description, document, enabled, required, auto approval, endpoint).
- AC7 LIVE: all fields editable except rule type.
- AC8 LIVE: `Save Changes` updates existing and creates new rules (D52).

**SIMPL-8226** Retry failed rules
- AC1 LIVE: `Retry Failed Rules` when FAULT executions exist; request goes to `Evaluating`.
- AC2 LIVE: hidden when no FAULT execution (see OP-16).
- AC3 LIVE: hidden when the request has no rules.

**SIMPL-8227** Template identity attributes
- AC1 LIVE: empty list and `Edit Attributes`.
- AC2 LIVE: edit mode with `Add Attribute`.
- AC3 LIVE: pop-up to choose attributes.
- AC4 LIVE: add closes pop-up; save confirms.
- AC5 LIVE: trash and save unlink; back to read-only.

**SIMPL-8228** NOTARY selects identity attributes
- AC1 LIVE: Recap tab shows default attributes.
- AC2 LIVE: `Add Attribute` pop-up with unassigned catalogue attributes.
- AC3 LIVE: select and add.
- AC4 LIVE: save stores the list (IN_REVIEW, D17).
- AC5 LIVE: trash and save removes.
- AC6 LIVE: warning when approving without attributes; reading: approval blocked (D17), OP-11.
- AC7 LIVE: warning `Attributes X, Y, Z are no longer valid ...`; OP-12.

**SIMPL-8500** Composite rules
- AC1 LIVE: list with expandable composite rules.
- AC2 LIVE: composite detail preview with children.
- AC3 LIVE: edit composite heading fields.
- AC4 LIVE: child edit icon, side menu highlight.
- AC5 LIVE: add child of presence, content or composite type.
- AC6 LIVE: confirm child removal.
- AC7 LIVE: presence check errors highlighted, save disabled.
- AC8 LIVE: content check errors highlighted, save disabled.
- AC9 LIVE: composite errors (including fewer than two children) highlighted, save disabled.
- AC10 LIVE: no add child at maximum depth (3, D8).
- AC11 LIVE: `Save Changes` persists, back to read-only.
- AC12 LIVE: composite create form fields.

**SIMPL-8887** Document template name
- AC1 LIVE: mandatory name field when creating.
- AC2 LIVE: name editable when updating.
- AC3 LIVE: name shown in the list.

**SIMPL-9746** Expiration time unit
- AC1 LIVE: `Define Onboarding Procedure` opens the form with a mandatory unit select; reading: Hours, Days, Years (D12).
- AC2 LIVE: save stores timeframe and unit.
- AC3 LIVE: details page shows timeframe and unit.

**SIMPL-10511** Presence check rules
- AC1 LIVE: `No rules have been created`.
- AC2 LIVE: list of rules.
- AC3 LIVE: message when no document templates.
- AC4 LIVE: `Edit Rules`.
- AC5 LIVE: create presence check rule control.
- AC6 LIVE: presence check form fields.
- AC7 LIVE: all fields editable except type.
- AC8 LIVE: `Save Changes` (D52).

**SIMPL-13256** NOTARY revision hint
- AC1 LIVE: message in the request-document pop-up (OP-8 wording).
- AC2 LIVE: same message next to the requested document in IN_REVIEW.
- AC3 LIVE: message "applicant has not uploaded" in other statuses.

**SIMPL-13257** Applicant upload hint
- AC1 LIVE: in IN_REVIEW, message that upload is possible only after the review.
- AC2 LIVE: in IN_PROGRESS, no message, upload enabled.

**SIMPL-15909** RETIRED AC1 to AC3 (D3): registration field validation.

**SIMPL-18234** Template application instructions
- AC1 LIVE: optional multiline textarea on creation.
- AC2 LIVE: saved on create.
- AC3 LIVE: textarea on update.
- AC4 LIVE: saved on update.
- AC5 LIVE: warning on documents and rules tabs (quoted text).
- AC6 LIVE: instructions shown on the template detail when filled.

**SIMPL-18329** Applicant reads instructions
- AC1 LIVE: instructions shown on the request page when present.

**SIMPL-18603** RETIRED AC1 to AC5 (D3): registration without greetings page.

**SIMPL-18671** RETIRED AC1 to AC4 (D2): participant management page (out of scope).

**SIMPL-18911** Protect linked document template
- AC1 LIVE: deleting a document template used by a rule shows a message and is prevented.

**SIMPL-20243** Applicant eIDAS document
- AC1 LIVE: eIDAS document listed.
- AC2 LIVE: enabled `Retrieve My eIDAS Data` for eIDAS session in IN_PROGRESS.
- AC3 LIVE: retrieve fetches, `View My eIDAS Data` appears.
- AC4 LIVE: view shows attributes pop-up.
- AC5 LIVE: non-eIDAS session note `Only users authenticated via eIDAS can upload this document.`
- AC6 LIVE: retrieve error message.
- AC7 LIVE: view error message.

**SIMPL-20250** eIDAS rules
- AC1 LIVE: `Edit Rules` then `Add Rules` shows `eIDAS rule` when enabled.
- AC2 LIVE: not clickable without eIDAS document template, quoted message.
- AC3 LIVE: clickable with eIDAS document template.
- AC4 LIVE: eIDAS rule form fields (labels per D24 and glossary, OP-15).
- AC5 LIVE: `Save Changes` active when valid.
- AC6 LIVE: `Save Changes` enabled when updating with valid data.
- AC7 LIVE: save stores the rule.
- AC8 LIVE: eIDAS disabled, no `eIDAS rule` item (tested on the eIDAS-off UI, D68).
- AC9 LIVE: deployment documentation names the property and its default (OP-14).

**SIMPL-20516** eIDAS document template
- AC1 LIVE: `Edit Documents`, `Add Documents` dropdown with the eIDAS document item.
- AC2 LIVE: prefilled eIDAS form (quoted values).
- AC3 LIVE: second eIDAS item disabled with quoted message.
- AC4 LIVE: eIDAS disabled, item not visible (D68).
- AC5 LIVE: deployment documentation (OP-14).

**SIMPL-20517** Document template types
- AC1 LIVE: `Add Documents` dropdown has `User Upload`.

**SIMPL-21599** NOTARY views eIDAS data
- AC1 LIVE: `View eIDAS Data` button and attributes pop-up.

**SIMPL-21608** eIDAS create or resume
- AC1 RETIRED (D2): "Login with eIDAS" button.
- AC2 RETIRED (D2): redirect to eIDAS login.
- AC3 LIVE: after eIDAS login, creation form; reading: fields organisation name, contact e-mail, participant type (D14, D74).
- AC4 LIVE: resume, redirect to the request detail (D67).
- AC5 RETIRED (D15): second request redirects to the first.
- AC6 RETIRED (D2): prefill from GET /user/onboardingData.
- AC7 LIVE: submit calls POST tier1/v2/onboardingRequests and opens the new request.

**SIMPL-22676** Multiple requests
- AC1 LIVE: list empty state message and create button; reading: landing per D67 (OP-1).
- AC2 LIVE: list with columns, filters, sorting; reading: landing per D67.
- AC3 LIVE: eye icon opens the detail.
- AC4 LIVE: legacy `/onboarding/application/additional-request` redirects to the list.
- AC5 LIVE: unknown or other's request shows the no-permission page.
- AC6 LIVE: after create, redirect to the new request.

**SIMPL-22684** Keycloak registration flow
- AC1 LIVE: `Access the onboarding portal` button.
- AC2 LIVE: button goes to Keycloak login (with register and external IdP link).
- AC3 LIVE: Keycloak registration form fields.
- AC4 LIVE: terms and conditions when enabled in Keycloak.
- AC5 LIVE: after registration, creation page.
- AC6 LIVE: after re-login with no request, creation page.
- AC7 LIVE: creation form asks organisation name and participant type (plus contact e-mail, D2, SIMPL-31308).
- AC8 LIVE: submit calls POST tier1/v2/onboardingRequests and opens the new request.
- AC9 LIVE: submit disabled until filled.

**SIMPL-23302** No user fields on creation
- AC1 LIVE: after registration the creation form asks only participant type and organisation name (plus contact e-mail); no first name, last name, e-mail.
- AC2 LIVE: applicant data linked from the session.

**SIMPL-23304** Single entry point
- AC1 LIVE: `Access the onboarding portal` regardless of eIDAS.
- AC2 LIVE: legacy `/onboarding/application/request` without session goes to Keycloak login.
- AC3 LIVE: applicant with requests goes to their request (D67).
- AC4 LIVE: applicant without requests goes to the creation page.

**SIMPL-24262** Delete a used rule
- AC1 LIVE: trash icon, confirmation, delete on confirm; reading with D52 (OP-17).

**SIMPL-24268** NOTARY sees organisation name
- AC1 LIVE: `Organisation name` column and filter.
- AC2 LIVE: organisation name on the detail page.

**SIMPL-24271** No organisation name prefill
- AC1 LIVE: GET /v1/user/onboardingData not called; organisation name entered manually.

**SIMPL-24286** Participant types from templates
- AC1 LIVE: no template, quoted message and no form.
- AC2 LIVE: participant types derived from the templates list.
- AC3 RETIRED (D14): create by template id.

**SIMPL-31016** NOTARY sees contact e-mail
- AC1 LIVE: detail shows `Organisation contact email`.

**SIMPL-31018** Applicant deletes
- AC1 LIVE: `Delete` enabled in IN_PROGRESS, IN_REVIEW, EVALUATING.
- AC2 LIVE: `Delete` disabled in APPROVED, REJECTED.
- AC3 LIVE: confirmation modal (quoted).
- AC4 LIVE: confirm deletes and returns to the list.
- AC5 LIVE: cancel keeps the request and the page.

**SIMPL-31019** NOTARY deletes
- AC1 LIVE: `Delete` enabled in APPROVED, REJECTED.
- AC2 LIVE: `Delete` disabled in other statuses.
- AC3 LIVE: REJECTED modal text (quoted); redirect only after confirmed success (D2).
- AC4 LIVE: APPROVED modal text (quoted).
- AC5 LIVE: confirm deletes and returns to the list.
- AC6 LIVE: cancel keeps the request and the page.

**SIMPL-31308** Contact e-mail on creation
- AC1 LIVE: mandatory contact e-mail field with tooltip (label per OP-5).
- AC2 LIVE: `Submit` enabled when all mandatory fields valid.

**SIMPL-31476** Applicant sees contact e-mail
- AC1 LIVE: detail shows it under `Organisation contact email`.

Totals: 71 UI stories; SIMPL-257 has no criteria; retired UI criteria: 36 (SIMPL-1148 x3, SIMPL-1152 x3, SIMPL-15909 x3, SIMPL-18603 x5, SIMPL-18671 x4, SIMPL-21608 x4, SIMPL-24286 x1, SIMPL-256 x1, SIMPL-2815 x5, SIMPL-3910 x6, SIMPL-4637 x1). The other 36 ids of the D74 list (72 in total) are criteria of API stories (SIMPL-20636, 21602, 22686, 5123, 5236, 5691, 5693, 6275, 6620).

---

## 5. Open points (ambiguities and contradictions, with the suggested reading)

**OP-1 Landing route vs SIMPL-22676/AC1, AC2.** The criteria send every applicant to the list after login; D67 sends 0 requests to the creation form, 1 to its detail, more than 1 to the list. D67 wins (it is later and names the criteria that stay live). Keep the list page content of SIMPL-22676/AC1 (empty message and create button) and AC2 (columns, filters, sorting): the empty list is reached by navigating to the list, for example after deleting the only request (SIMPL-31018/AC4). Same reading for SIMPL-23304/AC3 (more than one request goes to the list).

**OP-2 Path variants.** Criteria name different paths for the same page: NOTARY detail `/onboarding/administration/{id}` (SIMPL-24268) and `/identity-provider/onboarding-requests/{id}` (SIMPL-31016, SIMPL-31019); applicant detail `/onboarding/application/onboarding-requests/{id}` (SIMPL-22676), `application/onboarding-requests/{id}` (SIMPL-31018), `onboarding/onboarding-requests/{id}` (SIMPL-31476). Suggested: the canonical paths of section 1, and the variants registered as redirects to them, so a test opening any of them lands on the right page. Public page: D66 puts it at `/`; the criteria name `/onboarding/application/info`; serve the same page on both.

**OP-3 Status labels in criteria.** Criteria quote "in progress", "accepted", "approved", "rejected", "IN REVIEW", "IN PROGRESS". D28 fixes `In progress`, `Evaluating`, `In review`, `Approved`, `Rejected`; 'accepted' is retired. Use only the D28 labels.

**OP-4 Column header case.** Quoted headers mix cases ("Participant Type", "Request Date", "Organisation name", "Organisation Name", "Last change date") and D34 gives 'Applicant email' and 'Last update date'. Use the texts of 2.4 and 2.6 as given; tests should match case-insensitively where possible.

**OP-5 'Organization contact email' (SIMPL-31308/AC1) vs 'Organisation contact email' (SIMPL-31476/AC1, D34, glossary).** Suggested: `Organisation contact email` on both the form and the detail pages (glossary spelling; 'organization' spelling is retired with 'organization name'). Owner to confirm.

**OP-6 'Last change date' (SIMPL-22676/AC2).** The glossary retires 'last change date' in favour of 'last update date' (D34 maps both to lastStatusUpdateTimestamp). Suggested header `Last update date` on the applicant list too.

**OP-7 Quoted strings that contain retired terms.** `No onboarding procedure is defined for the selected participant type at the moment` (SIMPL-5698/AC5) and `Define Onboarding Procedure` (SIMPL-9746/AC1) use 'onboarding procedure', which D32 retires in prose. Suggested: keep these two quoted UI strings verbatim (tests key on them) and use the glossary term in all text we author. Also, with SIMPL-24286 only participant types with a template are offered, so the SIMPL-5698/AC5 message appears only when the template data cannot be loaded.

**OP-8 'Request review' button name (SIMPL-13256/AC1, AC2).** The quoted example says click the "Request review" button, but the button is `Request Revision` (SIMPL-6283) and the glossary retires 'request a review'. Suggested text: `Make sure to click the "Request Revision" button to allow the applicant to upload this document.` (the criterion gives it as "e.g.").

**OP-9 Two 'Submit' buttons on the applicant detail.** The request submit button is quoted `Submit` (SIMPL-6284); the comment button has no quoted text. Suggested comment button `Add comment` so `getByRole('button', { name: 'Submit' })` finds one element. The creation form also has `Submit` (different page).

**OP-10 Indicator of requested documents (SIMPL-4649/AC4).** The criterion asks for a status update; D10 keeps the status unchanged and D75 adds the badge `Additional documents requested` on the applicant's list and detail. Suggested: show the same badge on the NOTARY detail page too (D75 basis cites this NOTARY criterion). Which slots count: the API `Document` has no "requested by NOTARY" flag; suggested rule: a mandatory slot without `documentTemplate` and with `hasContent = false`. Owner to confirm, or add a field.

**OP-11 Approving without identity attributes (SIMPL-8228/AC6).** The criterion wants a warning that the participant "will be onboarded without identity attributes", implying approval can go on; D17 and D5 refuse approval without an identity attribute (400 preconditionNotMet). Suggested: show the warning pop-up with only a close button and do not call approve; the text says that at least one identity attribute must be added (see 2.7).

**OP-12 Identity attribute catalogue.** The pop-ups of SIMPL-8227/AC3 and SIMPL-8228/AC2 list "the data space identity attributes", and SIMPL-8228/AC7 needs to know which selected codes are disabled. No onboarding operation returns the catalogue; it lives in the Security Attributes Provider (D73, E6 stub `GET /sap/identityAttributes`). Suggested: add the catalogue URL to the runtime config (D68) and read it from there; if not reachable, fall back to a free-text code field and rely on the 400 of D73. The SIMPL-8228/AC7 pop-up can only be shown when the catalogue is available. Owner or decision needed.

**OP-13 eIDAS document label case.** SIMPL-20516 writes "eIDAS document" (AC1, AC4) and "eIDAS Document" (AC2, AC3); SIMPL-20250/AC2 writes "eIDAS document". D24 and the glossary give the UI label `eIDAS document`. Suggested: dropdown item and type label `eIDAS document`; the prefilled Document Name value stays `eIDAS Document` (quoted value). The MIME type of the eIDAS document template is not stated; suggested `application/json` from the managed list (D18 says it is a JSON object), owner to confirm.

**OP-14 eIDAS default.** SIMPL-20250/AC9, SIMPL-20516/AC5 (and footnote (1) of SIMPL-21608, SIMPL-20250, SIMPL-20516) say the feature is disabled by default; E6 sets `ONBOARDING_EIDAS_ENABLED` default `true`. Decisions win: default true in this build; the deployment documentation must name `ONBOARDING_EIDAS_ENABLED` and state the default actually applied. Owner to confirm, since the two live doc criteria say "disabled by default".

**OP-15 Retired words in quoted eIDAS rule labels (SIMPL-20250/AC4).** Quoted labels "Applicable To", "Valid From", "Autoapprove", "enabled", "IS PRESENT", "CONTAINS", "Natural Person", "Legal Person" meet glossary retirements ('Applicable To', 'Valid From', 'autoapprove', 'active') and value-set labels (`Natural person`, `Legal person`, `Is present`, `Contains`). Suggested labels: `eIDAS person type`, `Valid since`, `Valid to`, `Auto approval`, `Enabled`, `Required`, condition options `Is present` and `Contains`, person type options `Natural person` and `Legal person`. "Rule Name", "Rule Description", "Document", "eIDAS Attribute", "Condition", "Value", "Required" are kept. Owner to confirm; tests should follow the glossary labels.

**OP-16 Rule execution status labels and SIMPL-8226/AC2.** No UI labels are decided for rule execution statuses. Suggested: `Not executed`, `Running`, `Success`, `Rejected`, `Fault` (glossary calls IN_PROGRESS 'running' in prose, and SIMPL-8226/AC1's "IN PROGRESS" is shown as `Running`; owner to confirm). SIMPL-8226/AC2 says the button is hidden when "all the rules have terminated with SUCCESS or FAULT", which contradicts AC1 (FAULT = ERROR, D8). Suggested reading: hidden when no execution is FAULT (that is, all are SUCCESS or REJECTED).

**OP-17 Deleting a used rule (SIMPL-24262/AC1) vs D52 and D5.** The criterion says a rule linked to an existing request is deleted upon confirmation (requests keep a snapshot, D8). D52 and D5 answer 409 resourceInUse when a rule execution exists for the rule. Decisions win: the UI asks for confirmation, calls delete, and on 409 shows the problem detail and keeps the rule. A rule that is only snapshotted (no execution) is deleted.

**OP-18 Comments while not IN_PROGRESS / IN_REVIEW.** SIMPL-4655/AC1 and SIMPL-4690/AC1 allow comments on any request "not yet approved or rejected"; D10 narrows to IN_PROGRESS for the applicant and IN_REVIEW for the NOTARY (agrees with SIMPL-6283/AC6 and SIMPL-6284/AC8). Use D10.

**OP-19 Rich text.** SIMPL-4637, SIMPL-4655, SIMPL-4690 ask for rich text (eUI Discussion Thread). D25: plain text only, no markup. Use a plain text area.

**OP-20 Applicant MIME type for requested documents (SIMPL-4649/AC2).** The criterion asks for free-text MIME type per RFC 6838; D11 makes it a reference to the managed list. Use a select fed by `GET /v1/mimeTypes` (NOTARY may call it; `GET /mimeTypes/supported` is T2IAA_M only).

**OP-21 Who decided and approval details.** SIMPL-264/AC3, SIMPL-4637/AC1, SIMPL-4697/AC5, SIMPL-4699/AC3 ask for names or usernames of the deciding NOTARY; D35 drops them. Show only the date (`lastStatusUpdateTimestamp`). SIMPL-263/AC3 "submission date" has no field: show request date and last update date.

**OP-22 eIDAS document verification result (D69).** D69 says the NOTARY sees the signature verification result, but the API has no field for it yet (glossary: "none yet"). Suggested: show nothing until the contract carries it; no live criterion quotes a text.

**OP-23 Access for users with no Simpl role.** D14 lets a user with no role create a request (and the server then gives APPLICANT). The UI must not treat "no role" as access denied on the applicant pages, must skip the list call (403 for no role), and must refresh the token after create (0.1). Users with only an unrelated role (other1, SD_PUBLISHER) get 'Access denied'.

**OP-24 Both-role users and NOTARY landing.** D27 says a user with NOTARY and T2IAA_M reaches both areas; the landing page is not decided. Suggested: `/onboarding/administration` with navigation links to both areas (suggested link texts `Onboarding requests` and `Onboarding procedure templates`).

**OP-25 Logout.** SIMPL-22684/AC6 implies the user can log out; no text is quoted. Suggested header button `Log out` calling `keycloak.logout()` back to `/`.

**OP-26 Submit result status.** SIMPL-6284/AC3 says IN PROGRESS to IN REVIEW; D7 and D9 say EVALUATING when a rule must run, else IN_REVIEW. Show whatever the 200 response returns; suggested refresh while `Evaluating`.

**OP-27 Expiry and deletion of rejected requests.** An expired request shows status `Rejected` with cause `Closed due to inactivity` (D12). Rejected requests disappear after the retention period (D13); the UI simply no longer lists them.
