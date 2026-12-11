@ui @SIMPL-261
Feature: SIMPL-261 [UI] User Responsible for Onboarding Completes the Onboarding Request Form

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-261_AC1
  Scenario: SIMPL-261 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding, when I access the predefined onboarding request form, I should see all required fields clearly labeled and accessible.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-261_AC2
  Scenario: SIMPL-261 AC2 Given that I am filling out the predefined onboarding request form, when I input valid inf
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am filling out the predefined onboarding request form, when I input valid information into all required fields and submit the form, the onboarding request should be successfully submitted to the system.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-261_AC3
  Scenario: SIMPL-261 AC3 Given that I have submitted the onboarding request form successfully, when the submission
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I have submitted the onboarding request form successfully, when the submission process is complete, I should be redirected automatically to the application status summary page.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-261_AC4
  Scenario: SIMPL-261 AC4 Given that I am redirected to the application status summary page after submitting the onb
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am redirected to the application status summary page after submitting the onboarding request form, I should see the newly submitted request listed with relevant details, confirming that it has been successfully recorded in the system.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
