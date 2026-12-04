# Onboarding: candidate stories from Jira (2 Dec 2026)

Search: every Story under the 33 epics that hold a story with "onboarding" in its title (epics SIMPL-25 DevSecOps and SIMPL-3675 PSO automation left out), status not "PBI Cancelled". For Barry to confirm (journal O5).

151 stories in 33 epics. Status: DevTeam PBI is ready for Implementation check 30, Ready for DG Acceptance 121. Epics marked *agent* are about credentials in the participant agent: in BP03A, but probably built by other components.

## SIMPL-2257 The onboarded participant stores its credentials in its agent (14)  *agent*

- SIMPL-13973 [ready] [UI] Participant setting up the agent for the first time - install credentials
- SIMPL-14459 [ready] [API] Participant agent communicates its Tier 1 public key to the Dataspace Governance Authority
- SIMPL-14685 [ready] [API][IMPROVEMENT] Participant agent notifies the governance authority about the new credential before credential installation
- SIMPL-15669 [ready] [UI][IMPROVEMENT] Participant agent verifies credential validity via OCSP before installation
- SIMPL-17750 [ready] [UI][IMPROVEMENT] Disable Download participant credential for APPLICANT once credential is installed
- SIMPL-17945 [ready] [UI][REFACTOR] Dataspace participant downloads credentials
- SIMPL-22408 [ready] [UI][IMPROVEMENT] Dataspace participant downloads credentials
- SIMPL-268 [ready] [UI] Applicant dataspace participant user with "approved" onboarding request download credentials archive
- SIMPL-269 [ready] [UI] Applicant dataspace participant user with "rejected" onboarding request download credentials archive
- SIMPL-282 [ready] [UI] Onboarded participant user installs the credentials (Tier2)
- SIMPL-2837 [not yet accepted] [UI] Onboarded participant user initialize the local attribute copy
- SIMPL-4042 [ready] [UI] Onboarded participant agent communicates keycloak public key to Dataspace Governance Authority
- SIMPL-5594 [ready] [UI] Dataspace participant downloads credentials
- SIMPL-5595 [ready] [UI] Dataspace participant installs the newer credential

## SIMPL-19151 Onboarding organizations via eIDAS (13)

- SIMPL-20243 [not yet accepted] [UI] Applicant uploads and reads eIDAS document on their onboarding procedure
- SIMPL-20249 [ready] [API] Applicant uploads eIDAS document on onboarding procedure template
- SIMPL-20596 [ready] [API] Governance Authority Users reads eIDAS attributes from the uploaded eIDAS document
- SIMPL-20636 [ready] [API] Applicant logged in with eIDAS retrieves application info to prefill onboarding creation form
- SIMPL-21599 [ready] [UI] Governance Authority views eIDAS attributes from the uploaded eIDAS document
- SIMPL-21602 [not yet accepted] [API] Applicant authenticated with eIDAS creates onboarding request
- SIMPL-21608 [ready] [UI] Applicant creates or resumes onboarding process after eIDAS login
- SIMPL-22684 [ready] [UI] Applicant creates or resume onboarding process after Keycloak registration
- SIMPL-22686 [ready] [API] Applicant registered with Keycloak creates an onboarding request
- SIMPL-22924 [ready] [API][IMPROVEMENT] Applicant authenticated with eIDAS creates onboarding request without prefill checks
- SIMPL-23296 [ready] [API] Authenticated applicant user retrieves their basic user information
- SIMPL-23302 [ready] [UI] Remove applicant user information input fields in the onboarding creation form
- SIMPL-23304 [not yet accepted] [UI] Deprecate the legacy onboarding request creation page

## SIMPL-2175 Onboarding Process Governance Framework - resources/documents (13)

- SIMPL-18234 [ready] [UI] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template
- SIMPL-18235 [ready] [API] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template
- SIMPL-20517 [ready] [UI][IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure templates
- SIMPL-20532 [ready] [API][IMPROVEMENT] Governance Authority Manages different document template types on onboarding procedure templates
- SIMPL-22405 [not yet accepted] [API][IMPROVEMENT] Dataspace Governance Authority updates onboarding expirationTimeframe and credentialId
- SIMPL-246 [ready] [UI] Onboarding administration dashboard - access granted
- SIMPL-255 [ready] [UI] Onboarding administration dashboard - access denied
- SIMPL-4746 [ready] [UI] Dataspace Governance Authority onboarding procedure templates summary page
- SIMPL-4747 [ready] [UI] Dataspace Governance Authority creates an onboarding procedure template for a given partipant type
- SIMPL-5114 [ready] [API] Management API for Onboarding procedure template
- SIMPL-5115 [ready] [API] Management API for mime types
- SIMPL-8410 [ready] [API] Add the "name" attribute to document templates
- SIMPL-8887 [ready] [UI] Add the "name" attribute to document templates

## SIMPL-2189 Applicant reviews onboarding request details (11)

- SIMPL-18329 [ready] [UI] [IMPROVEMENT] Applicant reads application instructions on an onboarding request
- SIMPL-19809 [ready] [API] [IMPROVEMENT] Applicant reads application instructions on an onboarding request
- SIMPL-256 [ready] [UI] Dataspace participant user view ressources/documentation
- SIMPL-263 [ready] [UI] Applicant dataspace participant user view "in progress" onboarding request
- SIMPL-264 [not yet accepted] [UI] Applicant dataspace participant user view "approved" onboarding request
- SIMPL-266 [ready] [UI] Applicant dataspace participant user view "rejected" onboarding request
- SIMPL-4637 [ready] [UI] Onboarding request summary page
- SIMPL-4652 [ready] [UI] Dataspace Governace Authority view all the documents attached to an onboarding request
- SIMPL-4653 [ready] [UI] Applicant dataspace participant view all the documents attached to an onboarding request
- SIMPL-4699 [ready] [UI] Applicant dataspace participant see rejection cause in the reject onboarding request
- SIMPL-5236 [not yet accepted] [API] Management API for Onboarding Request

## SIMPL-2205 Requesting for/Providing new resources/documentation to the onboarding requests (11)

- SIMPL-13256 [ready] [UI] [IMPROVEMENT] Ensure notary understands finalization step to request applicant revision of an onboarding request
- SIMPL-13257 [ready] [UI] [IMPROVEMENT] Ensure applicant understands new documents can be uploaded after notary revision request
- SIMPL-4649 [ready] [UI] Dataspace Governace Authority request more documents for an onboarding request
- SIMPL-4650 [ready] [UI] Applicant dataspace participant fill the request of more documents
- SIMPL-5190 [ready] [API] Dataspace Governance Authority requests additional documents for an onboarding request
- SIMPL-5193 [ready] [API] Applicant dataspace participant adds document
- SIMPL-6270 [ready] [API] Governance Authority requests a revision of the onboarding request to the Applicant
- SIMPL-6273 [ready] [API] Manage the Onboarding Request states as a state machine
- SIMPL-6275 [ready] [API] Applicant submits onboarding request for review
- SIMPL-6283 [ready] [UI] Governance Authority asks for a revision of the onboarding request to the Applicant
- SIMPL-6284 [ready] [UI] Applicant submits onboarding request for review

## SIMPL-2199 Evaluate validation rules upon applicant submission (8)

- SIMPL-10611 [ready] [API] Evaluate rule execution results to determine and update the onboarding request status
- SIMPL-10820 [ready] [API] Applicant re-submits onboarding request with validation rules for review
- SIMPL-10821 [ready] [API] Applicant submits onboarding request without validation rules for review
- SIMPL-12206 [ready] [API] Background service aborting rule evaluation of onboarding request stuck in the EVALUATING state
- SIMPL-20623 [not yet accepted] [API] Background service evaluates eIDAS rules
- SIMPL-6362 [ready] [API] Governance Authority executes validation rules manually in case of Error
- SIMPL-7924 [ready] [API] Applicant submits onboarding request with validation rules for review
- SIMPL-8226 [ready] [UI] Governance Authority executes validation rules manually in case of Error

## SIMPL-2179 Starting onboarding procedure (8)

- SIMPL-15909 [not yet accepted] [UI][IMPROVEMENT] Applicant dataspace participant user registration field validation refinement
- SIMPL-18603 [not yet accepted] [UI][IMPROVEMENT] Applicant dataspace participant user registration flow without greetings page
- SIMPL-257 [ready] [UI] Applicant dataspace participant user requests for onboarding credentials
- SIMPL-259 [ready] [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access denied
- SIMPL-260 [ready] [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted
- SIMPL-2815 [ready] [UI] Improvement on Applicant dataspace participant user requests for onboarding credentials
- SIMPL-3910 [ready] [UI] [Improvement] Applicant dataspace participant user requests for onboarding credentials
- SIMPL-5698 [ready] [UI] Applicant dataspace participant creates and submits an onboarding request

## SIMPL-2209 Approving onboarding request procedure - UI (7)

- SIMPL-271 [ready] [UI] Onboarding administration dashboard for users without NOTARY role – access denied
- SIMPL-272 [ready] [UI] Onboarding administration dashboard for users with NOTARY role – access granted
- SIMPL-273 [ready] [UI] Onboarding administration dashboard for NOTARY role – no requests
- SIMPL-274 [ready] [UI] Onboarding administration dashboard for NOTARY role – requests are present
- SIMPL-275 [ready] [UI] Onboarding administration dashboard for NOTARY role – requests ordering
- SIMPL-276 [ready] [UI] Onboarding administration dashboard for NOTARY role – requests filtering
- SIMPL-277 [ready] [UI] Onboarding administration dashboard for NOTARY role – requests detail

## SIMPL-31426 Applicant provides participant contact email during onboarding (6)

- SIMPL-31016 [not yet accepted] [UI][IMPROVEMENT] Governance authority views contact email address of an onboarding request
- SIMPL-31308 [not yet accepted] [UI][IMPROVEMENT] Applicant provides contact email address during onboarding
- SIMPL-31459 [not yet accepted] [API][IMPROVEMENT] Applicant provides organization contact email
- SIMPL-31472 [not yet accepted] [API][IMPROVEMENT] Governance authority returns contact email address in onboarding request details
- SIMPL-31473 [not yet accepted] [API][IMPROVEMENT] Governance authority returns contact email address in onboarding request list
- SIMPL-31476 [not yet accepted] [UI] Applicant views contact email address of an onboarding request

## SIMPL-24291 Applicant creates multiple onboarding requests (6)

- SIMPL-22676 [not yet accepted] [UI][IMPROVEMENT] Applicant to manage multiple onboarding requests
- SIMPL-22677 [ready] [API][IMPROVEMENT] Applicant to manage multiple onboarding requests
- SIMPL-24267 [not yet accepted] [API] [IMPROVEMENT] Enable the search by organisation name in the list of onboarding requests
- SIMPL-24268 [not yet accepted] [UI][IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details page
- SIMPL-24269 [ready] [IMPROVEMENT] Delete Applicant account only after final request rejection
- SIMPL-24271 [ready] [UI][IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page

## SIMPL-19153 Governance authority creates eIDAS rules for automated onboarding request validation (5)

- SIMPL-20250 [ready] [UI] Governance Authority creates and updates eIDAS rules on onboarding procedure templates
- SIMPL-20251 [ready] [API] Governance Authority manages eIDAS rules on onboarding procedure templates
- SIMPL-20516 [ready] [UI] Governance Authority Manages eIDAS document on onboarding procedure templates
- SIMPL-20519 [ready] [API] Governance Authority Manages eIDAS document on onboarding procedure templates
- SIMPL-20637 [ready] [API] Governance Authority retrieves the list of eIDAS attributes

## SIMPL-2187 Onboarding process submission (4)

- SIMPL-23307 [not yet accepted] [API][IMPROVEMENT] Create onboarding request by referencing the onboarding template
- SIMPL-24286 [not yet accepted] [UI][IMPROVEMENT] Create onboarding request by referencing the onboarding template id
- SIMPL-24290 [ready] [API][IMPROVEMENT] Applicant fetches the list of onboarding procedure templates
- SIMPL-5123 [ready] [API] Creating an onboarding request

## SIMPL-24264 Governance authority deletes validation rules used in existing onboarding requests (4)

- SIMPL-18911 [ready] [UI][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule
- SIMPL-24176 [ready] [API][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule
- SIMPL-24262 [ready] [UI][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request
- SIMPL-24263 [ready] [API][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request

## SIMPL-32450 Approved participant applicant submits credentials creation request (4)  *agent*

- SIMPL-15726 [ready] [UI][IMPROVEMENT] Prevent Certificate Signing Request upload if credentials are already installed
- SIMPL-17944 [ready] [UI][REFACTOR] Applicant dataspace participant submits a credentials request
- SIMPL-4636 [ready] [UI] Applicant dataspace participant submits a credentials request for my approved onboarding request
- SIMPL-5488 [ready] [API] Applicant dataspace participant submits the credentials creation

## SIMPL-2227 Rejecting onboarding request – setting an expiration timeframe (4)

- SIMPL-5691 [not yet accepted] [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure template
- SIMPL-5693 [not yet accepted] [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding requests
- SIMPL-9745 [ready] [API] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe
- SIMPL-9746 [ready] [UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe

## SIMPL-31422 Governance Authority deletes onboarding requests (3)

- SIMPL-31019 [not yet accepted] [UI] Governance authority deletes an onboarding request
- SIMPL-31514 [not yet accepted] [API] Governance authority deletes an onboarding request
- SIMPL-32181 [not yet accepted] [IMPROVEMENT] Governance Authority tracks onboarding requests status changes via business logs

## SIMPL-19831 Monitoring and warning of onboarding request status change (3)

- SIMPL-19832 [ready] Governance Authority warned when onboarding request status changes
- SIMPL-19833 [ready] Applicant warned when onboarding request status changes
- SIMPL-6620 [ready] [API] Event Log for status changes

## SIMPL-10175 Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template (3)

- SIMPL-18671 [ready] [UI] [IMPROVEMENT] Participant detail page - Assign attributes
- SIMPL-7928 [ready] [API] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template
- SIMPL-8227 [ready] [UI] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template

## SIMPL-2217 Rejecting onboarding request (3)

- SIMPL-278 [ready] [UI] Onboarding administration dashboard for NOTARY role – requests approval and rejection
- SIMPL-4697 [ready] [UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request
- SIMPL-5505 [ready] [API] Dataspace Governance Authority rejects an onboarding request

## SIMPL-31415 Applicant deletes onboarding requests (2)

- SIMPL-31018 [not yet accepted] [UI] Applicant deletes an onboarding request
- SIMPL-31515 [not yet accepted] [API] Applicant deletes an onboarding request

## SIMPL-10507 Governance authority creates presence check rules to check if a document is uploaded (2)

- SIMPL-10510 [ready] [API] Governance Authority manages presence check validation rules on onboarding procedure template
- SIMPL-10511 [ready] [UI] Governance Authority manages presence check validation rules on onboarding procedure template

## SIMPL-10508 Governance Authority creates composite rules with custom logical conditions for document validation (2)

- SIMPL-8499 [ready] [API] Governance Authority manages composite validation rules on onboarding procedure template
- SIMPL-8500 [ready] [UI] Governance Authority manages composite validation rules on onboarding procedure template

## SIMPL-11365 Dataspace governance authority selects attributes before approving the onboarding request (2)

- SIMPL-7929 [ready] [API] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request
- SIMPL-8228 [ready] [UI] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request

## SIMPL-8337 Governance authority creates content check rules for automated document validation (2)

- SIMPL-6364 [ready] [API] Governance Authority manages content check validation rules on onboarding procedure template
- SIMPL-7923 [ready] [UI] Governance Authority manages content check validation rules on onboarding procedure template

## SIMPL-2206 Dataspace governance authority and Applicant Participants make comment on onboarding request procedure - UI (2)

- SIMPL-4655 [ready] [UI] Dataspace Governace Authority write comments into an onboarding request
- SIMPL-4690 [ready] [UI] Applicant dataspace participant write comments into an onboarding request

## SIMPL-464 Dataspace governance authority selects attributes for onboarded participant (2)

- SIMPL-1148 [ready] [UI] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for applicant partipant
- SIMPL-1152 [ready] [UI] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for applicant partipant

## SIMPL-31430 Governance Authority tracks business actions on onboarding data deletions (1)

- SIMPL-31516 [not yet accepted] Governance Authority tracks business actions on onboarding data deletions

## SIMPL-10114 Background service deleting rejected onboarding requests (1)

- SIMPL-10115 [ready] [API] Background service deleting rejected onboarding requests

## SIMPL-2223 Background service rejecting onboarding requests after expiration timeframe (1)

- SIMPL-6248 [not yet accepted] [API] Automatic rejection of stale onboarding requests

## SIMPL-2210 Approving onboarding request procedure - API (1)

- SIMPL-5504 [ready] [API] Dataspace Governance Authority approves an onboarding request

## SIMPL-2208 Dataspace governance authority and Applicant Participants make comment on onboarding request procedure - API (1)

- SIMPL-5152 [ready] [API] Adding a comment to an onboarding request

## SIMPL-32443 Governance Authority issues credentials to approved data space participant (1)  *agent*

- SIMPL-324 [ready] [UI] Onboarding administration dashboard for NOTARY role – initialize the credentials creation

## SIMPL-2186 Onboarding review initialization (1)

- SIMPL-261 [ready] [UI] User Responsible for Onboarding Completes the Onboarding Request Form
