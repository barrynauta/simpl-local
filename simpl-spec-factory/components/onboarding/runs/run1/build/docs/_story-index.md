# Onboarding story index

Compact index of the 132 stories in build/input/specs/stories/, sorted by key. Quoted strings are verbatim from the stories, shown in single quotes. Retired or superseded stories per decisions.md D2 are flagged (D2 text is truncated in decisions.md: known retired are SIMPL-1152, SIMPL-6275, SIMPL-6619, SIMPL-6620; SIMPL-6275 AC2 message and AC4 status rule carry over into SIMPL-10821). Registration is Keycloak (D3), so the older registration-form stories are background only. Story criteria that conflict with decisions.md (submit 200 vs 204, 404 vs 403 for applicants, etc.) are indexed as written; decisions win.

## SIMPL-246 (UI) Onboarding administration dashboard - access granted
- AC1: Governance authority user opens login page of the onboarding site by clicking the Keycloak login button.
- AC2: User fills the login form (username and password).
- AC3: User with T2IAA_M role enters the administration panel.
- Notes: as of 30/06/2025 T2IAA_M can only reach the onboarding procedure pages /onboarding/administration/management/onboarding-procedures.

## SIMPL-255 (UI) Onboarding administration dashboard - access denied
- AC1: Governance authority user opens Keycloak login page by clicking the login button.
- AC2: User fills login form (username, password).
- AC3: User without T2IAA_M role is rejected from the administration panel.

## SIMPL-256 (UI) Dataspace participant user view resources/documentation
- AC1: Participant user on the public onboarding site sees a summary of the onboarding procedure.
- AC2: User sees a button to register on the public onboarding site.

## SIMPL-257 (UI) Applicant requests onboarding credentials
- AC1: Applicant can register a new account via standard Keycloak registration (non-eIDAS) and then successfully create an onboarding request. (Description only, no numbered ACs.)

## SIMPL-259 (UI) Applicant access to onboarding site - access denied
- AC1: User without account accessing the onboarding site is redirected to the Keycloak login page of the governance authority agent (Tier 1).
- AC2: Invalid credentials on Keycloak login are not authenticated.
- AC3: Applicant login is rejected.

## SIMPL-260 (UI) Applicant access to onboarding site - access granted
- AC1: User with account accessing the site is redirected to Keycloak login (Tier 1).
- AC2: Valid credentials authenticate successfully.
- AC3: Authenticated user accessing the site again is granted access and directed to the onboarding procedure form.

## SIMPL-261 (UI) User completes the onboarding request form
- AC1: Logged-in applicant opening the predefined onboarding request form sees all required fields clearly labelled and accessible.
- AC2: Valid input in all required fields and submit, request is submitted successfully.
- AC3: After successful submit, user is redirected automatically to the application status summary page.
- AC4: Status summary page lists the newly submitted request with relevant details.

## SIMPL-263 (UI) Applicant views 'in progress' onboarding request
- AC1: Logged-in applicant navigating to the request status summary page sees it.
- AC2: Status is clearly displayed as 'in progress'.
- AC3: Clicking request details or link shows additional info such as submission date.

## SIMPL-264 (UI) Applicant views 'approved' onboarding request
- AC1: Logged-in applicant sees the status summary page.
- AC2: After a NOTARY approved the request, the status shows 'approved'.
- AC3: Details show approval info such as name and role of approving user and timestamps (note D35: approver is not shown).

## SIMPL-266 (UI) Applicant views 'rejected' onboarding request
- AC1: Logged-in applicant sees the status summary page.
- AC2: After a NOTARY rejected the request, refreshing shows status 'rejected'.
- AC3: Details show the rejection reason given by the authority user and relevant timestamps.

## SIMPL-271 (UI) Admin dashboard without NOTARY role - access denied
- AC1: User without NOTARY role accessing the admin dashboard is redirected to Keycloak login (Tier 1).
- AC2: Valid credentials authenticate.
- AC3: Accessing the dashboard again is denied with an 'access denied' message saying the user lacks the necessary permissions.

## SIMPL-272 (UI) Admin dashboard with NOTARY role - access granted
- AC1: NOTARY user accessing the admin dashboard is redirected to Keycloak login.
- AC2: Valid credentials authenticate.
- AC3: Accessing again grants access to the main page or dashboard of the administration area.

## SIMPL-273 (UI) Admin dashboard NOTARY - no requests
- AC1: NOTARY sees a table with headings 'Status', 'Requester Email', 'Participant Type', 'Request Date'.
- AC2: With no requests, the table shows a message that no requests are available.
- Notes: D34 renames 'Requester email' column to 'Applicant email'.

## SIMPL-274 (UI) Admin dashboard NOTARY - requests present
- AC1: NOTARY sees headings 'Status', 'Requester Email', 'Participant Type', 'Request Date'.
- AC2: Rows show status (in progress/accepted/rejected), requester email, participant type, request date.
- AC3: Pagination lets the user view additional requests on each page.

## SIMPL-275 (UI) Admin dashboard NOTARY - requests ordering
- AC1: NOTARY sees options to sort by 'request date' or 'last update date'.
- AC2: Ascending direction sorts the list ascending by the chosen date column.
- AC3: Descending direction sorts descending.
- AC4: Sort order is kept consistently across pages.

## SIMPL-276 (UI) Admin dashboard NOTARY - requests filtering
- AC1: A filter section is available on the requests list.
- AC2: Filtering by status (e.g. 'in progress', 'accepted', 'rejected') shows only matching requests.
- AC3: Filtering by requester email shows only that requester's requests.
- AC4: Multiple filters combined (status and email) show only requests matching all.

## SIMPL-277 (UI) Admin dashboard NOTARY - request detail
- AC1: Each row of the requests table is clickable.
- AC2: Clicking a row navigates to the detail page of that request.
- AC3: Detail page shows requester email, participant type, request date and status.

## SIMPL-278 (UI) Admin dashboard NOTARY - approval and rejection
- AC1: On the request detail page two buttons labelled 'Approve' and 'Reject' are shown.
- AC2: Clicking 'Approve' prompts for confirmation before proceeding.
- AC3: Confirming approval processes it and updates the request status.
- AC4: Clicking 'Reject' prompts for confirmation.
- AC5: Confirming rejection processes it and updates the status.
- AC6: After either action, clear feedback confirms it and the detail page shows the updated status.

## SIMPL-1148 (UI) NOTARY views identity attributes for applicant
- AC1: NOTARY on a request not yet approved or rejected sees a paginated table of enabled identity attributes assignable by the applicant's participant type.
- AC2: Paging loads the next set of identity attributes.
- AC3: Each row shows Identity Attribute Identifier, Code, and a boolean for assignable to a participant's local role.

## SIMPL-1152 (UI) NOTARY selects identity attributes [RETIRED, D2: replaced by SIMPL-7929 and SIMPL-8228]
- AC1: Unselecting attributes sets their status to 'not selected'.
- AC2: Display reflects changes; only selected attributes shown as 'selected'.
- AC3: After (un)selecting and clicking 'Approve', the selected attributes are assigned to the applicant.

## SIMPL-2815 (UI) Improvement on applicant requests onboarding credentials (registration form, superseded by Keycloak per D3)
- AC1: Registration form shows inputs: Email, Organization name, Participant type, Surname, Name, Username, Password, Password confirmation.
- AC2: Validation: valid email; non-empty org, surname, name, username; participant type from combo (Consumer, Application Provider, Data Provider, Infrastructure Provider); password at least 8 chars, upper, lower, digit, special; confirmation matches.
- AC3: Submit shows a greetings page with the login credentials.
- AC4: Invalid value halts submission and displays an error message.
- AC5: Link on greetings page navigates to the application submission form.

## SIMPL-3910 (UI) [Improvement] Applicant requests onboarding credentials (registration form, superseded by Keycloak per D3)
- AC1: Form shows Email, Organization name, Participant type, Surname, Name, Username, Password, Password confirmation.
- AC2: Validation as SIMPL-2815, but password 10 to 64 chars, must not contain portions over 4 chars of email, org, surname, name or username, at least 1 upper, 1 lower, 1 digit, 1 special.
- AC3: Submit shows greetings page with login credentials.
- AC4: Invalid value halts submission with an error message.
- AC5: Greetings page link navigates to the application submission form.
- AC6: Until all fields are valid the 'Create Credentials' submit button is disabled.

## SIMPL-4637 (UI) Onboarding request summary page (applicant)
- AC1: Summary page shows participant type, status ('in progress', 'approved', 'rejected'), CSR link if approved and uploaded, managing authority username (if any), last update date, full list of additional documents.
- AC2: If approved and CSR uploaded, a link to download the credentials is shown.
- AC3: If rejected, the rejection reason is shown.
- AC4: A text input and submit button allow a rich text comment.
- AC5: Saved comment is shown below the request details with a timestamp.
- Notes: comment UI uses eUI Discussion Thread. D25: comments are plain text. D35: managing user not shown. D18: credential phase is out of scope.

## SIMPL-4649 (UI) NOTARY requests more documents
- AC1: NOTARY on a request not yet approved or rejected opens a form to specify additional documents.
- AC2: For each document enter expected mime type (RFC6838) and a description of its purpose.
- AC3: Form cannot be submitted while any field is empty.
- AC4: After submit, the request page shows a status update indicating additional documents are requested.

## SIMPL-4650 (UI) Applicant fills request for more documents
- AC1: Summary page shows a section with requested document descriptions and the upload form.
- AC2: List shows each requested document with expected mime type and comment.
- AC3: File picker only offers files of the expected mime type; unsupported uploads are not allowed.
- AC4: Successful upload shows upload date and attachment name.
- AC5: After all required documents are uploaded, user can submit them for review.
- AC6: Upload failure with correct mime type shows 'Error uploading file, try again'.

## SIMPL-4652 (UI) NOTARY views all documents of a request
- AC1: Request page has a section listing all attached documents.
- AC2: Download link or button downloads the document locally.
- AC3: Download is in original format with original contents.
- AC4: After review NOTARY can update status, write a comment, or ask for more documents.

## SIMPL-4653 (UI) Applicant views all documents of a request
- AC1: Summary page has a section listing all attached documents.
- AC2: Download link or button downloads the document.
- AC3: Download is original format and contents.

## SIMPL-4655 (UI) NOTARY writes comments
- AC1: On a request not yet approved or rejected, a comment box allows a rich text comment.
- AC2: NOTARY can type a comment.
- AC3: Submitting shows the comment below the box.
- AC4: Comment is saved and shown with timestamp and username.
- AC5: Comment history shows all comments by NOTARY users and the applicant.

## SIMPL-4690 (UI) Applicant writes comments
- AC1: On a request not yet approved or rejected, the summary page shows a comment box.
- AC2: Applicant can type a comment.
- AC3: Submit saves and shows it below the box.
- AC4: Comment shown with timestamp and username.
- AC5: Comment history shows own and NOTARY comments.

## SIMPL-4697 (UI) NOTARY writes a rejection cause
- AC1: On a request not yet approved or rejected, a 'Reject' button is shown.
- AC2: Clicking 'Reject' shows a text area for the rejection cause.
- AC3: NOTARY types the cause.
- AC4: Submitting saves the cause and status changes to 'Rejected'.
- AC5: Cause is shown on the request page with timestamp and username.

## SIMPL-4699 (UI) Applicant sees rejection cause
- AC1: Rejected request summary shows status 'Rejected'.
- AC2: A section shows the rejection cause written by the authority user.
- AC3: Section also shows timestamp and username of the rejecting user (D35: not shown).

## SIMPL-4746 (UI) Onboarding procedure templates summary page (T2IAA_M)
- AC1: Page is tabbed, one tab per participant type.
- AC2: Clicking a tab shows that type's onboarding procedure.
- AC3: Page offers an editing interface.
- AC4: Page offers a creation interface for new procedures.
- AC5: Each tab shows participant type name and procedure details such as required documents.

## SIMPL-4747 (UI) T2IAA_M creates a procedure template for a participant type
- AC1: Selecting a type with no procedure offers a creation interface.
- AC2: Creation lets the user define one or more required documents.
- AC3: Each document has a description (e.g. 'Business License', 'Proof of Identity').
- AC4: Each document has a MIME type per RFC2046 (e.g. 'application/pdf', 'image/jpeg').
- AC5: Saving stores the procedure, associated with the participant type.
- AC6: New procedure shows on the summary page under its type tab.
- AC7: Summary shows each document's description and MIME type.

## SIMPL-5114 (API) Management API for onboarding procedure template
- AC1: T2IAA_M GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} returns 200 with template details.
- AC2: T2IAA_M PUT /onboardingProcedureTemplates/{id} with payload returns 200 with updated template.
- AC3: T2IAA_M DELETE /onboardingProcedureTemplates/{id} returns 204, template removed.
- AC4: T2IAA_M POST /onboardingProcedureTemplates returns 201 with created template.
- AC5: T2IAA_M GET /onboardingProcedureTemplates returns 200 with list of all templates with onboardingProcedureTemplateId.
- AC6: Without T2IAA_M any method on /onboardingProcedureTemplates returns 403 with insufficient-permissions error.

## SIMPL-5115 (API) Management API for mime types
- AC1: T2IAA_M GET /mime-type/{id} returns 200 with mime type details.
- AC2: T2IAA_M PUT /mime-type/{id} returns 200 with updated mime type.
- AC3: T2IAA_M DELETE /mime-type/{id} returns 204.
- AC4: T2IAA_M POST /mime-type returns 201 with created mime type.
- AC5: T2IAA_M GET /mime-type returns 200 with list of all mime types.
- AC6: Without T2IAA_M any /mime-type call returns 403 with insufficient-permissions error.
- Notes: legacy path; OpenAPI paths bind (D1).

## SIMPL-5123 (API) Creating an onboarding request
- AC1: Applicant POST /onboarding-request with template actualized with proper documents returns 201.
- AC2: (struck through in source) Missing required documents returns 400 naming the missing documents.
- AC3: Created request is stored with correct status, linked to participant type and the applicant credentials.
- Notes: template selected by participant type. Legacy path; D14 uses POST /tier1/v2/onboardingRequests.

## SIMPL-5152 (API) Adding a comment to an onboarding request
- AC1: Applicant or NOTARY PATCH /onboarding-request/{id}/comment with valid id and comment returns 200.
- AC2: Comment is added and visible on the request.
- AC3: Unauthorized user returns 403.
- AC4: Invalid or unknown id returns 404.
- AC5: Empty or null comment returns 400 with message that comment is required.
- AC6: Comment timestamp = now, author = caller username, content = body; ordered newest first.
- AC7: Applicant commenting on a request not their own returns 403 (D6: 404).

## SIMPL-5190 (API) NOTARY requests additional documents
- AC1: NOTARY POST /onboarding-request/{id}/document with valid payload; empty or null payload returns 400 'payload is required'.
- AC2: Payload not valid JSON returns 400, payload malformed.
- AC3: Each requested document specifies mimeType (RFC6838) and description.
- AC4: Missing mimeType returns 400, mimeType field required.
- AC5: Missing description returns 400, description field required.
- AC6: Invalid mimeType value returns 400, mimeType value invalid.
- AC7: After success, the new document appears in the request's documents.
- AC8: Unresolvable document template returns 404, document template not found.
- AC9: Unexpected error returns 500, unexpected error occurred.

## SIMPL-5193 (API) Applicant adds document
- AC1: Applicant with a request not yet approved or rejected (precondition).
- AC2: POST /onboarding-request/{id}/document with valid payload submits documents.
- AC3: Payload not valid JSON returns 400, malformed.
- AC4: Each document has mimeType and content fields.
- AC5: Missing mimeType returns 400, mimeType required.
- AC6: Missing content returns 400, content required.
- AC7: Invalid mimeType (not RFC6838) returns 400.
- AC8: Content not matching mimeType (e.g. PDF as image/jpeg) returns 400, content does not match mime type.
- AC9: After success, document appears in the request.
- AC10: Re-uploading an already uploaded document succeeds.
- AC11: Upload to a request not the caller's returns 403 (D6: 404).
- Notes: D11 binds the upload as PATCH .../documents with id, filename, content (base64).

## SIMPL-5236 (API) Management API for onboarding request
- AC1: Applicant GET /onboarding-request/{id} returns 200 with details.
- AC2: NOTARY or applicant PATCH /onboarding-request/{id} returns 200 with updated request.
- AC3: NOTARY DELETE /onboarding-request/{id} returns 204.
- AC4: Applicant POST /onboarding-request returns 201 with created request.
- AC5: NOTARY GET /onboarding-request returns 200 with all requests.
- AC6: Applicant GET /onboarding-request returns 200 with only own requests.
- AC7: User with neither role, any call returns 403 insufficient permissions.
- AC8: Applicant on a request not theirs returns 403 (D6: 404).

## SIMPL-5504 (API) NOTARY approves an onboarding request
- AC1: NOTARY POST /onboarding-request/{id}/approve on status new (= IN_REVIEW, D7) returns 200, status becomes approved.
- AC2: Without NOTARY returns 403.
- AC3: Already approved or rejected returns 400 (D5: 409).
- AC4: Unknown id returns 404.
- AC5: Once approved no further status changes; response 200.

## SIMPL-5505 (API) NOTARY rejects an onboarding request
- AC1: NOTARY POST /onboarding-request/{id}/reject with rejection cause on status new returns 200, status rejected, cause recorded.
- AC2: Missing rejection cause returns 400.
- AC3: Without NOTARY returns 403.
- AC4: Already rejected or approved returns 400 (D5: 409).
- AC5: Unknown id returns 404.
- AC6: Once rejected no further status changes; response 200.

## SIMPL-5691 (API) Expiration timeframe on procedure template
- AC1: T2IAA_M GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} returns 200.
- AC2: T2IAA_M PUT /onboardingProcedureTemplates/{id} returns 200 with updated template.
- AC3: DELETE with no related validation rule, document template, identity attribute or onboarding requests returns 204.
- AC4: POST /onboardingProcedureTemplates returns 201.
- AC5: GET /onboardingProcedureTemplates returns 200 with list.
- AC6: Without T2IAA_M any call returns 403.
- AC7: DELETE when related entities exist returns 409, template not removed.
- Notes: default expiration per participant type; after expiry the request is rejected. D12: integer 1 to 1000 plus unit HOUR, DAY or YEAR; 0 refused with 400.

## SIMPL-5693 (API) Expiration timeframe on onboarding request
- AC1: NOTARY or applicant PATCH /onboarding-request/{id} returns 200 with updated request.
- AC2: NOTARY GET /onboarding-request returns 200 with all requests.
- AC3: Applicant GET /onboarding-request returns only own requests.
- AC4: Neither role returns 403.
- AC5: Applicant on another's request returns 403 (D6: 404).

## SIMPL-5698 (UI) Applicant creates and submits an onboarding request
- AC1: Selecting a participant type fills the form dynamically from that type's procedure template.
- AC2: Submitting with the template's documents creates and stores the request.
- AC3: Missing required documents blocks submission.
- AC4: Successful submit shows a confirmation that the request was created and submitted.
- AC5: Missing template or load error shows 'No onboarding procedure is defined for the selected participant type at the moment' and halts submission.

## SIMPL-6248 (API) Automatic rejection of stale onboarding requests
- AC1: Background job runs periodically (configurable cron) and finds IN PROGRESS requests with no state change before expiry; expiry = last state change + expiration_timeframe (seconds).
- AC2: Matching requests move to REJECTED.
- AC3: Job adds a rejection cause saying the request was closed due to inactivity.
- AC4: No concurrent runs of the same job in a cluster.
- AC5: Job failure logs an ERROR-level message with error details.
- Notes: D12 and E6 replace seconds with number plus unit and env ONBOARDING_EXPIRY_JOB_INTERVAL (PT5M), ONBOARDING_EXPIRY_HOUR_LENGTH.

## SIMPL-6270 (API) NOTARY requests a revision
- AC1: NOTARY POST /onboarding-request/{id}/request-revision on IN REVIEW returns 200, status becomes IN PROGRESS.
- AC2: Status other than IN REVIEW returns 400 'operation is not allowed' (D5: 409).
- AC3: Caller without NOTARY returns 401 (D5: 403).
- AC4: Already approved or rejected returns 400 (D5: 409).
- AC5: Unknown id returns 404.

## SIMPL-6273 (API) Onboarding request state machine
- AC1: Approve (SIMPL-5504), reject (5505), submit (6284), request revision (6270) all validate transitions via the state machine.
- AC2: System records the timestamp of the latest state change.
- Notes: states per D7: IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED.

## SIMPL-6275 (API) Applicant submits for review [RETIRED, D2: replaced by SIMPL-10821; AC2 message and AC4 status rule carry over]
- AC1: APPLICANT POST /onboarding-request/{id}/submit on IN PROGRESS with all mandatory docs returns 204, status IN REVIEW (D9: 200 with body).
- AC2: Missing mandatory documents returns 400, error field 'Missing mandatory documents'. (Carries over.)
- AC3: Status not IN PROGRESS returns 400, error 'Operation not permitted'.
- AC4: Not IN PROGRESS, adding documents or comments returns 400, error 'Operation Not Permitted'. (Status rule carries over.)
- AC5: Without APPLICANT role returns 403, error 'Operation not permitted'.
- AC6: Already approved or rejected returns 400, 'Operation not permitted'.
- AC7: Unknown id returns 404, error 'Onboarding request does not exist'.

## SIMPL-6283 (UI) NOTARY asks for revision
- AC1: On request detail page with status IN REVIEW, a 'Request Revision' button is shown.
- AC2: Clicking prompts for confirmation.
- AC3: Confirming processes it and updates the status.
- AC4: Clear feedback and updated status on the detail page.
- AC5: Not IN REVIEW, 'Request Revision' is visible but disabled.
- AC6: Not IN REVIEW, NOTARY cannot add comments or request new documents.

## SIMPL-6284 (UI) Applicant submits for review
- AC1: On summary page with status IN PROGRESS a 'Submit' button is shown.
- AC2: Clicking 'Submit' prompts for confirmation.
- AC3: Confirming moves status from IN PROGRESS to IN REVIEW.
- AC4: Clear feedback and updated status on the detail page.
- AC5: Missing mandatory documents, 'Submit' visible but disabled.
- AC6: In IN PROGRESS the applicant sees the request's expiration date and the need to submit.
- AC7: Not IN PROGRESS, 'Submit' visible but disabled.
- AC8: Not IN PROGRESS, comment and document upload sections disabled.

## SIMPL-6362 (API) NOTARY retries FAULT validation rules
- AC1: NOTARY, request IN REVIEW with rules in ERROR, POST /onboardingRequests/{id}/evaluateFaultRules returns 204, status becomes EVALUATING.
- AC2: No rule executions in FAULT, returns 400 'Validation rule executions in FAULT status not found'.

## SIMPL-6364 (API) Content check validation rules on templates
- AC1: T2IAA_M GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules returns all content rules of the template.
- AC2: POST .../validationRules with ruleType DOCUMENT_CONTENT_CHECK and required params returns 201, rule created.
- AC3: PUT .../validationRules/{validationRuleId} with required params returns 200, rule updated.
- AC4: PUT with invalid params returns 400.
- AC5: PUT changing rule type away from DOCUMENT_CONTENT_CHECK returns 400.
- AC6: Without T2IAA_M, GET, POST, PUT on .../validationRules return 403.
- Notes: D22 validationUri must be https, no user info, host on ONBOARDING_VALIDATION_ALLOWED_HOSTS, else 400.

## SIMPL-6620 (API) Event log for status changes [RETIRED, D2]
- AC1: Every status change by a party inserts a STATUS CHANGED event in the event log table.

## SIMPL-7923 (UI) Content check rules on template (T2IAA_M)
- AC1: Read-only template screen, Rules tab with no rules shows 'No rules have been created'.
- AC2: With rules, the tab lists existing rules.
- AC3: No document templates, the tab says no rules can be created if there are no documents.
- AC4: With a document template, an 'Edit Rules' button enters editor mode.
- AC5: In edit mode a button creates a new Content Check Rule.
- AC6: Create section has inputs: rule name, description, document template, enabled, required, autoapprove flags, HTTP endpoint of external validation service.
- AC7: With rules, 'Edit Rules' shows update form; all fields editable except rule type.
- AC8: 'Save Changes' updates existing rules and creates new ones.

## SIMPL-7924 (API) Applicant submits with validation rules
- AC1: APPLICANT, request IN PROGRESS with a rule on an uploaded document, POST /onboardingRequests/{id}/submit returns 200, status EVALUATING.
- AC2: Document with linked rules updated, submit returns 204 and EVALUATING (D9: 200 with body).
- AC3: Not IN PROGRESS returns 400 'Operation not permitted' (D5: 409).
- AC4: Disabled rule on the template is not linked to the request documents at creation and is not evaluated.

## SIMPL-7928 (API) T2IAA_M selects identity attributes for a template
- AC1: GET /onboardingProcedureTemplates/{id}/identityAttributes on a new template returns 200 with empty list.
- AC2: PUT /onboardingProcedureTemplates/{id}/identityAttributes with non-empty list returns 204; only given attributes stay linked, others unlinked.
- AC3: PUT with invalid or unknown attribute codes returns 400 problem-details naming the invalid value.
- AC4: PUT with malformed body (missing fields, wrong types, bad JSON) returns 400 problem-details.
- AC5: Without T2IAA_M PUT returns 403 problem-details.

## SIMPL-7929 (API) NOTARY selects identity attributes before approval (replaces SIMPL-1152)
- AC1: NOTARY GET /onboardingRequests/{id}/identityAttributes, not customized, returns 200 with template's attributes.
- AC2: PUT /onboardingRequests/{id}/identityAttributes with non-empty list returns 204; only those linked.
- AC3: GET after customization returns 200 with the explicitly selected attributes.
- AC4: PUT with empty list returns 204; no attributes associated.
- AC5: PUT with codes invalid for the dataspace returns 400, body type '/error/invalid-identity-attribute'.
- AC6: Without NOTARY PUT returns 403.
- Notes: D17 PUT allowed only while IN_REVIEW (409 otherwise, 404 unknown request).

## SIMPL-8226 (UI) NOTARY retries failed rules
- AC1: Request IN REVIEW with errored rule executions, Documents tab shows 'Retry Failed Rules'; clicking returns status to EVALUATING and failed rules to 'IN PROGRESS'.
- AC2: All rules SUCCESS or FAULT, no 'Retry Failed Rules' button.
- AC3: No rules on the request documents, no 'Retry Failed Rules' button.

## SIMPL-8227 (UI) T2IAA_M selects identity attributes for a template
- AC1: New template, Identity Attributes tab shows empty list and an 'Edit Attributes' button.
- AC2: Clicking 'Edit Attributes' shows empty list and an 'Add Attribute' button.
- AC3: 'Add Attribute' opens a pop-up to choose dataspace-defined attributes.
- AC4: Selecting and clicking add closes pop-up and adds them; SAVE confirms.
- AC5: Trash icon plus SAVE unlinks attributes and returns to read-only state with 'Edit attributes' button.

## SIMPL-8228 (UI) NOTARY selects identity attributes before approval (replaces SIMPL-1152)
- AC1: Recap tab of a new request shows an overview of the template's default attributes.
- AC2: Identity Attributes tab 'Add Attribute' opens a pop-up listing dataspace attributes not yet assigned.
- AC3: User can select and add a new attribute.
- AC4: SAVE persists the new attribute list on the request.
- AC5: Trash icon plus SAVE removes an attribute from the request.
- AC6: Approving an IN REVIEW request with no attributes shows a pop-up warning the participant will be onboarded without identity attributes.
- AC7: Approving with disabled attributes shows 'Attributes X, Y, Z are no longer valid for this data space. Do you wish to continue without these attributes'.

## SIMPL-8410 (API) Add 'name' attribute to document templates
- AC1: T2IAA_M creating a template via PUT /onboarding-template/{participantType} can set a name per document template, stored with the description.
- AC2: Updating via PUT /onboarding-template/{participantType} can change the name.
- AC3: GET /onboarding-template/{participantType} returns the name of each document template.
- Notes: name is required; shown in the rule creation dropdown instead of the description. Legacy paths; OpenAPI binds.

## SIMPL-8499 (API) Composite validation rules on templates
- AC1: T2IAA_M GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules shows composite rules.
- AC2: POST .../validationRules with ruleType COMPOSITE and at least two child rules returns 201.
- AC3: PUT .../validationRules/{validationRuleId} with valid params (at least two children) returns 200.
- AC4: PUT with invalid params returns 400.
- AC5: POST or PUT of COMPOSITE with fewer than two child rules returns 400.
- AC6: PUT changing rule type away from COMPOSITE returns 400.
- AC7: Without T2IAA_M, GET, POST, PUT return 403.

## SIMPL-8500 (UI) Composite validation rules on template
- AC1: Rules tab lists rules; composite rules expand to show child rules.
- AC2: Clicking a composite rule title shows its detail preview with children.
- AC3: 'Edit rules' lets the user edit the composite header: name, description, enabled, required, autoapprove flags.
- AC4: Edit icon on a child shows it in edit mode; side menu highlights the selected rule.
- AC5: Add child rule allows type PRESENCE, CONTENT or COMPOSITE.
- AC6: Trash icon prompts to confirm child removal.
- AC7: Presence rule validation error at any level (name, description, validation interval, document template) is highlighted, save disabled.
- AC8: Content rule error (also external validation endpoint) highlighted, save disabled.
- AC9: Composite rule error (or fewer than two children) highlighted, save disabled.
- AC10: At configured maximum nesting level, cannot add a child rule.
- AC11: No errors, 'Save Changes' persists and returns to read-only.
- AC12: Creating a COMPOSITE rule shows inputs for name, description, enabled, required, autoapprove flags.

## SIMPL-8887 (UI) Add 'name' attribute to document templates
- AC1: Documents tab of a template: creating document templates shows a mandatory name input per template.
- AC2: Updating a document template allows modifying the mandatory name.
- AC3: Document template list shows the name of each.

## SIMPL-9745 (API) Time unit for template expiration timeframe
- AC1: T2IAA_M POST /onboardingTemplates/{participantTypeId} with timeUnit and expirationTimeFrame returns 201 with both in body. Now POST /onboardingProcedureTemplates.
- AC2: PUT /onboardingTemplates/{participantTypeId} with timeUnit returns 200 with both. Now /onboardingProcedureTemplates/{onboardingProcedureTemplateId}.
- AC3: GET /onboardingTemplates/{participantTypeId} returns 200 with both. Now GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}.
- Notes: units HOURS, DAYS, YEARS (D12: HOUR, DAY, YEAR; integer 1 to 1000).

## SIMPL-9746 (UI) Time unit for template expiration timeframe
- AC1: Configuring a new template, clicking 'Define Onboarding Procedure' shows a mandatory select for time unit (HOURS, DAYS).
- AC2: Clicking save stores the template with the selected timeframe.
- AC3: Procedure details page shows the timeframe with its time unit.
- Notes: D12 units HOUR, DAY, YEAR, number 1 to 1000.

## SIMPL-10115 (API) Background deletion of rejected requests
- AC1: Job runs periodically (configurable cron), finds REJECTED requests with no state change for a configurable time.
- AC2: Matching requests are deleted with comments, uploaded documents and the user's temporary credentials.
- AC3: No concurrent runs in a cluster.
- AC4: Job failure logs an ERROR-level message.
- Notes: E6 ONBOARDING_RETENTION_PERIOD (P30D), ONBOARDING_RETENTION_JOB_INTERVAL (PT1H). D13 governs deletion.

## SIMPL-10510 (API) Presence check validation rules on templates
- AC1: T2IAA_M GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules lists the template rules.
- AC2: POST .../validationRules with ruleType DOCUMENT_PRESENCE_CHECK and required params returns 201.
- AC3: PUT .../validationRules/{validationRuleId} with valid params returns 200.
- AC4: PUT with invalid params returns 400.
- AC5: PUT changing ruleType away from presence check returns 400.
- AC6: Without T2IAA_M, GET, POST, PUT return 403.

## SIMPL-10511 (UI) Presence check rules on template
- AC1: Rules tab with no rules shows 'No rules have been created'.
- AC2: With rules, lists them.
- AC3: No document templates, message that no rules can be created without documents.
- AC4: With a document template, 'Edit Rules' button enters editor mode.
- AC5: 'Edit Rules' shows a button to create a new Presence Check Rule.
- AC6: Create section: rule name, description, document template, enabled, required, autoapprove flags.
- AC7: 'Edit Rules' with rules shows update form; all fields editable except rule type.
- AC8: 'Save Changes' updates existing and creates new rules.

## SIMPL-10611 (API) Evaluate rule results and set request status
- AC1: All rules SUCCESS, none auto-approval, NOTARY GET /onboardingRequests/{id} returns 200 with status IN REVIEW ('Evaluation Success').
- AC2: All rules SUCCESS and at least one auto-approval, status APPROVED ('Automatic Approval').
- AC3: Some rules in ERROR, status IN REVIEW ('Evaluation Error').
- AC4: Some non-required rules REJECTED, status IN REVIEW ('Evaluation Error').
- AC5: A required rule REJECTED, status IN PROGRESS ('Temporarily Reject').
- Notes: D8 precedence and states NOT_EXECUTED, IN_PROGRESS, SUCCESS, REJECTED, FAULT.

## SIMPL-10820 (API) Applicant re-submits with validation rules
- AC1: IN PROGRESS after rejection, document with linked rules updated, POST /onboardingRequests/{id}/submit returns 204, status EVALUATING (D9: 200 with body).
- AC2: IN PROGRESS after rejection, a document finished rule validation with ERROR or FAULT, submit returns 204, EVALUATING.
- AC3: IN PROGRESS after rejection, all documents SUCCESS and none updated, submit returns 204, IN REVIEW.
- AC4: Not IN PROGRESS returns 400 'Operation not permitted' (D5: 409).

## SIMPL-10821 (API) Applicant submits without validation rules (replaces SIMPL-6275)
- AC1: New request IN PROGRESS, no rules on its documents, POST /onboardingRequests/{id}/submit returns 204, status IN REVIEW (D9: 200 with body).
- AC2: Not IN PROGRESS returns 400 'Operation not permitted' (D5: 409).
- Notes: per D2 also inherits SIMPL-6275 AC2 'Missing mandatory documents' and AC4 status rule (no documents or comments outside IN PROGRESS).

## SIMPL-12206 (API) Background job aborts evaluation stuck in EVALUATING
- AC1: Job runs periodically per configured interval.
- AC2: Request in EVALUATING beyond configured maximum time moves to IN REVIEW; incomplete rules marked ERROR.
- AC3: Job failure rolls back incomplete operations; retried next run.
- Notes: E6 ONBOARDING_EVALUATION_TIMEOUT (PT15M), ONBOARDING_STUCK_JOB_INTERVAL (PT5M).

## SIMPL-13256 (UI) NOTARY understands revision step for extra documents
- AC1: Adding a document request on an IN REVIEW request, the popup says an explicit revision is needed, e.g. 'Make sure to click the "Request review" button to allow the applicant to upload this document.'
- AC2: Added document request on IN REVIEW shows the same message next to the document in the list.
- AC3: Document request in a status other than IN REVIEW shows a message that the applicant has not uploaded the document.

## SIMPL-13257 (UI) Applicant understands upload after revision request
- AC1: Additional document requested and request IN REVIEW, page shows a message that upload is possible only after review completes.
- AC2: Request IN PROGRESS, no message, applicant can upload the new document.

## SIMPL-15909 (UI) Registration field validation refinement (Keycloak registration, D3)
- AC1: Registration form shows Email, Password, Password confirmation, First Name, Last Name.
- AC2: Email required, valid, 1 to 255 chars; password 10 to 64, 1 upper, 1 lower, 1 special, not containing username, not equal to email; confirmation matches; first and last name required, max 64.
- AC3: Valid submit shows the organisation and participant selection page.

## SIMPL-18234 (UI) T2IAA_M fills application instructions on template
- AC1: Template creation page shows a non-mandatory multiline textarea for application instructions.
- AC2: Saving stores the template with instructions.
- AC3: Template update page shows the same non-mandatory textarea.
- AC4: Saving update stores the instructions.
- AC5: On update page, documents or rules tab shows warning 'Make sure the application instructions info accurately explains the required documents and rules defined in this section.'
- AC6: Template detail page shows filled application instructions.

## SIMPL-18235 (API) Application instructions on template
- AC1: T2IAA_M POST /onboardingProcedureTemplates with non-empty applicationInstructions saves it.
- AC2: POST with empty applicationInstructions saves with property empty.
- AC3: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} with non-empty applicationInstructions updates it.
- AC4: PUT with empty applicationInstructions empties the property.
- AC5: PUT with applicationInstructions longer than 2000 characters returns 400.
- Notes: field applicationInstructions, max 2000 chars; plain text (D25).

## SIMPL-18329 (UI) Applicant reads application instructions
- AC1: APPLICANT opening the onboarding request page sees the template's application instructions when filled.

## SIMPL-18603 (UI) Registration flow without greetings page (Keycloak registration, D3)
- AC1: Form shows Email, Organization name, Participant type (combo: Consumer, Application Provider, Data Provider, Infrastructure Provider), Surname, Name, Username, Password, Password confirmation.
- AC2: Email valid, max 255; org, surname, name, username required, max 255; type required; password 10 to 64, upper, lower, digit, special, no substring over 4 chars of other fields; confirmation matches.
- AC3: Valid submit completes registration and redirects to the login page; user logs in to reach the request submission form.
- AC4: The greetings page is no longer shown.
- AC5: Empty or invalid fields keep 'Create Credentials' disabled and show field-level errors.

## SIMPL-18671 (UI) Participant detail page, assign attributes (IATTR_M, other component)
- AC1: IATTR_M on participant details clicks 'Edit Attributes', sees empty list and 'Add Attribute' button.
- AC2: 'Add Attribute' opens a pop-up with dataspace attributes.
- AC3: Select and add closes pop-up and adds; SAVE confirms.
- AC4: Trash icon plus SAVE unlinks; section returns read-only with 'Edit attributes' button.
- Notes: participant management page, not the onboarding request.

## SIMPL-18911 (UI) Prevent deletion of document template linked to a rule
- AC1: T2IAA_M deleting a document template linked to a validation rule sees a message that it cannot be deleted because it is linked to one or more validation rules.

## SIMPL-19809 (API) Applicant reads application instructions
- AC1: APPLICANT GET /onboardingRequests/{onboardingRequestId} with template instructions filled returns 200 with non-empty 'applicationInstructions'.
- AC2: Instructions not filled, 200 and the response has no 'applicationInstructions' field.

## SIMPL-19832 (other) NOTARY e-mailed when request status changes
- AC1: Applicant submits and status ends in IN REVIEW (after rule evaluation if rules exist), NOTARY gets an e-mail with organisation name, new status, creation date, link to the request.
- AC2: Status automatically APPROVED, NOTARY gets an e-mail with the same info.
- Notes: IN REVIEW subject '[Applicant Organisation Name] - Onboarding Request Ready for Review'; body 'Dear [FirstName], The onboarding request for [Applicant Organisation Name], created on [Onboarding Request Creation Date] is ready for review. To review the request, open the following link: [Link to Onboarding Request] Thank you'. Auto-approved subject '[Applicant Organisation Name] - Onboarding Request Automatically Approved'; body same but '... has been automatically approved.' D20: SMTP, sent after commit, 3 retries.

## SIMPL-19833 (other) Applicant e-mailed when request status changes
- AC1: NOTARY approves (APPROVED), applicant gets e-mail with organisation name, new status, creation date, link.
- AC2: Automatically approved (APPROVED), same e-mail.
- AC3: NOTARY rejects (REJECTED), same e-mail.
- AC4: NOTARY requests revision (IN PROGRESS), same e-mail.
- AC5: Automatically temporarily rejected (IN PROGRESS), same e-mail.
- AC6: Request expires, e-mail about deletion with organisation name, new status, creation date.
- Notes: AC1-5 subject '[Applicant Organisation Name] - Onboarding Request [New Status]', body 'Dear [FirstName], Your onboarding request for [Applicant Organisation Name], created on [Onboarding Request Creation Date] has been updated to [New Status]. To review the request, open the following link: [Link to Onboarding Request] Thank you'. AC6 subject '[Applicant Organisation Name] - Onboarding Request Deleted', body '... has been deleted due to inactivity. To start a new onboarding application, open the following link: [Link to Onboarding Request] Thank you'. D12 changes AC6 to announce a rejection.

## SIMPL-20243 (UI) Applicant uploads and reads eIDAS document
- AC1: Template has an eIDAS document template, opening the request shows the eIDAS document input in the documents list.
- AC2: Logged in via eIDAS and request IN PROGRESS, an enabled 'Retrieve My eIDAS Data' button shows.
- AC3: Clicking 'Retrieve My eIDAS Data' fetches eID info in background and 'View My eIDAS Data' appears.
- AC4: 'View My eIDAS Data' opens a pop-up with the eIDAS attributes shared at login.
- AC5: Logged in without eIDAS (GET /user), the eIDAS document shows note 'Only users authenticated via eIDAS can upload this document.'
- AC6: Error on 'Retrieve My eIDAS Data' API call shows an error message.
- AC7: Error on 'View My eIDAS Data' API call shows an error message.

## SIMPL-20249 (API) Applicant uploads eIDAS document
- AC1: APPLICANT logged in via eIDAS, POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on eIDAS document returns 204; document fetched from Tier1 auth provider and raw content stored.
- AC2: Not logged in via eIDAS returns 409, title 'Only users authenticated via eIDAS can upload this document'.
- AC3: Document not of type eIDAS returns 400, title 'This operation is allowed only on a document of type eIDAS'.
- AC4: Without APPLICANT role returns 403.
- AC5: Not authenticated returns 401.
- Notes: eIDAS user detected by token claim authProvider = EIDAS (E1); stub GET /t1auth/eidas/{userId} (E6).

## SIMPL-20250 (UI) T2IAA_M creates and updates eIDAS rules
- AC1: eIDAS login enabled, Rules tab 'Edit Rules' then 'Add Rules' shows a dropdown with 'eIDAS rule'.
- AC2: No eIDAS document template, 'eIDAS rule' not clickable and under 'eIDAS document' label shows 'Please create an eIDAS document template to enable eIDAS rules'.
- AC3: With eIDAS document template, 'eIDAS rule' is clickable.
- AC4: Create form: 'Rule Name' (required, max 255), 'Rule Description' (required, max 500), 'Document' (prefilled eIDAS template), 'Valid From' (required), 'Valid To', 'Applicable To' radio 'Natural Person'/'Legal Person', 'eIDAS Attribute' dropdown, 'Condition' ('IS PRESENT' or 'CONTAINS'), 'Value' (required only for CONTAINS), 'enabled', 'Autoapprove', 'Required' checkboxes.
- AC5: All required fields valid, 'Save Changes' becomes active.
- AC6: Editing an existing eIDAS rule with valid data enables 'Save Changes'.
- AC7: Clicking enabled 'Save Changes' saves the rule.
- AC8: eIDAS login disabled, dropdown lacks 'eIDAS rule'.
- AC9: Deployment docs of the frontend name the property to enable eIDAS login; default disabled.

## SIMPL-20251 (API) eIDAS rules on templates
- AC1: eIDAS enabled, T2IAA_M POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules with ruleType EIDAS and valid body returns 201 with rule details; rule added.
- AC2: PUT .../validationRules/{validationRuleId} on existing eIDAS rule with valid eIDAS params returns 200.
- AC3: PUT changing rule type away from eIDAS returns 400 'The rule type cannot be modified'.
- AC4: Without T2IAA_M, GET, POST, PUT return 403.
- AC5: Not authenticated returns 401.
- AC6: eIDAS login disabled, POST EIDAS rule returns 403 'eIDAS Login feature disabled'.
- AC7: Backend deployment docs name the eIDAS enable property; default disabled.
- Notes: body: personType (NATURAL_PERSON or LEGAL_PERSON), eIDASAttribute, condition (IS_PRESENT or CONTAINS), conditionValue (required if CONTAINS), ruleType EIDAS, name (max 255), description (max 500), documentTemplate, ValidSince (required date), ValidTo, required, forApproval, active. D24: OpenAPI names bind: eidasAttribute, eidasAttributeCondition, eidasAttributeValue, eidasPersonType, validSince, validTo. E6 ONBOARDING_EIDAS_ENABLED default true in build.

## SIMPL-20516 (UI) T2IAA_M manages eIDAS document on template
- AC1: eIDAS enabled, 'Edit Documents' then 'Add Documents' shows dropdown with 'eIDAS document'.
- AC2: Creating an 'eIDAS Document' shows form: 'Document Name' prefilled 'eIDAS Document', 'Document Description' prefilled 'eIDAS Document. Upload your eID identity', 'Mandatory' toggle default false, read-only 'Document Type' 'eIDAS'.
- AC3: Once an eIDAS document is saved ('Save Changes'), 'eIDAS Document' item is disabled with message 'Only one eIDAS document is allowed for each onboarding procedure template'.
- AC4: eIDAS disabled, 'eIDAS document' not visible in the 'Add Documents' dropdown.
- AC5: Frontend deployment docs name the eIDAS enable property; default disabled.

## SIMPL-20517 (UI) Document template types on template
- AC1: 'Edit Documents' then 'Add Documents' shows a dropdown with at least default item 'User Upload'.
- Notes: types UPLOAD (always) and EIDAS_REMOTE_FETCH (only if eIDAS enabled); OpenAPI enum binds.

## SIMPL-20519 (API) eIDAS document template on templates
- AC1: eIDAS enabled, POST /onboardingProcedureTemplates with one documentTemplate of type EIDAS returns 201, created with EIDAS type.
- AC2: POST with more than one EIDAS document template returns 409 'There can be only one document template of type eIDAS for each onboarding template'.
- AC3: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} adding a second EIDAS template returns 409 with the same message.
- AC4: eIDAS disabled, POST with EIDAS document template returns 403 'eIDAS Login feature disabled'.
- AC5: eIDAS disabled (story text says enabled), PUT with new EIDAS template returns 403 'eIDAS Login feature disabled'.
- AC6: Backend deployment docs name the eIDAS property; default disabled.
- Notes: document templates have no own API; created and updated with the template.

## SIMPL-20532 (API) Document template types on templates
- AC1: POST /onboardingProcedureTemplates with type per documentTemplate returns 201, created with that type.
- AC2: POST with type null returns 201, type UPLOAD (default).
- AC3: POST with invalid type returns 400, document template type invalid.
- AC4: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} adding new documentTemplates with type returns 200.
- AC5: PUT changing type of an existing documentTemplate returns 400, type cannot be updated.
- AC6: PUT with type null returns 400, type missing.
- AC7: PUT with invalid type returns 400, type invalid.
- Notes: allowed types UPLOAD and EIDAS (EIDAS only if feature enabled).

## SIMPL-20596 (API) Read eIDAS attributes of uploaded eIDAS document
- AC1: APPLICANT who uploaded, GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes returns 200 with attribute name and value list.
- AC2: NOTARY, same call returns 200 with the applicant's attributes.
- AC3: APPLICANT, not uploaded, returns 400 'eIDAS attributes are available only after the upload of an eIDAS document'.
- AC4: NOTARY, not uploaded, returns 400 with the same message.
- AC5: APPLICANT on a document not in their request returns 403 (D6: 404).
- AC6: APPLICANT or NOTARY on a non-eIDAS document returns 400 'eIDAS attributes are available only on documents of type eIDAS'.
- AC7: Other role returns 403.
- AC8: Not authenticated returns 401.

## SIMPL-20623 (API) Background evaluation of eIDAS rules
- AC1: Condition 'IS PRESENT', attribute present in uploaded eIDAS document, on submit rule evaluated async with outcome SUCCESS.
- AC2: 'IS PRESENT', attribute absent, outcome REJECTED.
- AC3: 'CONTAINS', attribute value contains conditionValue, SUCCESS.
- AC4: 'CONTAINS', value does not contain conditionValue, REJECTED.
- AC5: Unexpected error during evaluation, outcome ERROR.
- Notes: examples eIDASAttribute=emailAddress IS PRESENT; Nationality CONTAINS 'IT'.

## SIMPL-20636 (API) eIDAS applicant retrieves prefill data
- AC1: eIDAS natural person, GET /v1/user/onboardingData body has first and last name.
- AC2: Natural person who shared e-mail, body has e-mail address.
- AC3: Legal person, body has organisation name from eIDAS 'Legal Name'.
- AC4: Legal person who shared legal e-mail, body has Legal Email Address.
- AC5: Legal person with natural-person representative shared, body has representative first and last name.
- AC6: Legal person without legal e-mail but representative e-mail shared, body has representative e-mail.
- Notes: mapping natural: first name, family name, e-mail; legal: representative names, legal or representative e-mail, Legal Entity Name.

## SIMPL-20637 (API) List eIDAS attributes
- AC1: T2IAA_M, eIDAS enabled, GET /eidasAttributes returns all attributes; each has eIDAS URI, URI friendly name, human readable name, personType (NATURAL_PERSON or LEGAL_PERSON), category (MANDATORY_MDS, OPTIONAL_MDS, COMMON, SECTOR_SPECIFIC).
- AC2: Without T2IAA_M returns 403.
- AC3: Not authenticated returns 401.
- AC4: eIDAS disabled returns 403 'eIDAS Login feature disabled'.
- AC5: Backend deployment docs name the property; default disabled.

## SIMPL-21599 (UI) NOTARY views eIDAS attributes
- AC1: Applicant uploaded eIDAS document, NOTARY on request details sees it in the list, clicks 'View eIDAS Data', pop-up shows the shared eIDAS attributes.

## SIMPL-21602 (API) eIDAS applicant creates onboarding request (AC1 to AC4 deprecated by SIMPL-22924, AC5 by SIMPL-22677)
- AC1: [deprecated] eIDAS natural person, no request, no roles, no pending role requests, POST v2/onboardingRequests with org name and type returns 201; names and e-mail from eIDAS; APPLICANT role assigned.
- AC2: [deprecated] eIDAS legal person, 201; names and e-mail from legal identity (legal e-mail over representative).
- AC3: [deprecated] Missing field in both request and eIDAS returns 400 naming what is missing.
- AC4: [deprecated] Field not matching eIDAS returns 400 naming the mismatch.
- AC5: [deprecated] Already has a request returns 409, only one request per applicant.
- AC6: Role other than APPLICANT returns 403.
- AC7: Not authenticated returns 401.
- AC8: Pending open role requests returns 403.
- Notes: path is /tier1/v2/onboardingRequests (D14).

## SIMPL-21608 (UI) Applicant creates or resumes after eIDAS login (AC1, AC2 deprecated by SIMPL-22684)
- AC1: [deprecated] eIDAS enabled, public onboarding page shows 'Login with eIDAS'.
- AC2: [deprecated] Clicking 'Login with eIDAS' redirects to eIDAS login.
- AC3: After eIDAS login, redirect to new request creation page with form for first name, last name, email, organisation name, participant type.
- AC4: Applicant with an existing request is redirected after eIDAS login to the request details page.
- AC5: Non-eIDAS user navigating to the new creation page is redirected to their request.
- AC6: Creation page calls GET v1/user/onboardingData; form prefilled and API data not editable.
- AC7: Submit calls POST tier1/v2/onboardingRequests and redirects to the new request.
- Notes: public page /onboarding/application/info. eIDAS feature disabled by default in frontend.

## SIMPL-22405 (API) Update expirationTimeframe and credentialId
- AC1: NOTARY PATCH /onboardingRequests/{onboardingRequestId} with any of expirationTimeframe, expirationTimeframeTimeUnit, credentialId returns 200 with full request; only given fields change.
- AC2: APPLICANT owner PATCH with credentialId returns 200 with full request.
- AC3: NOTARY with invalid values (negative, wrong enum, invalid Base58BTC) returns 400, nothing changes.
- AC4: NOTARY body with none of the supported fields returns 400.
- AC5: NOTARY with id not a valid UUID returns 400.
- AC6: APPLICANT owner with invalid credentialId returns 400.
- AC7: APPLICANT sending expirationTimeframe or unit returns 400.
- AC8: APPLICANT body without credentialId returns 400.
- AC9: APPLICANT with invalid UUID returns 400.
- AC10: APPLICANT on another's request returns 400 (D6: 404).
- AC11: APPLICANT with unknown valid UUID returns 400 to prevent enumeration (D6: 404).
- AC12: NOTARY with unknown UUID returns 404.
- AC13: Not authenticated returns 401.
- AC14: Without NOTARY or APPLICANT returns 403.
- Notes: expirationTimeframe integer max 1000 (D12: min 1), unit HOUR, DAY, YEAR; credentialId = Base58BTC of SHA-384 of certificate. Replaces PATCH .../expirationTimeframe.

## SIMPL-22676 (UI) Applicant manages multiple onboarding requests
- AC1: No prior requests, 'Access Onboarding Portal' on /onboarding/application/info then login redirects to /onboarding/application/onboarding-requests with message 'There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info.' and a create button.
- AC2: With prior requests, list page shows create button, paginated list with columns Request Status, Organisation Name, Participant Type, Request Date, Last change date, Actions; filter by status and organisation name; sort by organisation name, request date, last change date.
- AC3: Eye icon in Actions opens /onboarding/application/onboarding-requests/{onboardingRequestId}.
- AC4: Legacy /onboarding/application/additional-request redirects to /onboarding/application/onboarding-requests.
- AC5: Detail page for a request not owned or not existing shows a no-permission page.
- AC6: Creating a new request redirects to its detail page.

## SIMPL-22677 (API) Applicant manages multiple onboarding requests (deprecates SIMPL-21602 AC5, SIMPL-22686 AC3)
- AC1: Keycloak-registered applicant with requests, POST v2/onboardingRequests with an organisation name not matching (case-insensitive) others returns 201, added to their list.
- AC2: Organisation name matching (case-insensitive) one of theirs returns 409, cannot create multiple requests with same organisation name.
- Notes: D15 caps at ONBOARDING_MAX_REQUESTS_PER_APPLICANT (10), 409 beyond.

## SIMPL-22684 (UI) Applicant creates or resumes after Keycloak registration (deprecates SIMPL-21608 AC1, AC2)
- AC1: Public onboarding page shows 'Access the onboarding portal' button.
- AC2: Clicking it redirects to the Keycloak login page with login, register and external IdP (eIDAS) link if configured.
- AC3: Register shows Keycloak form: username, first name, last name, email, password.
- AC4: Terms and conditions enabled in Keycloak (termsText, acceptTerms customised), form shows them and acceptance is required.
- AC5: Completing registration redirects to the new request creation page.
- AC6: Logging out and back in with new credentials redirects to the creation page.
- AC7: Creation page shows form for organisation name and participant type.
- AC8: Submit calls POST tier1/v2/onboardingRequests and redirects to the new request.
- AC9: Form not filled, submit button disabled.

## SIMPL-22686 (API) Keycloak-registered applicant creates request (AC3 deprecated by SIMPL-22677)
- AC1: Keycloak-registered, no request, no roles, no pending role requests, POST v2/onboardingRequests with organisation name and participant type returns 201; APPLICANT role assigned; Keycloak profile linked to request.
- AC2: Missing participant type or organisation name returns 400 naming the field.
- AC3: [deprecated] Already has a request returns 409.
- AC4: Role other than APPLICANT returns 403.
- AC5: Not authenticated returns 401.
- AC6: Pending open role requests returns 403.
- Notes: check via GET /onboardingRequests/{id} that applicant info is in the response. D14 creation rules; E6 stub /usersroles/roleRequests.

## SIMPL-22924 (API) eIDAS applicant creates request without prefill checks (deprecates SIMPL-21602 AC1 to AC4)
- AC1: eIDAS user, no request, no roles, no pending requests, POST v2/onboardingRequests with org name and type returns 201; firstName, lastName, emailAddress in body ignored; APPLICANT assigned.
- AC2: Missing participant type or organisation name returns 400 naming what is missing.
- AC3: Organisation name not matching eIDAS identity, request is still created with the given name.

## SIMPL-23296 (API) Applicant retrieves basic user info
- AC1: Authenticated GET /user returns 200 with first name, last name, email, roles, authentication provider (EIDAS or SIMPL_AUTH).
- AC2: Not authenticated returns 401.
- AC3: Backend or network error returns 500.
- Notes: E1 authProvider claim; absent means SIMPL_AUTH.

## SIMPL-23302 (UI) Remove applicant info fields from creation form
- AC1: New applicant via 'Access Onboarding Portal' and Keycloak or external IdP registration sees creation form with only participant type and organization name; no first name, last name, email.
- AC2: Submitting links the applicant information to the request automatically.

## SIMPL-23304 (UI) Deprecate legacy request creation page
- AC1: Public onboarding page shows 'Access the onboarding portal' regardless of eIDAS setting.
- AC2: Not logged in, legacy /onboarding/application/request redirects to Keycloak login.
- AC3: Applicant with a past request, legacy route redirects to their request details.
- AC4: Applicant without a request, legacy route redirects to the new creation page.
- Notes: replaces 'Register for this dataspace' button (SIMPL-256) and legacy form (SIMPL-257).

## SIMPL-23307 (API) Create request by referencing the template
- AC1: APPLICANT POST v2/onboardingRequests with a template link returns 201; request linked to that template; participant type ignored when template id given.
- AC2: Invalid template id returns 400.

## SIMPL-24176 (API) Prevent deleting a document template linked to a rule
- AC1: T2IAA_M PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} omitting a document template used by a rule returns 422, document cannot be deleted because it is used by a validation rule.

## SIMPL-24262 (UI) Delete a validation rule used by existing requests (deprecates SIMPL-11766 AC3)
- AC1: Rules tab in edit mode, trash icon on a rule linked to an existing request shows a confirmation popup; confirming deletes the rule.

## SIMPL-24263 (API) Delete a validation rule used by existing requests
- AC1: T2IAA_M DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} on a rule in use deletes it physically; existing requests keep a snapshot.
- AC2: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules omitting an in-use rule deletes it; requests keep the snapshot.
- AC3: OpenAPI docs and error codes updated to the new behaviour.

## SIMPL-24267 (API) Search requests by organisation name
- AC1: APPLICANT GET /onboardingRequests?organization={organizationName} returns 200 with own requests whose organisation name contains the query (case-insensitive).
- AC2: NOTARY same call returns 200 with all matching requests.

## SIMPL-24268 (UI) NOTARY sees organisation name in list and details
- AC1: NOTARY list (onboarding/administration) has an 'Organisation name' column and a filter on it.
- AC2: Details page (onboarding/administration/{onboardingRequestId}) shows the organisation name.

## SIMPL-24269 (other) Delete applicant account only after final rejection (deprecates temporary-credentials part of SIMPL-10115 AC2)
- AC1: Retention job deleting a REJECTED request whose applicant has other pending requests deletes only the request data, not the account.
- AC2: Applicant has no other pending requests, job deletes the request and the applicant account.
- Notes: pending = any open request in any status except those being deleted. D13.

## SIMPL-24271 (UI) Do not prefill organisation name (deprecates SIMPL-21608 AC6)
- AC1: Opening the creation page does NOT call GET v1/user/onboardingData; form not prefilled; organisation name typed manually.

## SIMPL-24286 (UI) Create request by referencing the template id
- AC1: No templates defined, creation page shows 'The onboarding application has not been configured yet. Please try again later' and no form.
- AC2: With templates, form lists only participant types with an active template (from GET /onboardingTemplates).
- AC3: Create button sends POST v2/onboardingRequests with template id instead of participant type id.

## SIMPL-24290 (API) Applicant fetches procedure templates
- AC1: APPLICANT GET v1/onboardingProcedureTemplates returns 200 with the list of templates.

## SIMPL-31016 (UI) NOTARY views contact e-mail
- AC1: NOTARY on details page (identity-provider/onboarding-requests/{onboardingRequestId}) sees the applicant's contact e-mail.

## SIMPL-31018 (UI) Applicant deletes a request
- AC1: Owner, status 'IN PROGRESS', 'IN REVIEW' or 'EVALUATING', details page (application/onboarding-requests/{onboardingRequestId}) shows enabled 'Delete' button.
- AC2: Status 'APPROVED' or 'REJECTED', 'Delete' disabled.
- AC3: Clicking 'Delete' shows modal 'You are about to delete this onboarding request for the organisation {organizationName}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?'
- AC4: Confirm calls DELETE v1/onboardingRequests/{onboardingRequestId} and redirects to the request list.
- AC5: Cancel or dismiss keeps the request and stays on details page.

## SIMPL-31019 (UI) NOTARY deletes a request
- AC1: Status 'APPROVED' or 'REJECTED', details page (identity-provider/onboarding-requests/{onboardingRequestId}) shows enabled 'Delete'.
- AC2: Other status, 'Delete' disabled.
- AC3: REJECTED, clicking shows 'You are about to delete a rejected onboarding request for the organisation {organizationName}. Do you wish to proceed?'
- AC4: APPROVED, clicking shows 'You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {organizationName} will keep operating in the data space. Do you wish to proceed?'
- AC5: Confirm calls DELETE /onboardingRequests/{onboardingRequestId} and redirects to the request list.
- AC6: Cancel or dismiss keeps the request and stays on details page.

## SIMPL-31308 (UI) Applicant provides organisation contact e-mail
- AC1: Creation page (/onboarding/application/create-onboarding-request) shows mandatory 'Organization contact email' input with tooltip 'This email will be used to contact your organisation once onboarded, and can differ from your own account email.'
- AC2: All mandatory fields valid including contact e-mail, 'Submit' becomes enabled.

## SIMPL-31459 (API) Applicant provides organisation contact e-mail
- AC1: APPLICANT POST /tier1/v2/onboardingRequests with valid contactEmail returns 201; persisted and echoed in the response.
- AC2: Missing contact e-mail returns 400.
- AC3: Invalid contact e-mail returns 400.

## SIMPL-31472 (API) Contact e-mail in request details
- AC1: NOTARY or APPLICANT GET /tier1/onboardingRequests/{onboardingRequestId} returns the contact e-mail.

## SIMPL-31473 (API) Contact e-mail in request list
- AC1: NOTARY or APPLICANT GET /v1/onboardingRequests, each listed request contains its contact e-mail.

## SIMPL-31476 (UI) Applicant views contact e-mail
- AC1: Applicant details page (onboarding/onboarding-requests/{onboardingRequestId}) shows the contact e-mail under label 'Organisation contact email'.

## SIMPL-31514 (API) NOTARY deletes a request
- AC1: NOTARY DELETE v1/onboardingRequests/{onboardingRequestId}, status 'APPROVED', returns 204; request, comments, rule results, documents deleted; participant stays active.
- AC2: Status 'REJECTED' returns 204; request and documents deleted.
- AC3: Status neither, returns 409, not deleted.
- AC4: Unknown id returns 404.
- AC5: Without NOTARY returns 403, not deleted.
- AC6: Not authenticated returns 401.

## SIMPL-31515 (API) Applicant deletes a request
- AC1: Owner, status 'IN PROGRESS', 'IN REVIEW' or 'EVALUATING', DELETE v1/onboardingRequests/{onboardingRequestId} returns 204; request, comments, rule results, documents deleted.
- AC2: Status 'APPROVED' returns 409, not deleted.
- AC3: Status 'REJECTED' returns 409, not deleted.
- AC4: Not owner returns 403 (D6: 404), not deleted.
- AC5: Unknown id returns 404.
- AC6: Without APPLICANT returns 403.
- AC7: Not authenticated returns 401.

## SIMPL-31516 (other) Business log on deletions
- AC1: NOTARY deletes a request, business log with request id, organisation name, participant type, creation date, linked participant id if approved; operation ONBOARDING_REQUEST_DELETED.
- AC2: APPLICANT deletes own request, same log, ONBOARDING_REQUEST_DELETED.
- AC3: APPLICANT account deletion completed in background, log with account id, operation APPLICANT_ACCOUNT_DELETED.
- AC4: Account deletion removes each request in background, log per request (id, organisation, type, creation date), ONBOARDING_REQUEST_DELETED.
- Notes: after SIMPL-33480 operation names are lower case. D29: JSON line to stdout, logger 'business', fields timestamp, businessOperation, actorType, actorUsername, onboardingRequestId.

## SIMPL-32181 (other) Business log on status changes (deprecates SIMPL-6619, SIMPL-6620)
- AC1: APPLICANT creates a request, business log with request id, organisation name, participant type, applicant account id, actor USER; operation ONBOARDING_REQUEST_CREATED.
- AC2: Status change from the UI, log with request id, organisation, type, user id, previous and new status, actor USER; ONBOARDING_REQUEST_STATUS_CHANGE.
- AC3: Status change by the evaluation engine or jobs, log with request id, organisation, type, previous and new status, actor SYSTEM; ONBOARDING_REQUEST_STATUS_CHANGE.
- Notes: no comments in business logs; event_log table removed.

## Quoted strings

UI labels, buttons, messages and error texts, verbatim, with source.

Buttons and labels
- 'Approve', 'Reject': SIMPL-278 AC1 to AC5; 'Reject' also SIMPL-4697 AC1, AC2; 'Approve' SIMPL-1152 AC3
- 'Create Credentials': SIMPL-3910 AC6, SIMPL-18603 AC5
- 'Request Revision': SIMPL-6283 AC1 to AC5
- 'Submit': SIMPL-6284 AC1 to AC7, SIMPL-31308 AC2
- 'Edit Rules': SIMPL-7923 AC4, AC5, AC7; SIMPL-10511 AC4, AC5, AC7; SIMPL-8500 AC3 ('Edit rules'); SIMPL-20250 AC1, AC8
- 'Save Changes': SIMPL-7923 AC8, SIMPL-10511 AC8, SIMPL-8500 AC11, SIMPL-20250 AC5 to AC7, SIMPL-20516 AC3
- 'Retry Failed Rules': SIMPL-8226 AC1 to AC3
- 'Edit Attributes', 'Add Attribute': SIMPL-8227 AC1 to AC3, SIMPL-8228 AC2, AC3, SIMPL-18671 AC1, AC2; 'Edit attributes' SIMPL-8227 AC5, SIMPL-18671 AC4
- 'SAVE': SIMPL-8227 AC4, AC5; SIMPL-8228 AC4, AC5; SIMPL-18671 AC3, AC4
- 'Define Onboarding Procedure': SIMPL-9746 AC1
- 'Add Rules', 'eIDAS rule': SIMPL-20250 AC1 to AC3, AC8
- 'eIDAS document' (label): SIMPL-20250 AC2, SIMPL-20516 AC1, AC4
- 'Rule Name', 'Rule Description', 'Document', 'Valid From', 'Valid To', 'Applicable To', 'Natural Person', 'Legal Person', 'eIDAS Attribute', 'Condition', 'IS PRESENT', 'CONTAINS', 'Value', 'enabled', 'Autoapprove', 'Required': SIMPL-20250 AC4
- 'Edit Documents', 'Add Documents': SIMPL-20516 AC1, AC3, AC4; SIMPL-20517 AC1
- 'eIDAS Document', 'Document Name', 'Document Description', 'Mandatory', 'Document Type', 'eIDAS': SIMPL-20516 AC2
- 'eIDAS Document. Upload your eID identity' (prefilled description): SIMPL-20516 AC2
- 'User Upload': SIMPL-20517 AC1
- 'Retrieve My eIDAS Data', 'View My eIDAS Data': SIMPL-20243 AC2 to AC4, AC6, AC7
- 'View eIDAS Data': SIMPL-21599 AC1
- 'Login with eIDAS': SIMPL-21608 AC1, AC2 (deprecated)
- 'Access the onboarding portal': SIMPL-22684 AC1, AC2, SIMPL-23304 AC1; 'Access Onboarding Portal': SIMPL-22676 AC1, AC2, SIMPL-23302 AC1
- 'Register for this dataspace' (legacy, removed): SIMPL-23304 notes
- 'Delete': SIMPL-31018 AC1 to AC3, SIMPL-31019 AC1 to AC3
- 'Organization contact email': SIMPL-31308 AC1
- 'Organisation contact email': SIMPL-31476 AC1
- 'Organisation name' (column): SIMPL-24268 AC1
- Table headings 'Status', 'Requester Email', 'Participant Type', 'Request Date': SIMPL-273 AC1, SIMPL-274 AC1 (D34: 'Applicant email')
- Sort options 'request date', 'last update date': SIMPL-275 AC1 to AC4
- List columns Request Status, Organisation Name, Participant Type, Request Date, Last change date, Actions: SIMPL-22676 AC2
- Status labels 'in progress', 'approved', 'rejected', 'accepted': SIMPL-263, 264, 266, 274, 276, 4637 AC1; 'Rejected': SIMPL-4697 AC4, SIMPL-4699 AC1 (D28 fixed labels: 'In progress', 'Evaluating', 'In review', 'Approved', 'Rejected')
- 'not selected', 'selected': SIMPL-1152 AC1, AC2 (retired)
- Example document descriptions 'Business License', 'Proof of Identity'; MIME examples 'application/pdf', 'image/jpeg': SIMPL-4747 AC3, AC4

UI messages
- 'access denied': SIMPL-271 AC3
- 'Error uploading file, try again': SIMPL-4650 AC6
- 'No onboarding procedure is defined for the selected participant type at the moment': SIMPL-5698 AC5
- 'No rules have been created': SIMPL-7923 AC1, SIMPL-10511 AC1
- 'Attributes X, Y, Z are no longer valid for this data space. Do you wish to continue without these attributes': SIMPL-8228 AC7
- 'Make sure to click the "Request review" button to allow the applicant to upload this document.': SIMPL-13256 AC1, AC2
- 'Make sure the application instructions info accurately explains the required documents and rules defined in this section.': SIMPL-18234 AC5
- 'Only users authenticated via eIDAS can upload this document.': SIMPL-20243 AC5
- 'Please create an eIDAS document template to enable eIDAS rules': SIMPL-20250 AC2
- 'Only one eIDAS document is allowed for each onboarding procedure template': SIMPL-20516 AC3
- 'There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info.': SIMPL-22676 AC1
- 'The onboarding application has not been configured yet. Please try again later': SIMPL-24286 AC1
- 'You are about to delete this onboarding request for the organisation {organizationName}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?': SIMPL-31018 AC3
- 'You are about to delete a rejected onboarding request for the organisation {organizationName}. Do you wish to proceed?': SIMPL-31019 AC3
- 'You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {organizationName} will keep operating in the data space. Do you wish to proceed?': SIMPL-31019 AC4
- 'This email will be used to contact your organisation once onboarded, and can differ from your own account email.': SIMPL-31308 AC1 (tooltip)

API error messages and values
- 'Missing mandatory documents': SIMPL-6275 AC2 (carries over to SIMPL-10821)
- 'Operation not permitted': SIMPL-6275 AC3, AC5, AC6; SIMPL-7924 AC3; SIMPL-10820 AC4; SIMPL-10821 AC2
- 'Operation Not Permitted': SIMPL-6275 AC4
- 'Onboarding request does not exist': SIMPL-6275 AC7
- 'Validation rule executions in FAULT status not found': SIMPL-6362 AC2
- '/error/invalid-identity-attribute' (problem type): SIMPL-7929 AC5
- 'Only users authenticated via eIDAS can upload this document': SIMPL-20249 AC2 (error title, 409)
- 'This operation is allowed only on a document of type eIDAS': SIMPL-20249 AC3 (error title, 400)
- 'The rule type cannot be modified': SIMPL-20251 AC3
- 'eIDAS Login feature disabled': SIMPL-20251 AC6, SIMPL-20519 AC4, AC5, SIMPL-20637 AC4
- 'There can be only one document template of type eIDAS for each onboarding template': SIMPL-20519 AC2, AC3
- 'eIDAS attributes are available only after the upload of an eIDAS document': SIMPL-20596 AC3, AC4
- 'eIDAS attributes are available only on documents of type eIDAS': SIMPL-20596 AC6
- Business operations 'ONBOARDING_REQUEST_DELETED', 'APPLICANT_ACCOUNT_DELETED': SIMPL-31516; 'ONBOARDING_REQUEST_CREATED', 'ONBOARDING_REQUEST_STATUS_CHANGE': SIMPL-32181

E-mail subjects and bodies
- '[Applicant Organisation Name] - Onboarding Request Ready for Review': SIMPL-19832 AC1
- '[Applicant Organisation Name] - Onboarding Request Automatically Approved': SIMPL-19832 AC2
- '[Applicant Organisation Name] - Onboarding Request [New Status]': SIMPL-19833 AC1 to AC5
- '[Applicant Organisation Name] - Onboarding Request Deleted': SIMPL-19833 AC6
- Bodies: see SIMPL-19832 and SIMPL-19833 Notes.

## UI routes

Paths of UI pages mentioned in the stories.
- /onboarding/administration/management/onboarding-procedures: T2IAA_M procedure template pages (SIMPL-246)
- onboarding/administration: NOTARY request list (SIMPL-24268 AC1)
- onboarding/administration/{onboardingRequestId}: NOTARY request details (SIMPL-24268 AC2)
- identity-provider/onboarding-requests/{onboardingRequestId}: NOTARY request details (SIMPL-31016, SIMPL-31019)
- /onboarding/application/info: public onboarding home page (SIMPL-21608, SIMPL-22676, SIMPL-22684, SIMPL-23302, SIMPL-23304)
- /onboarding/application/onboarding-requests: applicant request list (SIMPL-22676 AC1, AC2, AC4)
- /onboarding/application/onboarding-requests/{onboardingRequestId}: applicant request details (SIMPL-22676 AC3, AC5); written 'application/onboarding-requests/{onboardingRequestId}' in SIMPL-31018 and 'onboarding/onboarding-requests/{onboardingRequestId}' in SIMPL-31476
- /onboarding/application/create-onboarding-request: new request creation page (SIMPL-31308 AC1)
- /onboarding/application/additional-request: legacy, redirects to request list (SIMPL-22676 AC4)
- /onboarding/application/request: legacy creation page, redirects (SIMPL-23304 AC2 to AC4)
- Keycloak login and registration pages: external (SIMPL-22684, D3)
