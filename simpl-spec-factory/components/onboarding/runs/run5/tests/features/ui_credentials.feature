@ui
Feature: UI for the applicant: CSR upload and credential download on an approved request
  Gherkin only. Step 60 adds the browser steps. D78 decides this block: it shows only on an APPROVED
  request; the CSR goes to the Identity Provider (PUT tier1/v2/participants/{participantId}/csr) with a
  success or error message; the CSR upload is disabled, with a message, once the request has a
  credentialId; the download button is not displayed until a CSR is uploaded (installedCSR); the first
  click issues the credential (POST .../credentials), stores its id (PATCH /v1/onboardingRequests/{id})
  and downloads certificate.pem; later clicks download the same credential (GET /credentials/{id})
  without issuing a new one; any failure shows an error and no file. The archive of SIMPL-268 and the
  renewed credential of SIMPL-5594/AC2 are superseded and not built. The Identity Provider answers come
  from the IdP stubs of the suite, valid against their contract (D78, E6).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ CSR upload (SIMPL-4636, 17944, 15726)

  @ui @AC_SIMPL-4636_AC1 @AC_SIMPL-17944_AC1 @AC_SIMPL-15726_AC1 @D78
  Scenario: An approved request without a credential shows an enabled CSR upload
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the page shows a field to upload or paste a CSR
    And the CSR input and its upload button are enabled

  @ui @D78 @negative
  Scenario Outline: A request in <status> shows no CSR block
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the page does not show a field to upload a CSR

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |
      | REJECTED    |

  @ui @AC_SIMPL-4636_AC2 @AC_SIMPL-4636_AC3 @AC_SIMPL-4636_AC5 @AC_SIMPL-17944_AC2 @AC_SIMPL-17944_AC4 @D78
  Scenario: A valid CSR is sent to the Identity Provider and a success message is shown
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    And I mark the stub journal
    When "applicant1" opens the detail page of "R1"
    And "applicant1" uploads the fixture CSR "valid" and submits it
    Then the Identity Provider received 1 CSR upload calls since the mark
    And the page shows a message that the CSR was processed successfully

  @ui @AC_SIMPL-4636_AC4 @AC_SIMPL-17944_AC3 @D78 @negative
  Scenario: A CSR that the Identity Provider refuses shows an error and no credential is issued
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And the Identity Provider answers the CSR upload with status 400
    And "applicant1" is logged in to the onboarding UI
    And I mark the stub journal
    When "applicant1" opens the detail page of "R1"
    And "applicant1" uploads the fixture CSR "malformed" and submits it
    Then the page shows a message that the CSR is invalid
    And the Identity Provider received 0 credential creation calls since the mark
    And the page does not show the button "Download Credentials"

  @ui @AC_SIMPL-15726_AC2 @D78 @D18
  Scenario: Once the request has a credentialId the CSR upload is disabled with a message
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{CREDENTIAL_ID}"}
      """
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the CSR input and its upload button are disabled
    And the page shows a message that the credential is already installed

  # ------------------------------------------------------------------ download (SIMPL-17945, 22408, 5594, 17750, 268)

  @ui @AC_SIMPL-22408_AC5 @AC_SIMPL-17945_AC3 @AC_SIMPL-5594_AC3 @D78 @negative
  Scenario Outline: The "Download Credentials" button is not displayed when <case>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And the Identity Provider reports <csr> for the participant
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the page does not show the button "Download Credentials"

    Examples:
      | case                         | status      | csr                 |
      | the request is in progress   | IN_PROGRESS | an installed CSR    |
      | the request is in review     | IN_REVIEW   | an installed CSR    |
      | the request is rejected      | REJECTED    | an installed CSR    |
      | no CSR has been uploaded     | APPROVED    | no installed CSR    |

  @ui @AC_SIMPL-22408_AC1 @AC_SIMPL-17945_AC1 @AC_SIMPL-5594_AC1 @AC_SIMPL-268_AC1 @AC_SIMPL-17750_AC1 @D78
  Scenario: After a CSR upload an approved request shows an enabled "Download Credentials" button
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "applicant1" uploads the fixture CSR "valid" and submits it
    And "applicant1" refreshes the page
    Then the button "Download Credentials" is enabled

  @ui @AC_SIMPL-22408_AC2 @AC_SIMPL-22408_AC4 @AC_SIMPL-17945_AC2 @AC_SIMPL-17945_AC4 @AC_SIMPL-5594_AC4 @AC_SIMPL-268_AC2 @D78 @D18
  Scenario: The first click issues a credential, stores its id and downloads certificate.pem
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "applicant1" uploads the fixture CSR "valid" and submits it
    And "applicant1" refreshes the page
    And I mark the stub journal
    And "applicant1" clicks the button "Download Credentials"
    Then the Identity Provider received 1 credential creation calls since the mark
    And the request "R1" field "credentialId" is present
    And the browser downloads a file named "certificate.pem"
    And the page shows a message that the credential was downloaded

  @ui @AC_SIMPL-22408_AC3 @AC_SIMPL-17750_AC2 @D78
  Scenario: With a linked credential the button stays enabled and downloads the same credential again
    # SIMPL-17750/AC2 (button disabled with a tooltip) is replaced by the newer SIMPL-22408/AC3 per D78.
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "applicant1" uploads the fixture CSR "valid" and submits it
    And "applicant1" refreshes the page
    And "applicant1" clicks the button "Download Credentials"
    And "applicant1" refreshes the page
    And I mark the stub journal
    Then the button "Download Credentials" is enabled
    When "applicant1" clicks the button "Download Credentials"
    Then the Identity Provider received 0 credential creation calls since the mark
    And the Identity Provider received 1 credential read calls since the mark
    And the browser downloads a file named "certificate.pem"

  @ui @AC_SIMPL-22408_AC6 @D78 @negative
  Scenario Outline: A failure of <step> shows an error and downloads no file
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "applicant1" uploads the fixture CSR "valid" and submits it
    And "applicant1" refreshes the page
    And <failure>
    And "applicant1" clicks the button "Download Credentials"
    Then the page shows an error message
    And the browser downloads no file

    Examples:
      | step                       | failure                                                         |
      | the credential issuance    | the Identity Provider answers the credential creation with status 500 |
      | the request update         | the UI call "PATCH /v1/onboardingRequests/{R1.id}" will fail    |
      | the credential retrieval   | the Identity Provider answers the credential read with status 500 |
