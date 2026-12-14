# Onboarding stories digest A

## SIMPL-246 [UI] created 2024-04-29: Onboarding administration dashboard, access granted (T2IAA_M)
AC1: DS governance authority user reaches the login page of the public dataspace onboarding site by clicking the Keycloak login button.
AC2: User fills the login form composed of username and password.
AC3: User with the T2IAA_M role enters the administration panel of the public dataspace onboarding site.
NOTES: As of 30/06/2025 the T2IAA_M role can access only the onboarding procedure management pages "/onboarding/administration/management/onboarding-procedures".

## SIMPL-257 [UI] created 2024-04-30: Applicant requests onboarding credentials (standard Keycloak registration)
AC1: An applicant can register a new account via standard Keycloak registration (non-eIDAS).
AC2: After registering, the applicant can successfully create an onboarding request.

## SIMPL-261 [UI] created 2024-04-30: User responsible for onboarding completes the onboarding request form
AC1: Logged in as user responsible for onboarding, the predefined onboarding request form shows all required fields clearly labeled and accessible.
AC2: Valid input in all required fields plus submit: the onboarding request is successfully submitted to the system.
AC3: After successful submission, user is redirected automatically to the application status summary page.
AC4: On the application status summary page the newly submitted request is listed with relevant details, confirming it was recorded.

## SIMPL-266 [UI] created 2024-04-30: Applicant views "rejected" onboarding request
AC1: Logged in user responsible for onboarding navigating to the onboarding request status summary page sees that page.
AC2: After a NOTARY user rejected the request, refreshing the status summary page shows status "rejected".
AC3: When marked "rejected", clicking the request details or associated link shows the rejection reason provided by the approving authority user and relevant timestamps.

## SIMPL-272 [UI] created 2024-04-30: Administration dashboard for NOTARY role, access granted
AC1: NOTARY user attempting to access the administration dashboard is redirected to the Keycloak login page configured in their agent (Tier 1).
AC2: Entering valid agent credentials on the Keycloak login page authenticates the user successfully.
AC3: Once authenticated, accessing the administration dashboard again grants access and lands on the main page or dashboard of the administration area.

## SIMPL-275 [UI] created 2024-04-30: Administration dashboard for NOTARY role, requests ordering
AC1: NOTARY user viewing the onboarding requests table list sees options to sort by "request date" or "last update date" columns.
AC2: Choosing ascending direction sorts the list ascending on the selected date column.
AC3: Choosing descending direction sorts the list descending on the selected date column.
AC4: The selected sort criterion and direction are maintained consistently across all pages of the paginated list.

## SIMPL-278 [UI] created 2024-04-30: NOTARY approves or rejects onboarding requests
AC1: On the onboarding request detailed information page in the administration dashboard, two buttons are displayed labeled "Approve" and "Reject".
AC2: Clicking "Approve" prompts the user to confirm the approval before proceeding.
AC3: Confirming the approval (clicking "Approve") processes the approval and updates the request status accordingly.
AC4: Clicking "Reject" prompts the user to confirm the rejection before proceeding.
AC5: Confirming the rejection (clicking "Reject") processes the rejection and updates the request status accordingly.
AC6: After approve or reject, the system gives clear feedback confirming the action and shows the updated status on the detailed information page.

## SIMPL-2815 [UI] created 2024-07-12: Improvement on applicant registration form for onboarding credentials
AC1: Registration form shows input fields for: "Email", "Organization name", "Participant type", "Surname", "Name", "Username", "Password", "Password confirmation".
AC2: Field rules: Email valid email format; Organization name string length > 0; Participant type selected from a combo box with "Consumer", "Application Provider", "Data Provider", "Infrastructure Provider"; Surname, Name, Username string length > 0; Password must match confirmation; password rules: at least 8 characters, at least one capital and one lowercase letter, at least one number, at least one special character/symbol; Password confirmation must match the password.
AC3: Submitting the registration form shows a greetings page displaying the login credentials.
AC4: Submitting any value not following the format description halts the submission and displays an error message.
AC5: Greetings page shows the login credentials and a link that navigates to the application submission form.

## SIMPL-4637 [UI] created 2024-09-13: Onboarding request summary page (APPLICANT)
AC1: Onboarding request summary page shows: participant type specified; status of the onboarding request ("in progress", "approved", "rejected"); link to the CSR document if request approved and CSR uploaded, with subject information shown (nothing if pending, rejected or CSR not uploaded); Dataspace Authority username managing the request (if any); last update date; complete list of additional documents (those requested at creation and those requested during review).
AC2: If approved and CSR uploaded, a link to download the credentials is shown.
AC3: If rejected, the reason for the rejection is shown.
AC4: Page shows a text input field and a submit button to submit a rich text comment about the onboarding request.
AC5: After saving a comment, it is displayed below the onboarding request details with a timestamp.
NOTES: Comments use the eUI Discussion Thread component; comments are communication towards GA users with the Tier 2 authorization operator role.

## SIMPL-4652 [UI] created 2024-09-13: NOTARY views all documents attached to an onboarding request
AC1: On a specific onboarding request information page, a NOTARY sees a section that displays all documents attached to the request.
AC2: NOTARY can click a download link or button to download a document to the local machine.
AC3: Downloaded document is provided in its original format and with original contents.
AC4: After reviewing a document, NOTARY can update the onboarding request status, write a new comment or ask for more documents.

## SIMPL-4690 [UI] created 2024-09-16: Applicant writes comments into an onboarding request
AC1: On the onboarding request summary page, for a request not yet approved or rejected, the applicant sees a comment box or text area allowing a rich text comment.
AC2: Applicant can type a comment into the comment box or text area.
AC3: Applicant can submit and save the comment and see it displayed below the comment box or text area.
AC4: Saved comment is displayed on the onboarding request summary page with a timestamp and the applicant username.
AC5: Applicant can view the comment history, including all previous comments by themself and by NOTARY users.
NOTES: Uses the eUI Discussion Thread component.

## SIMPL-4746 [UI] created 2024-09-16: GA onboarding procedure templates summary page (T2IAA_M)
AC1: Onboarding procedures summary page has a tabular structure, one tab per participant type.
AC2: Clicking a tab displays the onboarding procedure for that participant type.
AC3: Page provides an editing interface to change procedures.
AC4: Page provides a creation interface to create new procedures from scratch.
AC5: Each tab displays the participant type name and the onboarding procedure details, such as the needed documents to submit.

## SIMPL-5115 [API] created 2024-09-23: Management API for mime types (T2IAA_M)
AC1: With T2IAA_M, GET "/mime-type/{id}" returns 200 OK with the requested mime type details.
AC2: With T2IAA_M, PUT "/mime-type/{id}" with required parameters returns 200 OK with the updated mime type details.
AC3: With T2IAA_M, DELETE "/mime-type/{id}" returns 204 No Content and the mime type is removed.
AC4: With T2IAA_M, POST "/mime-type" with required parameters returns 201 Created with the new mime type details.
AC5: With T2IAA_M, GET "/mime-type" returns 200 OK with a list of all mime types.
AC6: Without T2IAA_M, any GET, POST, PUT or DELETE to any "/mime-type" endpoint returns 403 Forbidden with an error message indicating insufficient permissions.

## SIMPL-5190 [API] created 2024-09-24: GA (NOTARY) requests additional documents for an onboarding request
AC1: NOTARY can POST to "/onboarding-request/{id}/document" with a valid payload; empty or null payload returns 400 Bad Request with a message that the payload is required.
AC2: Payload that is not a valid JSON object returns 400 Bad Request with a message that the payload is malformed.
AC3: For each requested document the request object specifies the expected mime type (RFC6838) and a description of the purpose.
AC4: Document request object missing "mimeType" returns 400 Bad Request with a message that the "mimeType" field is required.
AC5: Document request object missing "description" returns 400 Bad Request with a message that the "description" field is required.
AC6: Invalid "mimeType" value (not RFC6838) returns 400 Bad Request with a message that the "mimeType" value is invalid.
AC7: After a successful request, retrieving the onboarding request shows the newly requested document among its documents.
AC8: If the referenced document template cannot be resolved to a valid document template entity, returns 404 Not Found with a message that the document template cannot be found.
AC9: Unexpected error while processing returns 500 Internal Server Error with a message that an unexpected error occurred.
NOTES: Only for requests not yet approved or rejected.

## SIMPL-5488 [API] created 2024-10-01: Applicant submits the CSR for credentials creation
AC1: Logged in and authorized user sends PUT "/participants/{participantId}/csr" with a valid PEM CSR and a participant identifier reference: 201 Created, body contains the information in the uploaded CSR.
AC2: CSR must be PEM-encoded; if not properly formatted (incomplete or not PEM) returns 400 Bad Request.
AC3: System verifies the onboarding request is: AC3.1 Approved; AC3.2 belongs to the user making the call.
AC4: Valid CSR plus participant identifier belonging to the applicant: system processes and stores the CSR related to the approved participant.
AC5: If the onboarding request is not approved or does not belong to the user, returns 401 Unauthorized.
AC6: Invalid or non-existent participant identifier on PUT returns 404 Not Found.

## SIMPL-5594 [UI] created 2024-10-02: Dataspace participant downloads credentials
AC1: On the onboarding request summary page, when the request is approved, the CSR has been uploaded and the credentials renewed, the page displays a "Download Credentials" button.
AC2: Clicking "Download Credentials" (approved, credentials renewed) downloads the latest renewed credential.
AC3: If the request is pending or rejected, or the CSR has not been uploaded, the "Download Credentials" button is not displayed.
AC4: On successful retrieval after clicking "Download Credentials", the credential file is downloaded and a success message is displayed.

## SIMPL-5698 [UI] created 2024-10-04: Applicant creates and submits an onboarding request (dynamic from template)
AC1: Selecting a participant type dynamically fills the onboarding request form with the onboarding procedure template for that participant type.
AC2: Selecting a participant type and submitting the documents required by the template creates and stores the onboarding request.
AC3: If not all required documents for the selected participant type are provided, the system does not allow submitting.
AC4: Submitting with all required documents shows a confirmation message that the request was successfully created and submitted.
AC5: If the template does not exist or fails to load, the UI shows "No onboarding procedure is defined for the selected participant type at the moment," and the process is halted (no submit possible).

## SIMPL-6273 [API] created 2024-10-16: Manage onboarding request states as a state machine
AC1: Approval (SIMPL-5504), rejection (SIMPL-5505), submission (SIMPL-6284) and request for revision (SIMPL-6270) logic use the state machine to validate state changes.
AC2: System keeps track of the timestamp of the latest state change.
NOTES: Transitions are enforced by current state and the user role (APPLICANT or NOTARY).

## SIMPL-6284 [UI] created 2024-10-17: Applicant submits onboarding request for review
AC1: APPLICANT on the onboarding request summary page of a request with status IN PROGRESS sees a "Submit" button.
AC2: Clicking "Submit" prompts for confirmation before proceeding.
AC3: Confirming (clicking "Submit") processes the action and updates the status from IN PROGRESS to IN REVIEW.
AC4: After submitting, the system gives clear feedback and displays the updated status on the detailed information page.
AC5: If the request does not contain all mandatory documents, "Submit" is visible but disabled.
AC6: APPLICANT with request IN PROGRESS sees the expiration date of the request and that the request must be submitted to start review.
AC7: If the request is not IN PROGRESS, "Submit" is visible but disabled (cannot submit while IN REVIEW, APPROVED or REJECTED).
AC8: If the request is not IN PROGRESS, the sections to add comments and submit new documents are disabled.

## SIMPL-6620 [API] created 2024-10-25: Event log for status changes
AC1: When the onboarding request state changes due to an action of the involved parties, an event of type "STATUS CHANGED" is inserted into the event log table (Onboarding Request Event Log).

## SIMPL-7928 [API] created 2024-11-28: GA selects security identity attributes for an onboarding procedure template (T2IAA_M)
AC1: For a just-created template, GET "/onboardingProcedureTemplates/{id}/identityAttributes" returns 200 OK with an empty list.
AC2: For a template already linked to attributes, PUT "/onboardingProcedureTemplates/{id}/identityAttributes" with a non-empty list returns 204 No Content; only the provided attributes are linked, previously linked ones not in the request are unlinked.
AC3: PUT with one or more invalid or non-existing identity attribute codes returns 400 Bad Request with a problem-details body describing the invalid parameter or value.
AC4: PUT with invalid body structure or format (missing required fields, wrong types, malformed JSON) returns 400 Bad Request with problem-details indicating the invalid parameter and issue.
AC5: Without T2IAA_M, PUT returns 403 Forbidden with problem-details stating missing permissions.

## SIMPL-8227 [UI] created 2024-12-04: GA selects identity attributes for an onboarding procedure template via UI (T2IAA_M)
AC1: On the details page of a newly created onboarding template, opening the Identity Attributes tab shows an empty list and an "Edit Attributes" button.
AC2: Opening the Identity Attributes tab and clicking "Edit Attributes" shows an empty list and an "Add Attribute" button.
AC3: Clicking "Add Attribute" shows a pop-up window to choose a subset of identity attributes pre-defined for the data space.
AC4: In the pop-up, selecting one or more attributes and clicking the add button closes the popup and adds the attribute(s) to the template; clicking the SAVE button confirms the selection.
AC5: Clicking the "trash" icon on an attribute and then SAVE unlinks it from the template, and the Identity Attributes section switches to read only state showing the "Edit attributes" button.

## SIMPL-8499 [API] created 2024-12-11: GA manages COMPOSITE validation rules on onboarding procedure template (T2IAA_M)
AC1: GET "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules" returns all composite rules for the template.
AC2: POST "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules" with ruleType "COMPOSITE", all required parameters and at least two child rules returns 201 Created and the rule is created.
AC3: PUT "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}" with all required parameters (at least two child rules) returns 200 OK and the rule is updated.
AC4: PUT with invalid parameters returns 400 BAD REQUEST and the update is rejected.
AC5: POST or PUT of a COMPOSITE rule with fewer than two child rules returns 400 BAD REQUEST and is rejected.
AC6: PUT changing the rule type to something other than COMPOSITE returns 400 Bad Request and is rejected.
AC7: Without T2IAA_M, any GET, POST, PUT on the validationRules APIs returns 403 Forbidden.
NOTES: Composite rules form a hierarchical tree combining content check and presence check rules. API defined in SIMPL-10756.

## SIMPL-9745 [API] created 2025-01-15: Time unit for onboarding procedure template expiration timeframe (T2IAA_M)
AC1: POST "/onboardingTemplates/{participantTypeId}" with "timeUnit" plus "expirationTimeFrame" in body returns 201 Created; body contains both "expirationTimeFrame" and "timeUnit".
AC2: PUT "/onboardingTemplates/{participantTypeId}" with "timeUnit" plus "expirationTimeFrame" returns 200 OK; body contains both fields.
AC3: GET "/onboardingTemplates/{participantTypeId}" returns 200 OK; body contains both "expirationTimeFrame" and "timeUnit".
NOTES: Time units named in the story: HOURS, DAYS, YEARS (description also mentions MONTH(S), e.g. 6 + MONTH(S) instead of seconds). Since v2.X (API v1, SIMPL-7383): create is POST "/onboardingProcedureTemplates"; update is "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}" (note says POST); read is GET "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}".

## SIMPL-10510 [API] created 2025-02-18: GA manages PRESENCE CHECK validation rules (T2IAA_M)
AC1: GET "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules" returns all rules specified for the template.
AC2: POST "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules" with ruleType "DOCUMENT_PRESENCE_CHECK" and required parameters returns 201 Created and the rule is created.
AC3: PUT "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}" with required parameters returns 200 OK and the rule is updated.
AC4: PUT with invalid parameters returns 400 bad request and the update is rejected.
AC5: PUT with a ruleType different from PRESENCE CHECK returns 400 bad request and the update is rejected.
AC6: Without T2IAA_M, any GET, POST, PUT on the validationRules APIs returns 403 Forbidden.

## SIMPL-10820 [API] created 2025-02-28: Applicant re-submits onboarding request with validation rules
AC1: Request IN PROGRESS after rejection, a document with linked rules updated: POST "/onboardingRequests/{id}/submit" returns 204 No Content and status becomes EVALUATING.
AC2: Request IN PROGRESS after rejection, at least one document completed rule validation with ERROR or FAULT outcome: POST submit returns 204 No Content and status becomes EVALUATING.
AC3: Request IN PROGRESS after rejection, all uploaded documents completed validation with SUCCESS and no document updated: POST submit returns 204 No Content and status becomes IN REVIEW.
AC4: Request NOT IN PROGRESS: POST submit returns 400 Bad request with error message "Operation not permitted".

## SIMPL-13256 [UI] created 2025-05-14: NOTARY understands revision request step (label changes)
AC1: When NOTARY adds an additional document request to a request IN REVIEW, the popup shows a message that an explicit revision request is needed for the applicant to upload, e.g. "Make sure to click the "Request review" button to allow the applicant to upload this document."
AC2: For an added document request on a request IN REVIEW, the list shows the same kind of message next to the document (e.g. "Make sure to click the "Request review" button to allow the applicant to upload this document.").
AC3: For an added document request on a request in a status other than IN REVIEW, the list shows a message next to the document stating that the applicant has not uploaded the document.

## SIMPL-15909 [UI] created 2025-07-23: Applicant registration field validation refinement
AC1: Registration form shows input fields: "Email", "Password", "Password confirmation", "First Name", "Last Name".
AC2: Constraints: Email required, valid format, length > 0 and <= 255; Password required, length 10 to 64, at least 1 uppercase, at least 1 lowercase, at least 1 special character, must not contain the username, must not equal the email address; Password confirmation required, must match password; Last Name required, non-empty, length <= 64; First Name required, non-empty, length <= 64.
AC3: Submitting with all valid values shows the organisation and participant selection page.

## SIMPL-17945 [UI] created 2025-09-08: Download credentials refactor (v2 endpoint)
AC1: APPLICANT, request approved and CSR uploaded: onboarding request summary page displays a "Download Credentials" button.
AC2: Request approved, clicking "Download Credentials" invokes POST "tier1/v2/participants/{participantId}/credentials" and the credential is downloaded.
AC3: Request pending or rejected, or CSR not uploaded: the "Download Credentials" button is disabled.
AC4: On successful retrieval via the API, the credential file is downloaded and a success message is displayed.

## SIMPL-18329 [UI] created 2025-09-12: Applicant reads application instructions on an onboarding request
AC1: APPLICANT opening the Onboarding Request page, when onboarding instructions are filled in the related onboarding procedure template, sees these instructions displayed.
NOTES: New field "application instructions" on the onboarding procedure template, shown on the summary page (extends SIMPL-4637).

## SIMPL-18911 [UI] created 2025-10-02: Prevent deletion of a document template linked to a validation rule (T2IAA_M)
AC1: Trying to delete a document template that is linked to a validation rule shows a message that the document cannot be deleted because it is linked to one or more validation rules.

## SIMPL-19833 [other] created 2025-10-22: Applicant warned by e-mail when onboarding request status changes
AC1: NOTARY approves, status becomes APPROVED: applicant receives e-mail with applicant organisation name, new status, request creation date, and link to open the request details.
AC2: Request automatically approved, status APPROVED: same e-mail and contents.
AC3: NOTARY rejects, status REJECTED: same e-mail and contents.
AC4: NOTARY requests a revision, status IN PROGRESS: same e-mail and contents.
AC5: Request automatically temporarily rejected, status IN PROGRESS: same e-mail and contents.
AC6: Request expires: applicant receives e-mail about deletion with organisation name, new status and request creation date.
NOTES: Mail AC1 to AC5: subject "[Applicant Organisation Name] - Onboarding Request [New Status]"; body "Dear [FirstName]," / "Your onboarding request for [Applicant Organisation Name], created on [Onboarding Request Creation Date] has been updated to [New Status]." / "To review the request, open the following link: [Link to Onboarding Request]" / "Thank you". Mail AC6: subject "[Applicant Organisation Name] - Onboarding Request Deleted"; body "Dear [FirstName]," / "Your onboarding request for [Applicant Organisation Name], created on [Onboarding Request Creation Date] has been deleted due to inactivity." / "To start a new onboarding application, open the following link: [Link to Onboarding Request]" / "Thank you".

## SIMPL-20250 [UI] created 2025-11-03: GA creates and updates eIDAS rules on onboarding procedure templates (T2IAA_M)
AC1: eIDAS login enabled: in the Rules tab, clicking "Edit Rules" then "Add Rules" shows a dropdown containing "eIDAS rule".
AC2: eIDAS enabled but no eIDAS document template created: "eIDAS rule" item is not clickable and below the "eIDAS document" label the message "Please create an eIDAS document template to enable eIDAS rules" is shown.
AC3: eIDAS enabled and eIDAS document template created: "eIDAS rule" item is clickable.
AC4: Creating a new eIDAS rule shows a form with: required "Rule Name" (max 255 chars); required "Rule Description" (max 500 chars); required "Document" select prepopulated with the eIDAS document template name; required "Valid From" and optional "Valid To"; required "Applicable To" radio with "Natural Person" and "Legal Person"; required "eIDAS Attribute" dropdown (one attribute, filtered by natural or legal person); required "Condition" dropdown with "IS PRESENT" or "CONTAINS"; "Value" field enabled and required only when condition is "CONTAINS"; "enabled" checkbox; "Autoapprove" checkbox; "Required" checkbox.
AC5: Filling all required fields (and optional) with valid data makes the "Save Changes" button active.
AC6: Editing an existing eIDAS rule with valid data enables "Save Changes" for the update.
AC7: Clicking enabled "Save Changes" saves the rule.
AC8: eIDAS login disabled: "Edit Rules" then "Add Rules" dropdown does not contain "eIDAS rule".
AC9: Frontend deployment documentation shows the property to enable or disable the eIDAS login feature, and that it is disabled by default.
NOTES: eIDAS feature is disabled by default in the onboarding frontend and enabled at deployment time.

## SIMPL-20517 [UI] created 2025-11-10: GA chooses document template type on onboarding procedure templates (T2IAA_M)
AC1: Clicking "Edit Documents" then "Add Documents" shows a dropdown list containing at least the default item "User Upload".
NOTES: Document types: UPLOAD (always enabled) and EIDAS_REMOTE_FETCH (only when the eIDAS feature is enabled at deployment). Add document button opens a dropdown instead of the creation form directly.

## SIMPL-20596 [API] created 2025-11-12: Read eIDAS attributes from uploaded eIDAS document (APPLICANT, NOTARY)
AC1: APPLICANT who uploaded the eIDAS document: GET "/onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes" on the eIDAS document returns 200 OK with list of attribute name and value.
AC2: NOTARY, applicant uploaded eIDAS document: same GET returns 200 OK with list of attribute name and value of the applicant.
AC3: APPLICANT without uploaded eIDAS document: returns 400 Bad Request with message "eIDAS attributes are available only after the upload of an eIDAS document".
AC4: NOTARY, applicant has not uploaded eIDAS document: returns 400 Bad Request with message "eIDAS attributes are available only after the upload of an eIDAS document".
AC5: APPLICANT calling on a document not in their onboarding request: 403 Forbidden.
AC6: APPLICANT or NOTARY calling on an existing, permitted document of type other than eIDAS: 400 Bad Request with message "eIDAS attributes are available only on documents of type eIDAS".
AC7: Role other than APPLICANT or NOTARY: 403 Forbidden.
AC8: Not authenticated: 401 Unauthorized.

## SIMPL-20637 [API] created 2025-11-12: GA retrieves the list of eIDAS attributes (T2IAA_M)
AC1: T2IAA_M and eIDAS login enabled in backend: GET "/eidasAttributes" returns all eIDAS attributes; each item has eIDAS URI, eIDAS URI friendly name, human readable name, personType ("NATURAL_PERSON" or "LEGAL_PERSON"), category ("MANDATORY_MDS", "OPTIONAL_MDS", "COMMON", "SECTOR_SPECIFIC").
AC2: Without T2IAA_M: GET "/eidasAttributes" returns 403 Forbidden.
AC3: Not authenticated: 401 Unauthorized.
AC4: T2IAA_M but eIDAS login disabled in backend: 403 forbidden with message "eIDAS Login feature disabled".
AC5: Backend deployment documentation shows the property to enable or disable eIDAS login, disabled by default.

## SIMPL-21608 [UI] created 2025-12-01: Applicant creates or resumes onboarding after eIDAS login
AC1: eIDAS login enabled in frontend: public onboarding page shows a "Login with eIDAS" button.
AC2: Clicking "Login with eIDAS" redirects to the eIDAS login page.
AC3: After completing eIDAS login (new user), redirected to the new onboarding request creation page with a form requiring first name, last name, email, organisation name and participant type.
AC4: Applicant with a past onboarding request via eID: after eIDAS login, redirected to the onboarding request details page.
AC5: Authenticated with a method other than eIDAS and navigating to the new onboarding request creation page: redirected to own onboarding request.
AC6: Opening the create page invokes GET "v1/user/onboardingData"; form populated with that data; API data cannot be modified. (Deprecated by SIMPL-24271.)
AC7: Clicking submit on a completed form invokes POST "tier1/v2/onboardingRequests" and redirects to the newly created onboarding request.
NOTES: Public onboarding page route "/onboarding/application/info". eIDAS feature disabled by default, enabled at deployment. Old creation page stays for non-eIDAS users.

## SIMPL-22676 [UI] created 2025-12-30: Applicant manages multiple onboarding requests
AC1: No past requests: clicking Access Onboarding Portal on home page ("onboarding/application/info") and logging in redirects to "/onboarding/application/onboarding-requests", with message "There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info." and a button to create the first request.
AC2: Past requests: after login redirected to "/onboarding/application/onboarding-requests"; button to create a new request; paginated list with columns "Request Status", "Organisation Name", "Participant Type", "Request Date", "Last change date", "Actions"; filter by Request Status and Organisation name; sort by Organisation Name, Request Date and Last change date.
AC3: Clicking the eye icon in the Actions column redirects to "/onboarding/application/onboarding-requests/{onboardingRequestId}".
AC4: Opening legacy page "/onboarding/application/additional-request" redirects to "/onboarding/application/onboarding-requests".
AC5: Opening "/onboarding/application/onboarding-requests/{onboardingRequestId}" for a request that does not belong to the user or does not exist shows a page stating the user does not have permission to see the page.
AC6: Creating a new onboarding request redirects to the newly created request detail page.

## SIMPL-22686 [API] created 2025-12-31: Keycloak-registered applicant creates an onboarding request
AC1: Registered via Keycloak, no request yet, no roles, no pending role request: POST "v2/onboardingRequests" with organisation name and participant type returns 201 Created; request created; APPLICANT role assigned; Keycloak profile info linked to the request.
AC2: Same preconditions, participant type or organisation name missing: 400 Bad Request with message naming the missing field.
AC3: Already created a request: POST returns 409 Conflict with message that an applicant can create only one onboarding request.
AC4: Logged in with a role other than APPLICANT: 403 Forbidden.
AC5: Not authenticated: 401 Unauthorized.
AC6: Authenticated with pending open roles requests: 403 Forbidden.
NOTES: Verify via GET "/onboardingRequest/{onboardingRequestsId}" that applicant info is in the response. (AC3 single-request rule is later superseded in UI by SIMPL-22676 multiple requests.)

## SIMPL-23302 [UI] created 2026-01-21: Remove applicant user info input fields from onboarding creation form
AC1: New user clicking "Access Onboarding Portal", redirected to Keycloak login, registering via Keycloak form or external IdP (eIDAS): after registration sees the onboarding request creation form with only participant type and organization name; first name, last name and email are not prompted.
AC2: Submitting with participant type and organization name automatically links the applicant information to the onboarding request.

## SIMPL-24176 [API] created 2026-02-18: Prevent deletion of a document template linked to a validation rule (T2IAA_M)
AC1: Template has a document template linked by a rule; PUT "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}" with that document template absent from body returns 422 with a message that the document cannot be deleted because it is used by an onboarding validation rule.
NOTES: No separate delete API for document templates; updates go through PUT on the template.

## SIMPL-24267 [API] created 2026-02-20: Search onboarding requests by organisation name
AC1: APPLICANT: GET "/onboardingRequests?organization={organizationName}" returns 200 OK with own requests whose organisation name contains the query (case-insensitive).
AC2: NOTARY: same GET returns 200 OK with requests whose organisation name contains the query (case-insensitive).

## SIMPL-24271 [UI] created 2026-02-20: Do not prefill organisation name on onboarding creation page
AC1: (Deprecates AC6 of SIMPL-21608) Opening the create onboarding request page does NOT invoke GET "v1/user/onboardingData"; form is NOT populated from the API; organisation name must be entered manually.

## SIMPL-31016 [UI] created 2026-07-31: NOTARY views contact email of an onboarding request
AC1: NOTARY opening the onboarding request details page ("identity-provider/onboarding-requests/{onboardingRequestId}") sees the contact email provided by the applicant (when provided).

## SIMPL-31308 [UI] created 2026-08-10: Applicant provides contact email during onboarding
AC1: APPLICANT opening "/onboarding/application/create-onboarding-request" sees an "Organization contact email" input field (mandatory); its label has a tooltip "This email will be used to contact your organisation once onboarded, and can differ from your own account email."
AC2: Filling all mandatory fields including a valid contact email enables the "Submit" button.

## SIMPL-31473 [API] created 2026-08-11: Contact email returned in onboarding request list
AC1: NOTARY or APPLICANT invoking GET "/v1/onboardingRequests": each returned onboarding request for which the applicant provided a contact email contains the contact email address.

## SIMPL-31515 [API] created 2026-08-12: Applicant deletes an onboarding request
AC1: APPLICANT, DELETE "v1/onboardingRequests/{onboardingRequestId}", request exists, owned, status 'IN PROGRESS', 'IN REVIEW' or 'EVALUATING': 204 No Content; request, its comments, rule execution results and associated documents are deleted.
AC2: Owned request with status 'APPROVED': 409 Conflict, not deleted.
AC3: Owned request with status 'REJECTED': 409 Conflict, not deleted.
AC4: Existing request not owned by the user: 403 Forbidden, not deleted.
AC5: Request does not exist: 404 Not Found.
AC6: Authenticated without APPLICANT role: 403 Forbidden, not deleted.
AC7: Not authenticated: 401 Unauthorized.
