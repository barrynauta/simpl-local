@ui
Feature: SIMPL-261 UI User Responsible for Onboarding Completes the Onboarding Request Form
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-261_AC1 @D14
  Scenario: SIMPL-261 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding
      """
    When the UI user does
      """
      I access the predefined onboarding request form
      """
    Then the UI shows
      """
      I should see all required fields clearly labeled and accessible.
      """

  @ui @AC_SIMPL-261_AC2 @D14
  Scenario: SIMPL-261 AC2 Given that I am filling out the predefined onboarding request form, when I input valid inf
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am filling out the predefined onboarding request form
      """
    When the UI user does
      """
      I input valid information into all required fields and submit the form, the onboarding request
      """
    Then the UI shows
      """
      should be successfully submitted to the system.
      """

  @ui @AC_SIMPL-261_AC3 @D14
  Scenario: SIMPL-261 AC3 Given that I have submitted the onboarding request form successfully, when the submission
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I have submitted the onboarding request form successfully
      """
    When the UI user does
      """
      the submission process is complete
      """
    Then the UI shows
      """
      I should be redirected automatically to the application status summary page.
      """

  @ui @AC_SIMPL-261_AC4 @D14
  Scenario: SIMPL-261 AC4 Given that I am redirected to the application status summary page after submitting the onb
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am redirected to the application status summary page after submitting the onboarding request form
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see the newly submitted request listed with relevant details, confirming that it has been successfully recorded in the system.
      """
