@ui
Feature: SIMPL-6284 UI Applicant submits onboarding request for review
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-6284_AC1 @D9
  Scenario: SIMPL-6284 AC1 I am a user responsible for onboarding an applicant dataspace participant, logged in to th
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT, navigating to the onboarding request summary page of a request, if the status of the request is IN PROGRESS there
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      should be a button "Submit".
      """

  @ui @AC_SIMPL-6284_AC2 @D9
  Scenario: SIMPL-6284 AC2 presence of the "Submit" button, when I click on the button, the system should prompt me t
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      the presence of the "Submit" button
      """
    When the UI user does
      """
      I click on the button
      """
    Then the UI shows
      """
      the system should prompt me to confirm the action before proceeding.
      """
