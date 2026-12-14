@ui @SIMPL-4636
Feature: SIMPL-4636 [UI] Applicant dataspace participant submits a credentials request for my approved onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4636_AC1
  Scenario: SIMPL-4636 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant, when I navigate to the approved onboarding request summary page, I should see a field to upload or input a valid CSR (Certificate Signing Request) in accordance with RFC 5967.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4636_AC2
  Scenario: SIMPL-4636 AC2 Given that I am uploading or inputting a CSR, when I submit the CSR, the system should val
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am uploading or inputting a CSR, when I submit the CSR, the system should validate the CSR against the RFC 5967 standard.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4636_AC3
  Scenario: SIMPL-4636 AC3 Given that I have uploaded or inputted a valid CSR, when I submit the CSR, the system shou
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I have uploaded or inputted a valid CSR, when I submit the CSR, the system should use the CSR to generate the credentials to join the dataspace.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4636_AC4
  Scenario: SIMPL-4636 AC4 Given that I upload or input an invalid CSR (e.g., malformed, incomplete, or non-compliant
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I upload or input an invalid CSR (e.g., malformed, incomplete, or non-compliant with RFC 5967), when I submit the CSR, the system should display an error message indicating that the CSR is invalid and prevent the generation of credentials.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4636_AC5
  Scenario: SIMPL-4636 AC5 Given that I upload or input a valid CSR, when the system validates it, I should see a con
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I upload or input a valid CSR, when the system validates it, I should see a confirmation message indicating that the CSR has been successfully validated.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
