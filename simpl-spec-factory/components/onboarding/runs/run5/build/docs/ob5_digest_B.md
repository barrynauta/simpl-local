# Onboarding story digest B

## SIMPL-255 [UI] created 2024-04-30: Onboarding administration dashboard - access denied
AC1: Governance authority user reaches the Keycloak login page of the public dataspace onboarding site by clicking the login button.
AC2: User fills the login form with username and password.
AC3: User without "T2IAA_M" role is rejected from the administration panel of the Public Dataspace Onboarding Site.

## SIMPL-259 [UI] created 2024-04-30: Applicant user without account accesses Public Dataspace Onboarding Site - access denied
AC1: Applicant user without a governance authority account accessing the Public Dataspace Onboarding Site is redirected to the Keycloak login page of the governance authority agent (Tier 1).
AC2: Entering invalid login credentials on the Keycloak login page does not authenticate.
AC3: Applicant user login is rejected.

## SIMPL-263 [UI] created 2024-04-30: Applicant views "in progress" onboarding request
AC1: Logged-in applicant navigating to the onboarding request status summary page sees that page.
AC2: The status is clearly displayed as "in progress".
AC3: For an "in progress" request, clicking the request details or associated link shows additional info such as submission date.

## SIMPL-268 [UI] created 2024-04-30: Applicant with "approved" onboarding request downloads credentials archive
AC1: When the request was approved by a NOTARY user, the onboarding request status summary page shows a button or link labeled "Download Credentials Archive" next to the approved request.
AC2: Clicking "Download Credentials Archive" immediately starts download of a compressed archive containing the credentials.
AC3: Extracting the archive yields all required credentials and related files.

## SIMPL-273 [UI] created 2024-04-30: Onboarding administration dashboard for NOTARY role - no requests
AC1: NOTARY user on the onboarding administration dashboard sees a table with headings "Status", "Requester Email", "Participant Type", "Request Date".
AC2: With no onboarding requests, the table shows a message that no requests are available.
NOTES: List is paginated; statuses in progress/accepted/rejected.

## SIMPL-276 [UI] created 2024-04-30: Onboarding administration dashboard for NOTARY role - requests filtering
AC1: NOTARY user on the dashboard requests table sees a filter section.
AC2: Filtering by a status (e.g. "in progress", "accepted", "rejected") shows only matching requests.
AC3: Filtering by requester email shows only requests from that email.
AC4: Multiple filters at once (status and requester email) show only requests matching all criteria.

## SIMPL-1148 [UI] created 2024-06-28: NOTARY views Identity Attributes for applicant participant
AC1: NOTARY viewing an onboarding request page not yet approved or rejected sees a paginated table of enabled Identity Attributes assignable to the applicant, driven by the applicant's selected Participant Type.
AC2: Navigating pagination loads and displays the next set of assignable Identity Attributes.
AC3: Each row shows Identity Attribute Identifier, Code, and a boolean indicator whether the attribute is assignable to a participant's local role.

## SIMPL-3910 [UI] created 2024-08-26: [Improvement] Applicant requests onboarding credentials (registration form password rules)
AC1: Registration form shows input fields: Email; Organization name; Participant type; Surname; Name; Username; Password; Password confirmation.
AC2: Field rules: Email valid email format; Organization name length > 0; Participant type selected from a combo box of "Consumer", "Application Provider", "Data Provider", "Infrastructure Provider"; Surname, Name, Username length > 0; Password must match confirmation. Password rules: at least 10 chars; at most 64 chars; must not contain portions longer than 4 chars of Email, Organization name, Surname, Name, Username; at least 1 uppercase (A-Z); at least 1 lowercase (a-z); at least 1 digit (0-9); at least 1 special character from (!"#$%&'(){*}+,-./:;<=>?@[]^_`\{|}~). Password confirmation must match password.
AC3: Submitting the form shows a greetings page displaying the login credentials.
AC4: Submitting any value not following the format halts submission and displays an error message.
AC5: Greetings page shows login credentials and a link that navigates to the application (onboarding request) submission form.
AC6: Until all fields hold valid data the "Create Credentials" submit button is disabled.

## SIMPL-4649 [UI] created 2024-09-13: Governance Authority requests more documents for an onboarding request
AC1: NOTARY on a not yet approved/rejected request page, when requesting additional documents, sees a form to specify the additional documents.
AC2: For each document, NOTARY can enter the expected mime type (RFC6838) and a description of the document purpose.
AC3: Submission is not permitted if any field is empty.
AC4: After successful submission, the request info page shows a status update indicating additional documents are requested.

## SIMPL-4653 [UI] created 2024-09-13: Applicant views all documents attached to an onboarding request
AC1: Applicant on the onboarding request summary page sees a section listing all documents attached to the request.
AC2: Applicant can click a download link or button to download a document locally.
AC3: Downloaded document is in its original format with original contents.

## SIMPL-4697 [UI] created 2024-09-16: Governance Authority writes a rejection cause when rejecting an onboarding request
AC1: NOTARY on a not yet approved/rejected request page sees a "Reject" button.
AC2: Clicking "Reject" shows a text box or text area for the rejection cause.
AC3: NOTARY can type the rejection cause.
AC4: NOTARY can save/submit the cause and the request status changes to "Rejected".
AC5: The rejection cause is saved and displayed on the request info page with a timestamp and the NOTARY's username.

## SIMPL-4747 [UI] created 2024-09-16: Governance Authority creates an onboarding procedure template for a participant type
AC1: T2IAA_M user on the onboarding procedures summary page, selecting a participant type with no procedure, gets a creation interface for a new onboarding procedure.
AC2: Creation interface allows defining one or more required documents.
AC3: Each document has a description of what it must contain (e.g. "Business License", "Proof of Identity").
AC4: Each document has a selectable MIME type per RFC2046 (e.g. "application/pdf", "image/jpeg").
AC5: After defining mandatory documents, the system saves the procedure associated with the selected participant type.
AC6: After creation, the procedure is displayed on the onboarding procedures summary page under the corresponding participant type tab.
AC7: Summary page shows each document's description and MIME type.

## SIMPL-5123 [API] created 2024-09-23: Creating an onboarding request
AC1: POST "/onboarding-request" with the onboarding procedure template actualized with proper documents returns 201 Created.
AC2: (Struck through in the story, i.e. withdrawn) POST "/onboarding-request" missing required documents of the template returns 400 Bad Request with an error message about missing or incomplete documents.
AC3: Successful POST "/onboarding-request" creates the request in the database with correct status, associated with the participant type and temporary credentials.
NOTES: Template selection is driven by the participant type chosen when creating the temporary credentials.

## SIMPL-5193 [API] created 2024-09-24: Applicant adds document
AC1: Precondition: applicant logged in with a not yet approved or rejected onboarding request.
AC2: Applicant can POST to "/onboarding-request/{id}/document" with a valid payload to submit documents.
AC3: Payload that is not valid JSON returns 400 Bad Request with a message that the payload is malformed.
AC4: Each document object has "mimeType" and "content" (actual document content) fields.
AC5: Missing "mimeType" returns 400 Bad Request with message that the "mimeType" field is required.
AC6: Missing "content" returns 400 Bad Request with message that the "content" field is required.
AC7: Invalid "mimeType" (not RFC6838) returns 400 Bad Request with message that the "mimeType" value is invalid.
AC8: "content" not matching "mimeType" (e.g. PDF with "image/jpeg") returns 400 Bad Request with message that content does not match the specified mime type.
AC9: After successful upload, retrieving the onboarding request shows the document added.
AC10: Re-uploading an already uploaded document is allowed.
AC11: Uploading to a request not related to the user returns 403 Forbidden with message that the user lacks permission to upload documents for this onboarding request.

## SIMPL-5504 [API] created 2024-10-01: Governance Authority approves an onboarding request
AC1: NOTARY POST "/onboarding-request/{id}/approve" on a request with status new returns 200 OK and request becomes approved.
AC2: Non-NOTARY user approving returns 403 Forbidden.
AC3: Approving an already approved or rejected request returns 400 Bad Request.
AC4: Non-existent ID on POST "/onboarding-request/{id}/approve" returns 404 Not Found.
AC5: Once approved, no further status changes can be made; response status code is 200 OK.

## SIMPL-5691 [API] created 2024-10-04: Governance Authority sets expiration timeframe for onboarding procedure template (template CRUD)
AC1: T2IAA_M GET "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}" returns 200 OK with template details.
AC2: T2IAA_M PUT "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}" with required payload returns 200 OK with updated template.
AC3: T2IAA_M DELETE "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}" with no related entities in "Validation rule", "Document template", "Identity attribute", or "Onboarding requests" returns 204 No Content and removes the template.
AC4: T2IAA_M POST "/onboardingProcedureTemplates" with required parameters returns 201 Created with the new template.
AC5: T2IAA_M GET "/onboardingProcedureTemplates" returns 200 OK with list of all templates with their "onboardingProcedureTemplateId".
AC6: Without T2IAA_M role, any GET, POST, PUT or DELETE on "/onboardingProcedureTemplates" endpoints returns 403 Forbidden with insufficient permissions error message.
AC7: T2IAA_M DELETE on a template with related entities ("Validation rule", "Document template", "Identity attribute", "Onboarding requests") returns 409 Conflict and the template is not removed.
NOTES: Expiration timeframe is a default per participant type; after it expires the onboarding request is rejected.

## SIMPL-6248 [API] created 2024-10-16: Automatic rejection of stale onboarding requests
AC1: Background service runs periodically (frequency configurable via cron expression) and finds requests in IN PROGRESS with no state change before expiry. Expiry = last state change time + onboarding request "expiration_timeframe" (seconds).
AC2: Matching requests are automatically transitioned to REJECTED.
AC3: Service adds a rejection cause stating the request was closed due to inactivity.
AC4: Concurrent executions of the same job in a cluster must be prevented.
AC5: On batch job failure, an ERROR-level log message with error details is written.

## SIMPL-6275 [API] created 2024-10-16: Applicant submits onboarding request for review
AC1: APPLICANT, request IN PROGRESS, all mandatory documents uploaded: POST "/onboarding-request/{id}/submit" returns 204 No Content and status becomes IN REVIEW.
AC2: IN PROGRESS with missing mandatory documents: returns 400 Bad Request with error field value "Missing mandatory documents".
AC3: Request status not IN PROGRESS: submit returns 400 Bad Request with error field value "Operation not permitted".
AC4: Request status not IN PROGRESS: any attempt to add documents or comments returns 400 Bad Request with error field value "Operation Not Permitted".
AC5: Without APPLICANT role: submit returns 403 Forbidden with error field value "Operation not permitted".
AC6: Already approved or rejected: submit returns 400 Bad Request with error field value "Operation not permitted".
AC7: Non-existent ID on POST "/onboarding-request/{id}/submit" returns 404 Not Found with error field value "Onboarding request does not exist".

## SIMPL-6362 [API] created 2024-10-18: Governance Authority re-executes validation rules in Error
AC1: NOTARY, request IN REVIEW with some rules in ERROR: POST "/onboardingRequests/{id}/evaluateFaultRules" returns 204 No Content and status becomes EVALUATING.
AC2: NOTARY, request IN REVIEW with no rule executions in ERROR (FAULT): POST "/onboardingRequests/{id}/evaluateFaultRules" returns 400 Bad Request with error message "Validation rule executions in FAULT status not found".
NOTES: Retried rules complete with FAULT or SUCCESS.

## SIMPL-7923 [UI] created 2024-11-28: Governance Authority manages content check validation rules on template
AC1: T2IAA_M on the read-only template screen, no rules: opening the Rules tab shows "No rules have been created".
AC2: Rules exist: Rules tab lists the created rules.
AC3: No document templates defined: Rules tab shows a message that no rules can be created without documents.
AC4: A document template defined: Rules tab shows an "Edit Rules" button to enter rule editor mode.
AC5: Clicking "Edit Rules" shows a button to create a new Content Check Rule.
AC6: In edit mode, clicking create CONTENT CHECK rule shows inputs: rule name, rule description, document template, enabled flag, required flag, autoapprove flag, HTTP endpoint of the external validation service.
AC7: With at least one rule, clicking "Edit Rules" shows the update form; all fields editable except rule type.
AC8: After "Edit Rules", clicking "Save Changes" updates existing rules and creates new ones.

## SIMPL-7929 [API] created 2024-11-28: Governance Authority selects Security Identity Attributes before approval
AC1: NOTARY, request exists, attribute mapping not customized: GET "/onboardingRequests/{id}/identityAttributes" returns 200 OK with the identity attributes defined for the related onboarding procedure template.
AC2: NOTARY PUT "/onboardingRequests/{id}/identityAttributes" with non-empty list returns 204 No Content; only the sent attributes are linked, others previously linked are unlinked.
AC3: Mapping already customized: GET "/onboardingRequests/{id}/identityAttributes" returns 200 OK with the explicitly selected attributes.
AC4: NOTARY PUT with empty list returns 204 No Content and no attributes are associated.
AC5: PUT with some attribute codes not valid for the dataspace returns 400 Bad Request with body type "/error/invalid-identity-attribute".
AC6: Without NOTARY role, PUT "/onboardingRequests/{id}/identityAttributes" returns 403 Forbidden with no-permission message.
NOTES: Identity attributes and their mapping to participant type and template live in the Onboarding component (moved from Security Attributes Provider, SIMPL-10175).

## SIMPL-8228 [UI] created 2024-12-04: Governance Authority selects Security Identity Attributes before approval (UI)
AC1: NOTARY, template has default identity attributes: the Recap tab of a newly created request shows an overview of default attributes.
AC2: On the Identity Attributes tab, clicking "Add Attribute" opens a pop-up listing dataspace identity attributes not currently assigned to the request.
AC3: Via "Add Attribute", NOTARY can select and add a new attribute.
AC4: After adding via pop-up and clicking "SAVE", the new attribute list is saved on the request.
AC5: Clicking the "trash" icon of an attribute and then "SAVE" removes it from the request.
AC6: Request IN REVIEW with no default or custom attributes: approving shows a pop-up warning that the participant will be onboarded without identity attributes.
AC7: Request IN REVIEW with some selected attributes disabled in the dataspace: approving shows pop-up "Attributes X, Y, Z are no longer valid for this data space. Do you wish to continue without these attributes"?

## SIMPL-8500 [UI] created 2024-12-11: Governance Authority manages composite validation rules on template
AC1: T2IAA_M, read-only template screen, composite rules exist: Rules tab lists rules; composite rules expandable to show child rules.
AC2: Clicking a composite rule preview title shows the composite rule detail preview with child rules.
AC3: Clicking "Edit rules" allows editing composite rule heading: rule name, rule description, enabled flag, required flag, autoapprove flag.
AC4: Editing composite: clicking a child rule's edit icon shows it in edit mode; side rule menu highlights the selected rule.
AC5: Clicking add child rule allows adding a child of type PRESENCE, CONTENT or COMPOSITE.
AC6: Clicking the trash icon prompts confirmation of child rule removal.
AC7: Validation error in a presence check rule at any level (missing/invalid name, description, validation interval, document template): error highlighted, save button disabled.
AC8: Validation error in a content check rule at any level (name, description, validation interval, document template, external validation endpoint): error highlighted, save button disabled.
AC9: Validation error in a composite rule at any level (name, description, validation interval, document template, or fewer than two child rules): error highlighted, save button disabled.
AC10: When nesting level reaches the configured maximum, adding a child rule is not possible.
AC11: No validation errors: clicking "Save Changes" persists the composite rule and UI returns to read-only state.
AC12: In edit mode, clicking create COMPOSITE rule shows inputs: rule name, rule description, enabled flag, required flag, autoapprove flag.

## SIMPL-9746 [UI] created 2025-01-15: Governance Authority selects time unit for template expiration timeframe
AC1: T2IAA_M configuring a new template, clicking "Define Onboarding Procedure", gets a mandatory select for time unit (HOURS, DAYS).
AC2: Clicking save stores the template with the selected timeframe.
AC3: Opening the procedure details page shows the timeframe with its time unit.
NOTES: Previously timeframe was seconds only; now number plus unit. User story mentions HOURS, DAYS, YEARS.

## SIMPL-10511 [UI] created 2025-02-18: Governance Authority manages presence check validation rules on template
AC1: T2IAA_M, read-only template screen, no rules: Rules tab shows "No rules have been created".
AC2: Rules exist: Rules tab lists them.
AC3: No document templates: Rules tab shows a message that no rules can be created without documents.
AC4: Document template defined: Rules tab shows "Edit Rules" button to enter rule editor mode.
AC5: Clicking "Edit Rules" shows a button to create a new Presence Check Rule.
AC6: In edit mode, clicking create PRESENCE CHECK rule shows inputs: rule name, rule description, document template, enabled flag, required flag, autoapprove flag.
AC7: With at least one rule, "Edit Rules" shows the update form; all fields editable except rule type.
AC8: After "Edit Rules", clicking "Save Changes" updates existing rules and creates new ones.

## SIMPL-10821 [API] created 2025-02-28: Applicant submits onboarding request without validation rules for review
AC1: APPLICANT, newly created request IN PROGRESS, no rules on documents: POST "/onboardingRequests/{id}/submit" returns 204 No Content and status becomes IN REVIEW.
AC2: Request not IN PROGRESS: POST "/onboardingRequests/{id}/submit" returns 400 Bad Request with "Operation not permitted" error message.
NOTES: Replaces SIMPL-6275; behaviour with rules is in SIMPL-7924.

## SIMPL-13257 [UI] created 2025-05-14: [Improvement] Applicant understands new documents can be uploaded after notary revision request
AC1: Notary requested an additional document and request is IN REVIEW: page shows a message that the document can be uploaded only after the review has completed.
AC2: Notary requested an additional document and request is IN PROGRESS: no message shown; applicant can upload the new document.

## SIMPL-17750 [UI] created 2025-09-03: [Improvement] Disable credential download for APPLICANT once credential is installed
AC1: APPLICANT, request belongs to their onboarded participant, agent has no installed credentials: summary page shows an enabled Download credential button.
AC2: Participant already has an installed (active) credential: Download credential button disabled (non-interactive); on hover a tooltip explains credentials cannot be downloaded once installed, as credential management is handled by the Dataspace Governance Authority.

## SIMPL-18234 [UI] created 2025-09-11: [Improvement] Governance Authority fills application instructions on template
AC1: T2IAA_M on the Onboarding Procedure Template creation page sees a non-mandatory multiline textarea for application instructions.
AC2: Saving a new template stores the application instructions.
AC3: Template update page shows a non-mandatory multiline textarea to update application instructions.
AC4: Saving an updated template stores the application instructions.
AC5: On the update page, the documents or rules tab shows warning "Make sure the application instructions info accurately explains the required documents and rules defined in this section."
AC6: On the template detail page, if filled, the application instructions are shown.

## SIMPL-18603 [UI] created 2025-09-22: [Improvement] Applicant registration flow without greetings page
AC1: Registration form shows fields: Email; Organization name; Participant type (combo box: "Consumer", "Application Provider", "Data Provider", "Infrastructure Provider"); Surname; Name; Username; Password; Password confirmation.
AC2: Constraints: Email required, valid format, length > 0 and <= 255; Organization name required, non-empty, <= 255; Participant type required, from predefined options; Surname, Name, Username required, non-empty, <= 255. Password required, must match confirmation, 10 to 64 chars, must not contain substrings of more than 4 chars matching parts of Email, Organization name, Surname, Name, Username; at least 1 uppercase, 1 lowercase, 1 number, 1 special character (!"#$%&'()+,-./:;<=>?@[]^_`{|}~). Password confirmation required, must match password.
AC3: Submitting valid form completes registration and redirects to the login page; user must log in with the submitted credentials to continue to the onboarding request submission form.
AC4: The former greetings page with login credentials is no longer shown.
AC5: Any empty or invalid field: "Create Credentials" button stays disabled and field-level error messages are shown.

## SIMPL-19809 [API] created 2025-10-21: [Improvement] Applicant reads application instructions on an onboarding request
AC1: APPLICANT GET "/onboardingRequests/{onboardingRequestsId}" with instructions filled in the related template returns 200 OK with a non-empty "applicationInstructions" field.
AC2: Instructions not filled: returns 200 OK and the response does not contain the "applicationInstructions" field.

## SIMPL-20243 [UI] created 2025-11-03: Applicant uploads and reads eIDAS document on their onboarding procedure
AC1: Template has an eIDAS-type document template: opening my onboarding request shows the eIDAS document input form in the documents list.
AC2: Logged in via eIDAS, request IN PROGRESS: eIDAS document form shown with an enabled button "Retrieve My eIDAS Data".
AC3: Clicking "Retrieve My eIDAS Data" fetches eID information in the background and the "View My eIDAS Data" button appears.
AC4: eID attributes uploaded: clicking "View My eIDAS Data" opens a pop-up showing the eIDAS identity attributes shared with the service provider at login.
AC5: Logged in with a non-eIDAS method (determined via GET "/user", SIMPL-20635): eIDAS document form shown with note "Only users authenticated via eIDAS can upload this document."
AC6: Unexpected API error on "Retrieve My eIDAS Data": an error message is displayed.
AC7: Unexpected API error on "View My eIDAS Data": an error message is displayed.

## SIMPL-20251 [API] created 2025-11-03: Governance Authority manages eIDAS rules on templates
AC1: T2IAA_M, eIDAS login enabled: POST "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules" with ruleType EIDAS returns 201 Created with rule details; rule added to template. Body: "personType" (required, NATURAL_PERSON or LEGAL_PERSON), "eIDASAttribute" (required, eIDAS attribute code), "condition" (required, IS_PRESENT or CONTAINS), "conditionValue" (required if condition is CONTAINS), "ruleType" (EIDAS), "name" (required, max 255), "description" (required, max 500), "documentTemplate" (required, id of eIDAS document template), "ValidSince" (required, date), "ValidTo" (optional, date), "required" (required boolean: must SUCCESS to be submitted for approval), "forApproval" (required boolean: SUCCESS auto-approves), "active" (boolean).
AC2: PUT "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}" on existing eIDAS rule with valid params and ruleType eIDAS returns 200 OK; rule updated.
AC3: Same PUT with a rule type different from eIDAS returns 400 Bad Request with message "The rule type cannot be modified".
AC4: Without T2IAA_M, any GET, POST, PUT on "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules" returns 403 Forbidden.
AC5: Unauthenticated, same APIs return 401 Unauthorized.
AC6: eIDAS login disabled: POST with ruleType EIDAS returns 403 Forbidden with message "eIDAS Login feature disabled".
AC7: Deployment documentation shows the property to enable/disable the eIDAS login feature; default is disabled.

## SIMPL-20519 [API] created 2025-11-10: Governance Authority manages eIDAS document on templates
AC1: T2IAA_M, eIDAS enabled: POST "/onboardingProcedureTemplates" with one documentTemplate of "type" EIDAS returns 201 (story says "201 OK"); document template created with EIDAS type.
AC2: POST with more than one EIDAS documentTemplate in "documentTemplates" returns 409 Conflict with message "There can be only one document template of type eIDAS for each onboarding template".
AC3: PUT "/onboardingProcedureTemplates/{onboardingProcedureTemplateID}" adding a new EIDAS document template when one already exists returns 409 Conflict with message "There can be only one document template of type eIDAS for each onboarding template".
AC4: eIDAS disabled: POST "/onboardingProcedureTemplates" with an EIDAS document template returns 403 Forbidden with message "eIDAS Login feature disabled".
AC5: PUT "/onboardingProcedureTemplates/{onboardingProcedureTemplateID}" with a new EIDAS document template returns 403 Forbidden with message "eIDAS Login feature disabled" (story says "eIDAS login is enabled" in the given, but intent is the disabled case).
AC6: Deployment documentation shows the property to enable/disable eIDAS login; default disabled.
NOTES: Document templates have no dedicated API; created/updated with the onboarding template.

## SIMPL-20623 [API] created 2025-11-12: Background service evaluates eIDAS rules
AC1: eIDAS rule with "eIDASAttribute" set and condition "IS PRESENT"; attribute present in uploaded eIDAS document; on APPLICANT submit, rule evaluated asynchronously; outcome SUCCESS.
AC2: Same but attribute not present: outcome REJECTED.
AC3: Condition "CONTAINS" with "conditionValue" set; attribute value contains conditionValue: outcome SUCCESS (async).
AC4: Condition "CONTAINS"; attribute value does not contain conditionValue: outcome REJECTED (async).
AC5: Unexpected error during evaluation: outcome ERROR.
NOTES: Examples: eIDASAttribute=emailAddress, condition=IS PRESENT; eIDASAttribute=Nationality, condition=CONTAINS, conditionValue=IT.

## SIMPL-21599 [UI] created 2025-12-01: Governance Authority views eIDAS attributes from uploaded eIDAS document
AC1: NOTARY opening request details with an uploaded eIDAS document sees it in the documents list, can click a "View eIDAS Data" button, and sees a pop-up with eIDAS identity attributes shared by the applicant at eIDAS login.

## SIMPL-22405 [API] created 2025-12-15: [Improvement] Governance Authority updates onboarding expirationTimeframe and credentialId
AC1: NOTARY, request exists, JSON body with at least one of "expirationTimeframe" (positive integer, min 0, max 1000), "expirationTimeframeTimeUnit" (enum HOUR, DAY, YEAR), "credentialId" (Base58BTC of SHA-384 of the certificate): PATCH "/onboardingRequests/{onboardingRequestId}" returns 200 OK with full request representation; provided fields updated, others unchanged.
AC2: APPLICANT, own request, body with "credentialId": PATCH returns 200 OK with full representation; credentialId updated.
AC3: NOTARY, invalid expirationTimeframe (negative, string), expirationTimeframeTimeUnit (not in enum) or credentialId (not valid Base58BTC): 400 Bad Request; no data changed.
AC4: NOTARY, body with none of the supported fields: 400 Bad Request; no change.
AC5: NOTARY, onboardingRequestId not a valid UUID: 400 Bad Request; no change.
AC6: APPLICANT, own request, invalid credentialId: 400 Bad Request; no change.
AC7: APPLICANT, own request, body with expirationTimeframe or expirationTimeframeTimeUnit: 400 Bad Request; no change.
AC8: APPLICANT, own request, body without "credentialId": 400 Bad Request; no change.
AC9: APPLICANT, onboardingRequestId not a valid UUID: 400 Bad Request; no change.
AC10: APPLICANT, request not created by them: 400 Bad Request; no change.
AC11: APPLICANT, valid UUID but no such request: 400 Bad Request (prevents enumeration).
AC12: NOTARY, valid UUID but no such request: 404 Not Found.
AC13: Not authenticated: 401 Unauthorised.
AC14: Authenticated without NOTARY or APPLICANT role: 403 Forbidden.
NOTES: Replaces PATCH "/onboardingRequests/{onboardingRequestId}/expirationTimeframe" (deprecated, keep backward compatible). Supports multiple-credential model.

## SIMPL-22677 [API] created 2025-12-30: [Improvement] Applicant manages multiple onboarding requests
AC1: Registered via Keycloak, has at least one request: POST "v2/onboardingRequests" with organisation name and participant type, org name not matching (case insensitive) own other requests: 201 Created; request added to own list. (Deprecates AC5 of SIMPL-21602 and AC3 of SIMPL-22686.)
AC2: Org name matches (case insensitive) one of own other requests: 409 Conflict with message that multiple onboarding requests with the same organisation name are not possible.

## SIMPL-22924 [API] created 2026-01-09: [Improvement] eIDAS applicant creates onboarding request without prefill checks
AC1: eIDAS login, no request yet, no roles, no pending role request: POST "v2/onboardingRequests" with organisation name and participant type returns 201 Created; request created; firstName, lastName, emailAddress in the body ignored; user assigned APPLICANT role.
AC2: eIDAS login, no request yet, participant type or organisation name missing: 400 Bad Request; message outlines what is missing.
AC3: eIDAS login, no request yet, organisation name not matching eIDAS identity: request is created with the given organisation name.
NOTES: firstName, lastName, email are managed by Keycloak only; may be deprecated from the API. Deprecates AC1 to AC4 of SIMPL-21602.

## SIMPL-23304 [UI] created 2026-01-21: Deprecate the legacy onboarding request creation page
AC1: On the public onboarding page, applicant sees an "Access the onboarding portal" button regardless of eIDAS being enabled.
AC2: Not logged in, navigating to legacy "/onboarding/application/request": redirected to Keycloak login page.
AC3: Logged in applicant with an existing request, navigating to "/onboarding/application/request": redirected to the details of their onboarding request.
AC4: Logged in applicant without a request, navigating to "/onboarding/application/request": redirected to the new onboarding request creation page (SIMPL-21608).
NOTES: Public onboarding page is "/onboarding/application/info". Deprecates the "Register for this dataspace" button (SIMPL-256) and legacy creation form (SIMPL-257).

## SIMPL-24262 [UI] created 2026-02-19: [Improvement] Allow deletion of a validation rule used in an existing onboarding request
AC1: T2IAA_M, Rules tab of a template in edit mode, rule already linked to an existing request: clicking the trash icon shows a confirmation popup; rule deleted on confirmation. (Deprecates AC3 of SIMPL-11766.)
NOTES: Existing requests keep a snapshot of the rule as applied (SIMPL-24263).

## SIMPL-24268 [UI] created 2026-02-20: [Improvement] Notary sees organisation name in request list and details
AC1: NOTARY on the onboarding requests list ("onboarding/administration" page) sees a column "Organisation name" and can filter by organisation name.
AC2: NOTARY on request details ("onboarding/administration/{onboardingRequestId}" page) sees the organisation name.

## SIMPL-24286 [UI] created 2026-02-20: [Improvement] Create onboarding request by referencing onboarding template id
AC1: Applicant, no templates defined for any participant type: creation page shows "The onboarding application has not been configured yet. Please try again later" and no form.
AC2: A template exists: creation form shown; participant type list derived from GET "/onboardingTemplates"; only participant types with an active template listed.
AC3: Clicking create sends POST "v2/onboardingRequests" with the onboarding template id instead of the participant type id.
NOTES: Previously the list came from GET "/participantTypes", which ignores template existence.

## SIMPL-31018 [UI] created 2026-07-31: Applicant deletes an onboarding request
AC1: APPLICANT, own request in 'IN PROGRESS', 'IN REVIEW' or 'EVALUATING': details page ("application/onboarding-requests/{onboardingRequestId}") shows an enabled "Delete" button.
AC2: Own request in 'APPROVED' or 'REJECTED': "Delete" button shown but disabled.
AC3: Clicking "Delete" (deletable status) opens a confirmation modal with message "You are about to delete this onboarding request for the organisation {organizationName}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?"
AC4: Confirming deletes the request and its documents via DELETE "v1/onboardingRequests/{onboardingRequestId}" and redirects to the onboarding request list.
AC5: Cancelling or dismissing the modal does not delete; user stays on the details page.

## SIMPL-31459 [API] created 2026-08-11: [Improvement] Applicant provides organization contact email
AC1: APPLICANT POST "/tier1/v2/onboardingRequests" with a valid "contactEmail": 201; contact email persisted; response body contains "contactEmail" as sent.
AC2: Body without contact email: 400 Bad Request.
AC3: Body with invalid contact email: 400 Bad Request.

## SIMPL-31476 [UI] created 2026-08-11: Applicant views contact email of an onboarding request
AC1: APPLICANT who provided a contact email, on the details page ("onboarding/onboarding-requests/{onboardingRequestId}"), sees it under the "Organisation contact email" label.

## SIMPL-31516 [other] created 2026-08-12: Governance Authority tracks business actions on onboarding data deletions
AC1: NOTARY deletes an onboarding request: business log created with request identifier, organisation name, participant type, creation date and (if approved) linked participant identifier; business operation "ONBOARDING_REQUEST_DELETED".
AC2: APPLICANT deletes one of their requests: same business log content; operation "ONBOARDING_REQUEST_DELETED".
AC3: APPLICANT deletes their account and background deletion completes (SIMPL-31693): business log with deleted account ID; operation "APPLICANT_ACCOUNT_DELETED".
AC4: APPLICANT deletes account and background deletion of each of their requests completes: business log per request with identifier, organisation name, participant type, creation date; operation "ONBOARDING_REQUEST_DELETED".
NOTES: After the logging library upgrade (SIMPL-33480) all business operation names are lower case.
