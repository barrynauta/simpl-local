@ui
Feature: UI credential block and eIDAS document on the applicant's request page
  The CSR and credential block shows only on an APPROVED request (D78). CSR upload calls the Identity Provider
  PUT tier1/v2/participants/{participantId}/csr and is disabled once the request has a credentialId. The download
  button shows once a CSR is uploaded. The first download issues a credential, stores its id with PATCH and
  downloads certificate.pem; later downloads fetch the same credential. The Identity Provider is the WireMock stub.
  The eIDAS document part follows D24 and D53.

  @AC_SIMPL-4636_AC1 @AC_SIMPL-17944_AC1 @AC_SIMPL-15726_AC1 @D78
  Scenario: An approved request without a credential offers the CSR input
    Given applicant1 has an onboarding request "R1" in status APPROVED
    When in the UI, I open request "R1" as applicant1
    Then in the UI, I see a field to upload or paste a CSR
    And in the UI, the CSR input and its upload button are enabled

  @AC_SIMPL-4636_AC2 @AC_SIMPL-4636_AC3 @AC_SIMPL-4636_AC5 @AC_SIMPL-17944_AC2 @AC_SIMPL-17944_AC4 @D78
  Scenario: A valid CSR is sent to the Identity Provider and confirmed
    Given applicant1 has an onboarding request "R1" in status APPROVED
    When in the UI, I open request "R1" as applicant1
    And in the UI, I submit the valid CSR from "fixtures/documents/valid.csr"
    Then in the UI, the Identity Provider stub received PUT tier1/v2/participants/{participantId}/csr with that CSR
    And in the UI, I see a message that the CSR was processed

  @AC_SIMPL-4636_AC4 @AC_SIMPL-17944_AC3 @D78 @negative
  Scenario: An invalid CSR shows an error and issues no credential
    Given applicant1 has an onboarding request "R1" in status APPROVED
    When in the UI, I open request "R1" as applicant1
    And in the UI, I submit the CSR text "not a csr {RID}"
    Then in the UI, I see an error message that the CSR is invalid
    And in the UI, the Identity Provider stub received no credential issuance for request "R1"

  @AC_SIMPL-15726_AC2 @D78
  Scenario: Once a credential is linked the CSR upload is disabled with a message
    Given a credential id is known as "CRED"
    And applicant1 has an onboarding request "R1" in status APPROVED
    And applicant1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the CSR upload button is disabled
    And in the UI, I see a message that the credential is already installed

  @AC_SIMPL-22408_AC1 @AC_SIMPL-17945_AC1 @AC_SIMPL-5594_AC1 @AC_SIMPL-17750_AC1 @AC_SIMPL-4637_AC3 @D78
  Scenario: An approved request with an uploaded CSR shows the download button
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And in the UI, the Identity Provider stub reports an installed CSR for the participant of request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the "Download Credentials" button is shown and enabled

  @AC_SIMPL-22408_AC2 @AC_SIMPL-22408_AC4 @AC_SIMPL-17945_AC2 @AC_SIMPL-17945_AC4 @AC_SIMPL-5594_AC4 @D78 @D18
  Scenario: The first download issues a credential, stores its id and downloads the certificate
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And in the UI, the Identity Provider stub reports an installed CSR for the participant of request "R1"
    When in the UI, I open request "R1" as applicant1
    And in the UI, I click "Download Credentials"
    Then in the UI, the Identity Provider stub received POST tier1/v2/participants/{participantId}/credentials
    And in the UI, the browser downloads "certificate.pem"
    And in the UI, I see a success message
    When applicant1 reads request "R1"
    Then the response field "credentialId" is not empty

  @AC_SIMPL-22408_AC3 @AC_SIMPL-17750_AC2 @D78
  Scenario: A linked credential is downloaded again without issuing a new one
    Given a credential id is known as "CRED"
    And applicant1 has an onboarding request "R1" in status APPROVED
    And applicant1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    And in the UI, the Identity Provider stub reports an installed CSR for the participant of request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the "Download Credentials" button is enabled
    When in the UI, I click "Download Credentials"
    Then in the UI, the Identity Provider stub received GET /credentials/{CRED}
    And in the UI, the Identity Provider stub received no new credential issuance
    And in the UI, the browser downloads "certificate.pem"

  @AC_SIMPL-22408_AC5 @AC_SIMPL-17945_AC3 @AC_SIMPL-5594_AC3 @D78
  Scenario Outline: The download button is not displayed without an approved request and a CSR
    Given applicant1 has an onboarding request "R1" in status <status>
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the "Download Credentials" button is not displayed

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |
      | REJECTED    |
      | APPROVED    |

  @AC_SIMPL-22408_AC6 @D78 @negative
  Scenario: A failing credential call shows an error and downloads nothing
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And in the UI, the Identity Provider stub reports an installed CSR for the participant of request "R1"
    And in the UI, the Identity Provider stub fails credential issuance with status 500
    When in the UI, I open request "R1" as applicant1
    And in the UI, I click "Download Credentials"
    Then in the UI, I see an error message
    And in the UI, no file is downloaded

  @AC_SIMPL-268_AC1 @AC_SIMPL-268_AC2 @AC_SIMPL-268_AC3 @AC_SIMPL-5594_AC2 @D78 @wip
  Scenario: Superseded credential archive and renewed credential download
    Given in the UI, D78 replaces the credentials archive and the renewed credential with certificate.pem
    Then in the UI, there is no separate behaviour to test

  @AC_SIMPL-20243_AC1 @AC_SIMPL-20243_AC2 @D24
  Scenario: An eIDAS applicant sees the eIDAS document with an enabled retrieve button
    Given the flow template is prepared
    And eidas1 has an onboarding request "R1"
    When in the UI, I log in through eIDAS as eidas1 and open request "R1"
    Then in the UI, the document list contains the eIDAS document
    And in the UI, the button "Retrieve My eIDAS Data" is enabled

  @AC_SIMPL-20243_AC3 @AC_SIMPL-20243_AC4 @D24 @D53
  Scenario: Retrieving the eIDAS data shows the view button and the attributes
    Given the flow template is prepared
    And eidas1 has an onboarding request "R1"
    When in the UI, I log in through eIDAS as eidas1 and open request "R1"
    And in the UI, I click "Retrieve My eIDAS Data"
    Then in the UI, the button "View My eIDAS Data" appears
    When in the UI, I click "View My eIDAS Data"
    Then in the UI, a popup shows the eIDAS identity attributes of eidas1

  @AC_SIMPL-20243_AC5 @D24 @negative
  Scenario: A user who did not log in through eIDAS sees the note on the eIDAS document
    Given the flow template is prepared
    And applicant1 has an onboarding request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the document list contains the eIDAS document
    And in the UI, the eIDAS document shows the note "Only users authenticated via eIDAS can upload this document."

  @AC_SIMPL-20243_AC6 @AC_SIMPL-20243_AC7 @wip
  Scenario: A failing eIDAS call shows an error message
    Given in the UI, the eIDAS attribute API call will fail
    When in the UI, I click "Retrieve My eIDAS Data" or "View My eIDAS Data"
    Then in the UI, I see an error message
