# Onboarding story digest C

## SIMPL-256 [UI] created 2024-04-30: Applicant views onboarding resources/documentation on Public Dataspace Onboarding Site
AC1: On the public dataspace onboarding site the user sees a summary of the onboarding procedure.
AC2: The user sees a button to register in the public dataspace onboarding site.

## SIMPL-260 [UI] created 2024-04-30: Applicant user accesses Public Dataspace Onboarding Site via Keycloak (access granted)
AC1: Applicant user with an account in the governance authority who accesses the Public Dataspace Onboarding Site is redirected to the Keycloak login page of the governance authority agent (Tier 1).
AC2: Entering valid credentials on the Keycloak login page authenticates the user.
AC3: Once authenticated, accessing the site again grants access and directs the user to the onboarding procedure form.

## SIMPL-264 [UI] created 2024-04-30: Applicant views "approved" onboarding request
AC1: Logged-in onboarding user navigating to the onboarding request status summary page sees that page.
AC2: After a NOTARY user approved the request, the status on the summary page shows "approved".
AC3: Clicking the approved request details/link shows approval info: name and role of the approving authority user and relevant timestamps.

## SIMPL-271 [UI] created 2024-04-30: Administration dashboard for users without NOTARY role - access denied
AC1: Governance authority user without NOTARY role accessing the administration dashboard is redirected to the Keycloak login page of their agent (Tier 1).
AC2: Valid credentials authenticate the user.
AC3: Once authenticated, accessing the administration dashboard again is denied with an "access denied" message indicating lack of permissions.

## SIMPL-274 [UI] created 2024-04-30: Administration dashboard for NOTARY role - requests table
AC1: NOTARY user on the onboarding administration dashboard sees a table with headings "Status", "Requester Email", "Participant Type", "Request Date".
AC2: When requests exist, table rows show status (in progress/accepted/rejected), requester email, participant type, request date.
AC3: The list is paginated; navigating to subsequent pages shows additional requests so all requests are accessible.

## SIMPL-277 [UI] created 2024-04-30: Administration dashboard for NOTARY role - request detail
AC1: Each row in the onboarding requests table is clickable.
AC2: Clicking a row navigates to a detail page for that specific onboarding request.
AC3: Detail page shows requester email, participant type, request date and status.

## SIMPL-1152 [UI] created 2024-06-28: NOTARY selects Identity Attributes for applicant participant
AC1: NOTARY user viewing the paginated table of Identity Attributes (all preselected) can unselect a subset; unselected items become "not selected".
AC2: Display updates so only selected Identity Attributes show as "selected".
AC3: After unselecting / reselecting and clicking the "Approve" button, the selected Identity Attributes are assigned to the applicant participant.

## SIMPL-4636 [UI] created 2024-09-13: Applicant submits CSR for approved onboarding request
AC1: On the approved onboarding request summary page the applicant sees a field to upload or input a CSR (Certificate Signing Request) per RFC 5967.
AC2: On submit, the CSR is validated against RFC 5967.
AC3: A valid CSR is used to generate the credentials to join the dataspace.
AC4: An invalid CSR (malformed, incomplete, non-compliant) shows an error message that the CSR is invalid and credentials are not generated.
AC5: A valid CSR shows a confirmation message that the CSR has been successfully validated.
NOTES: Related to SIMPL-264; credentials created from applicant's public key provided after approval.

## SIMPL-4650 [UI] created 2024-09-13: Applicant fills in request for more documents
AC1: On the summary page of a request where a Tier2 authorization operator requested more documents, the applicant sees a section with document descriptions and a submission form.
AC2: The section lists the requested documents including expected mime type and comment for each.
AC3: Upload only allows files with the expected mime type; unsupported documents cannot be uploaded.
AC4: After successful upload the section shows the upload date and the attachment name.
AC5: When all required documents are uploaded, the applicant can submit them for review.
AC6: If upload of a correct-mime-type file fails, show error "Error uploading file, try again".

## SIMPL-4655 [UI] created 2024-09-13: NOTARY writes comments on an onboarding request
AC1: NOTARY on an onboarding request info page, for requests not yet approved or rejected, sees a comment box / text area for rich text comments (eUI Discussion Thread component).
AC2: NOTARY can type a comment in the box.
AC3: NOTARY can save/submit the comment and it shows below the comment box.
AC4: Saved comment is displayed on the info page with a timestamp and the username.
AC5: NOTARY can view the comment history, including comments by self, other NOTARY users and the applicant.

## SIMPL-4699 [UI] created 2024-09-16: Applicant sees rejection cause on rejected request
AC1: On the rejected onboarding request summary page the status shows as "Rejected".
AC2: A section shows the rejection cause written by the governance authority user.
AC3: The rejection cause section also shows the timestamp and username of the user who rejected.
NOTES: Related to SIMPL-266.

## SIMPL-5114 [API] created 2024-09-23: Management API (CRUD) for onboarding procedure template
AC1: T2IAA_M: GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} returns 200 OK with template details.
AC2: T2IAA_M: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} with payload returns 200 OK with updated template.
AC3: T2IAA_M: DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId} returns 204 No Content and template is removed.
AC4: T2IAA_M: POST /onboardingProcedureTemplates returns 201 Created with new template details.
AC5: T2IAA_M: GET /onboardingProcedureTemplates returns 200 OK with list of all templates including onboardingProcedureTemplateId.
AC6: Without T2IAA_M, any GET/POST/PUT/DELETE on /onboardingProcedureTemplates endpoints returns 403 Forbidden with insufficient-permissions error message.

## SIMPL-5152 [API] created 2024-09-23: Add a comment to an onboarding request
AC1: Authorized user (applicant owner or NOTARY): PATCH /onboarding-request/{id}/comment with valid ID and comment returns 200 OK.
AC2: The comment is added and visible on the onboarding request.
AC3: Unauthorized user: PATCH /onboarding-request/{id}/comment returns 403 Forbidden.
AC4: Invalid or non-existent ID returns 404 Not Found.
AC5: Empty or null comment returns 400 Bad Request with error message that the comment is required.
AC6: On success: timestamp = current time; author = username of the caller; content = comment from request body; comment visible in order newest first.
AC7: Applicant commenting on an onboarding request that is not their own gets 403 Forbidden.
NOTES: Only for requests not yet approved or rejected.

## SIMPL-5236 [API] created 2024-09-24: Management API (CRUD) for onboarding request
AC1: Applicant: GET /onboarding-request/{id} returns 200 OK with request details.
AC2: NOTARY or applicant: PATCH /onboarding-request/{id} returns 200 OK with updated request.
AC3: NOTARY: DELETE /onboarding-request/{id} returns 204 No Content and request is removed.
AC4: Applicant: POST /onboarding-request returns 201 Created with new request details.
AC5: NOTARY: GET /onboarding-request returns 200 OK with all onboarding requests.
AC6: Applicant: GET /onboarding-request returns 200 OK with only their own requests.
AC7: Neither NOTARY nor applicant: any GET/POST/PATCH/DELETE on /onboarding-request endpoints returns 403 Forbidden with insufficient-permissions message.
AC8: Applicant accessing/modifying a request not belonging to them returns 403 Forbidden with insufficient-permissions message.

## SIMPL-5505 [API] created 2024-10-01: NOTARY rejects an onboarding request
AC1: NOTARY: POST /onboarding-request/{id}/reject with rejection cause on a request in status new returns 200 OK; request becomes rejected with cause recorded.
AC2: Rejection cause required in body; missing returns 400 Bad Request.
AC3: Caller without NOTARY role returns 403 Forbidden.
AC4: Request already rejected or approved returns 400 Bad Request.
AC5: Non-existent ID returns 404 Not Found.
AC6: Once rejected, no further status changes can be made; response status code is 200 OK.

## SIMPL-5693 [API] created 2024-10-04: NOTARY sets expiration timeframe on an onboarding request
AC1: NOTARY or applicant: PATCH /onboarding-request/{id} with required parameters (incl. expiration timeframe) returns 200 OK with updated request.
AC2: NOTARY: GET /onboarding-request returns 200 OK with all requests.
AC3: Applicant: GET /onboarding-request returns 200 OK with only their own requests.
AC4: Neither NOTARY nor applicant: any request to /onboarding-request endpoints returns 403 Forbidden with insufficient-permissions message.
AC5: Applicant on a request not theirs returns 403 Forbidden with insufficient-permissions message.
NOTES: Performed via the CRUD interface of SIMPL-5236; timeframe customizable per request.

## SIMPL-6270 [API] created 2024-10-16: NOTARY requests revision of onboarding request
AC1: NOTARY: POST /onboarding-request/{id}/request-revision on request with status IN REVIEW returns 200 OK; status becomes IN PROGRESS.
AC2: NOTARY: same call on status other than IN REVIEW returns 400 Bad Request with message that the operation is not allowed.
AC3: Caller without NOTARY role returns 401 Unauthorized.
AC4: Request already approved or rejected returns 400 Bad Request.
AC5: Non-existent ID returns 404 Not Found.
NOTES: Stale requests needing applicant action can be closed after the expiration timeframe (SIMPL-6248).

## SIMPL-6283 [UI] created 2024-10-17: NOTARY asks for revision of onboarding request
AC1: NOTARY on request detail page in the administration dashboard sees a "Request Revision" button when status is IN REVIEW.
AC2: Clicking "Request Revision" prompts for confirmation before proceeding.
AC3: On confirmation the action is processed and status updated (to IN PROGRESS).
AC4: Clear feedback confirms the action and the updated status is shown on the detail page.
AC5: If status is not IN REVIEW, the "Request Revision" button is visible but disabled.
AC6: If status is not IN REVIEW, the NOTARY cannot insert new comments or request new documents.

## SIMPL-6364 [API] created 2024-10-18: T2IAA_M manages CONTENT CHECK validation rules on onboarding procedure template
AC1: T2IAA_M: GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules returns all content rules for the template.
AC2: T2IAA_M: POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules with ruleType DOCUMENT_CONTENT_CHECK and required parameters returns 201 Created; rule created.
AC3: T2IAA_M: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with required parameters returns 200 OK; rule updated.
AC4: Same PUT with invalid parameters returns 400 Bad Request; update rejected.
AC5: Same PUT with a rule type different from DOCUMENT_CONTENT_CHECK returns 400 Bad Request; update rejected.
AC6: Without T2IAA_M, GET/POST/PUT on /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules returns 403 Forbidden.
NOTES: API definition in iaa/common onboarding-v1.yaml.

## SIMPL-7924 [API] created 2024-11-28: Applicant submits onboarding request with validation rules
AC1: Applicant, request IN PROGRESS, at least one rule set on an uploaded document: POST /onboardingRequests/{id}/submit returns 200 OK; status becomes EVALUATING.
AC2: Applicant, request IN PROGRESS, a document with linked rules updated: POST /onboardingRequests/{id}/submit returns 204 No Content; status becomes EVALUATING.
AC3: Request not IN PROGRESS: POST /onboardingRequests/{id}/submit returns 400 Bad Request with "Operation not permitted" error message.
AC4: A disabled validation rule linked to a template document is not linked to the onboarding request documents on creation and is not evaluated.
NOTES: State machine v2 (IN PROGRESS to EVALUATING).

## SIMPL-8226 [UI] created 2024-12-04: NOTARY retries validation rules in ERROR
AC1: NOTARY, request IN REVIEW, some rule executions ended in ERROR: Documents tab shows "Retry Failed Rules"; clicking it moves request back to EVALUATING and failed rules to "IN PROGRESS".
AC2: Request IN REVIEW and all rules ended SUCCESS or FAULT: no "Retry Failed Rules" button.
AC3: Request IN REVIEW with no rules defined for its documents: no "Retry Failed Rules" button.

## SIMPL-8410 [API] created 2024-12-09: Add "name" attribute to document templates
AC1: T2IAA_M: creating a template via PUT /onboarding-template/{participantType} can define a name for each document template; stored alongside description.
AC2: T2IAA_M: updating via PUT /onboarding-template/{participantType} can update the name of each document template.
AC3: T2IAA_M: GET /onboarding-template/{participantType} returns the name for each document template.
NOTES: "name" is a required attribute on the Document Template entity; shown instead of description in rule-creation dropdowns.

## SIMPL-8887 [UI] created 2024-12-20: Add "name" attribute to document templates (UI)
AC1: T2IAA_M on the Documents tab of an onboarding procedure template, creating document templates, sees a mandatory input field for a name per template.
AC2: When updating a document template, the mandatory name field can be modified.
AC3: The document template list shows the name attribute for each template.
NOTES: Name shown instead of description in the rule-creation dropdown.

## SIMPL-10115 [API] created 2025-01-30: Background service deleting rejected onboarding requests
AC1: Service runs periodically (frequency configurable via cron expression) and detects requests in REJECTED state with no state change for a configurable amount of time.
AC2: Matching requests are deleted with related comments, uploaded documents and the user's temporary credentials.
AC3: Concurrent executions of the same job in a clustered environment are prevented.
AC4: On batch job failure, an ERROR-level log message with error details is written.
NOTES: Retention time is a technical parameter. Temporary credentials part of AC2 deprecated by SIMPL-24269.

## SIMPL-10611 [API] created 2025-02-21: Evaluate rule execution results to set request status
AC1: All rules evaluated successfully and none flagged "auto approval": GET /onboardingRequests/{id} returns 200 OK with status IN REVIEW ("Evaluation Success" event).
AC2: All rules successful and at least one flagged "auto approval": status APPROVED ("Automatic Approval" event).
AC3: Some rules evaluated with ERROR: status IN REVIEW ("Evaluation Error" event).
AC4: Some non-required rules evaluated with REJECTION: status IN REVIEW ("Evaluation Error" event).
AC5: A required rule evaluated with REJECTION: status IN PROGRESS ("Temporarily Reject" event).
NOTES: Evaluation runs as a background service.

## SIMPL-12206 [API] created 2025-04-09: Background service aborting stuck EVALUATING requests
AC1: When a runtime interval is configured, the background service runs periodically accordingly.
AC2: A request in EVALUATING beyond the maximum configured timeframe is set to IN REVIEW, and incomplete rules are marked ERROR.
AC3: If the service fails for a technical reason, incomplete operations are rolled back and retried in the next iteration.

## SIMPL-15726 [UI] created 2025-07-16: Prevent CSR upload if credentials already installed
AC1: APPLICANT, participant agent has no installed credentials: approved request summary page shows CSR upload/input interface; CSR input area and upload button enabled.
AC2: APPLICANT, participant agent already has an active credential: CSR upload/input button disabled and a message says the credential is already installed.

## SIMPL-17944 [UI] created 2025-09-08: Applicant submits credentials request (refactor to v2 endpoint)
AC1: APPLICANT on approved request summary page sees a field to upload or input a CSR per RFC 5967.
AC2: Submitting invokes PUT tier1/v2/participants/{participantId}/csr with the CSR payload; CSR validated against RFC 5967.
AC3: Invalid CSR (malformed, incomplete, non-compliant) shows an error message that the CSR is invalid.
AC4: Valid CSR and successful PUT tier1/v2/participants/{participantId}/csr shows confirmation that the CSR has been successfully processed.

## SIMPL-18235 [API] created 2025-09-11: T2IAA_M fills application instructions on onboarding procedure template
AC1: T2IAA_M: POST /onboardingProcedureTemplates with non-empty applicationInstructions saves the template with it.
AC2: POST /onboardingProcedureTemplates with empty applicationInstructions saves the template with applicationInstructions empty.
AC3: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} with non-empty applicationInstructions updates the template.
AC4: PUT with empty applicationInstructions saves and empties the applicationInstructions property.
AC5: PUT with applicationInstructions longer than 2000 characters returns HTTP 400 Bad Request.
NOTES: Improves SIMPL-5114; instructions shown to applicants.

## SIMPL-18671 [UI] created 2025-09-24: Participant detail page - assign identity attributes
AC1: IATTR_M on participant details page clicking "Edit Attributes" sees an empty list of identity attributes and an "Add Attribute" button.
AC2: Clicking "Add Attribute" opens a pop-up to choose a subset of identity attributes predefined for the data space.
AC3: Selecting one or more attributes and clicking the add button closes the pop-up and adds them to the participant; clicking SAVE confirms.
AC4: Clicking the "trash" icon on an attribute and SAVE unlinks it from the participant; the Identity Attributes section returns to read-only showing the "Edit attributes" button.
NOTES: Aligns with onboarding procedure template behaviour (SIMPL-8227); modifies SIMPL-3905.

## SIMPL-19832 [other] created 2025-10-22: NOTARY warned by email on onboarding request status change
AC1: When an applicant submits and status ends up IN REVIEW (after rule evaluation if rules exist), NOTARY receives an email with applicant organisation name, new status, request creation date and a link to the request details.
AC2: When status is automatically set to APPROVED by automatic validation, NOTARY receives an email with the same information.
NOTES: IN REVIEW mail: Subject "[Applicant Organisation Name] - Onboarding Request Ready for Review"; body "Dear [FirstName]," "The onboarding request for [Applicant Organisation Name], created on [Onboarding Request Creation Date] is ready for review." "To review the request, open the following link: [Link to Onboarding Request]" "Thank you". AUTOMATICALLY APPROVED mail: Subject "[Applicant Organisation Name] - Onboarding Request Automatically Approved"; body "Dear [FirstName]," "The onboarding request for [Applicant Organisation Name], created on [Onboarding Request Creation Date] has been automatically approved." "To review the request, open the following link: [Link to Onboarding Request]" "Thank you".

## SIMPL-20249 [API] created 2025-11-03: Applicant uploads eIDAS document
AC1: APPLICANT logged in via eIDAS, eIDAS document template linked: POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the eIDAS-type document returns 204 No Content; eIDAS document fetched from Tier1 authentication provider and raw content stored in the onboarding request data.
AC2: APPLICANT not logged in via eIDAS: same call returns 409 Conflict with error title "Only users authenticated via eIDAS can upload this document".
AC3: Call on a document of type other than eIDAS returns 400 Bad Request with error title "This operation is allowed only on a document of type eIDAS".
AC4: Authenticated without APPLICANT role returns 403 Forbidden.
AC5: Not authenticated returns 401 Unauthorized.

## SIMPL-20516 [UI] created 2025-11-10: T2IAA_M manages eIDAS document on onboarding procedure templates
AC1: T2IAA_M, eIDAS login enabled in frontend config: clicking "Edit Documents" then "Add Documents" shows a dropdown containing "eIDAS document".
AC2: Choosing "eIDAS Document" shows a creation form with "Document Name" prefilled "eIDAS Document", "Document Description" prefilled "eIDAS Document. Upload your eID identity", "Mandatory" toggle default false, "Document Type" read-only value "eIDAS".
AC3: If an eIDAS document template was already added (saved via "Save Changes"), clicking "Add Documents" shows "eIDAS Document" disabled with message below it "Only one eIDAS document is allowed for each onboarding procedure template".
AC4: eIDAS login disabled in frontend config: "eIDAS document" item not visible in the "Add Documents" dropdown.
AC5: Deployment documentation (fe-onboarding documents/deployment-guide/README.md) describes the property to enable/disable eIDAS login, default disabled.
NOTES: eIDAS feature disabled by default; enabled at deployment time.

## SIMPL-20532 [API] created 2025-11-11: Document template types on onboarding procedure templates
AC1: T2IAA_M: POST /onboardingProcedureTemplates with a type per documentTemplate in documentTemplates returns 201 Created; templates created with that type.
AC2: POST with a documentTemplate type null returns 201 Created; type defaults to UPLOAD.
AC3: POST with invalid type returns 400 Bad Request with message that the document template type is invalid.
AC4: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} adding new documentTemplates with type returns 200 OK; templates added.
AC5: PUT changing the type of existing documentTemplates returns 400 Bad Request with message that document template type cannot be updated.
AC6: PUT with a documentTemplate type null returns 400 Bad Request with message that the document template type is missing.
AC7: PUT with invalid type returns 400 Bad Request with message that the document template type is invalid.
NOTES: Allowed types: UPLOAD (always enabled) and EIDAS (only if feature enabled at deployment). Improves SIMPL-5114.

## SIMPL-20636 [API] created 2025-11-12: eIDAS applicant retrieves data to prefill onboarding creation form
AC1: eIDAS Natural Person: GET /v1/user/onboardingData body contains first name and last name.
AC2: Natural Person who acknowledged sharing email: body contains email address.
AC3: Legal Person: body contains organisation name mapped from eIDAS "Legal Name" attribute.
AC4: Legal Person who acknowledged sharing legal email: body contains Legal Email Address.
AC5: Legal Person who acknowledged sharing representation info, representative is a natural person: body contains representative first and last name.
AC6: Legal Person who did not share legal email but shared representation info containing an email: body contains representative email.
NOTES: Mapping: Natural Person: First Name = eIDAS First Name, Last Name = eIDAS Family Name, Email = eIDAS email address, Organization Name N/A. Legal Person: First/Last Name = representative's, if any; Email = legal email address or representative email; Organization Name = eIDAS Legal Entity Name. Only first name, last name and legal entity name are mandatory in eIDAS.

## SIMPL-21602 [API] created 2025-12-01: eIDAS-authenticated applicant creates onboarding request
AC1: eIDAS Natural Person, no request yet, no roles, no pending role request: POST v2/onboardingRequests with organisation name and participant type returns 201 Created; firstName, lastName, emailAddress populated from eIDAS; user assigned APPLICANT role.
AC2: eIDAS Legal Person, no request yet: POST v2/onboardingRequests returns 201 Created; firstName, lastName, emailAddress from Legal Person identity (Legal Email Address prioritised over representative email).
AC3: Any of first name, last name, email address, participant type, organisation name missing from both request and eIDAS identity: 400 Bad Request with message listing missing info.
AC4: Any of first name, last name, email address, organisation not matching eIDAS identity: 400 Bad Request with message naming the mismatching parameter.
AC5: Natural or Legal Person who already created a request: 409 Conflict with message that an applicant can create only one onboarding request.
AC6: Role other than APPLICANT: 403 Forbidden.
AC7: Not authenticated: 401 Unauthorized.
AC8: Authenticated with pending open roles requests: 403 Forbidden.
NOTES: Old public creation API (SIMPL-5123) stays available during transition.

## SIMPL-22408 [UI] created 2025-12-15: Applicant downloads credentials
AC1: APPLICANT, request approved and CSR uploaded: summary page shows "Download Credentials" button.
AC2: Approved, no credential associated: clicking "Download Credentials" calls POST /tier1/v2/participants/{participantId}/credentials, and returned credentialId is stored via PATCH /v1/onboardingRequests/{onboardingRequestId}.
AC3: Credential already associated: clicking "Download Credentials" calls GET /credentials/{credentialId} using stored identifier.
AC4: After successful retrieval, the browser downloads 'certificate.pem' and a success message is shown.
AC5: Request pending or rejected, or CSR not uploaded: "Download Credentials" button not displayed.
AC6: Any backend failure (issuance, request update, retrieval): error message shown and no file downloaded.
NOTES: Same credential can be downloaded multiple times without new issuance.

## SIMPL-22684 [UI] created 2025-12-31: Applicant creates or resumes onboarding after Keycloak registration
AC1: Public onboarding page (/onboarding/application/info) shows an "Access the onboarding portal" button (replaces "Login with EIDAS"; deprecates AC1, AC2 of SIMPL-21608).
AC2: Clicking "Access the onboarding portal" redirects to the Keycloak Login page allowing login or registration, with external identity provider link (such as eIDAS) if configured.
AC3: Clicking Register shows the Keycloak registration form with username, first name, last name, email and password.
AC4: If terms and conditions are enabled in Keycloak and termsText / acceptTerms labels customised, the registration form shows required terms and acceptance is required.
AC5: On completing registration the user is redirected to the new onboarding request creation page.
AC6: Logging out and back in with new credentials redirects to the new onboarding request creation page.
AC7: The creation page shows a form for organisation name and participant type.
AC8: Submitting a completed form invokes POST tier1/v2/onboardingRequests (SIMPL-22686) and redirects to the newly created onboarding request.
AC9: With the form not filled out, the submit button is disabled.
NOTES: "Access the onboarding portal" works as described only with the eIDAS feature enabled in frontend config. Email confirmation step out of scope.

## SIMPL-23296 [API] created 2026-01-21: Authenticated applicant retrieves basic user information
AC1: Authenticated: GET /user returns 200 OK with first name, last name, email, roles and authentication provider (EIDAS or SIMPL_AUTH).
AC2: Not authenticated: GET /user returns 401 Unauthorized.
AC3: On an error (networking, unavailable backend APIs): GET /user returns 500 Internal Server error.

## SIMPL-23307 [API] created 2026-01-21: Create onboarding request referencing onboarding template
AC1: Applicant, template exists: POST v2/onboardingRequests with a link to the onboarding procedure template returns 201 Created; request linked to that template; participant type field ignored when template ID given.
AC2: Invalid onboarding template ID in body returns 400 Bad Request.
NOTES: Improves SIMPL-21602; GET /participantTypes lists types without templates, hence the change.

## SIMPL-24263 [API] created 2026-02-19: Allow deletion of a validation rule used in existing onboarding requests
AC1: T2IAA_M: DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} on a rule used by at least one request physically deletes the rule; existing requests keep a snapshot of the rule as applied (deprecates AC2 of SIMPL-11767).
AC2: T2IAA_M: PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules omitting a used rule physically deletes it; existing requests keep their snapshot (deprecates AC4 of SIMPL-11767).
AC3: OpenAPI docs and error codes updated accordingly (e.g. remove "If a rule already associated with the template is not provided, an error is returned").

## SIMPL-24269 [other] created 2026-02-20: Delete applicant account only after final request rejection
AC1: Job detecting a REJECTED request to delete where the applicant has other pending requests deletes only the request data, not the applicant account (deprecates temporary credentials part of AC2 of SIMPL-10115).
AC2: Applicant has no other pending requests: job deletes request data and the applicant account.
NOTES: "Pending" = all open onboarding requests in any status except those selected for deletion.

## SIMPL-24290 [API] created 2026-02-20: Applicant fetches list of onboarding procedure templates
AC1: Applicant: GET v1/onboardingProcedureTemplates returns 200 OK with the list of defined onboarding procedure templates.
NOTES: Previously only T2IAA_M could call it (SIMPL-5114).

## SIMPL-31019 [UI] created 2026-07-31: NOTARY deletes an onboarding request
AC1: NOTARY, request 'APPROVED' or 'REJECTED': details page (identity-provider/onboarding-requests/{onboardingRequestId}) shows an enabled "Delete" button.
AC2: Other status ('IN PROGRESS', 'IN REVIEW', 'EVALUATING'): "Delete" button disabled.
AC3: 'REJECTED': clicking "Delete" shows confirmation modal "You are about to delete a rejected onboarding request for the organisation {organizationName}. Do you wish to proceed?" and user is redirected away from the details page.
AC4: 'APPROVED': clicking "Delete" shows modal "You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {organizationName} will keep operating in the data space. Do you wish to proceed?"
AC5: Confirming deletes the request and documents via DELETE /onboardingRequests/{onboardingRequestId} and redirects to the onboarding request list.
AC6: Cancelling or dismissing the modal does not delete; user stays on the details page.

## SIMPL-31472 [API] created 2026-08-11: Return contact email in onboarding request details
AC1: NOTARY or APPLICANT, contact email provided at creation: GET /tier1/onboardingRequests/{onboardingRequestId} response contains the contact email address.
NOTES: Improves SIMPL-5236.

## SIMPL-31514 [API] created 2026-08-12: NOTARY deletes an onboarding request
AC1: NOTARY: DELETE v1/onboardingRequests/{onboardingRequestId}, exists, status 'APPROVED': 204 No Content; request, comments, rule execution results and documents deleted; linked participant stays active without reference to the request.
AC2: Status 'REJECTED': 204 No Content; request and documents deleted.
AC3: Status neither 'APPROVED' nor 'REJECTED': 409 Conflict; not deleted.
AC4: Non-existent ID: 404 Not Found.
AC5: Authenticated without NOTARY: 403 Forbidden; not deleted.
AC6: Not authenticated: 401 Unauthorized.

## SIMPL-32181 [other] created 2026-08-27: Business logs for onboarding request status changes
AC1: APPLICANT creates a request: business log with request identifier, organisation name, participant type, applicant account identifier, actor USER; business operation ONBOARDING_REQUEST_CREATED.
AC2: Status change triggered by a user from the onboarding UI: business log with request identifier, organisation name, participant type, identifier of the updating user, previous status, new status, actor USER; business operation ONBOARDING_REQUEST_STATUS_CHANGE.
AC3: Status change triggered by the evaluation engine (rule evaluation or automatic validation/rejection jobs): business log with request identifier, organisation name, participant type, previous status, new status, actor SYSTEM; business operation ONBOARDING_REQUEST_STATUS_CHANGE.
NOTES: Use common-logging-java-utils; event_log table removed (SIMPL-32182); do not log comments in business logs. Deprecates SIMPL-6619 and SIMPL-6620.
