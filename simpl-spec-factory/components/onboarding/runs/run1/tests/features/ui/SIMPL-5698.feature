@ui
Feature: SIMPL-5698 UI Applicant dataspace participant creates and submits an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-5698_AC1 @D14
  Scenario: SIMPL-5698 AC1 Given that the user responsible for onboarding an applicant dataspace participant is logge
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available
      """
    When the UI user does
      """
      the user selects a participant type
      """
    Then the UI shows
      """
      then the UI dynamically fills the onboarding request form with the corresponding onboarding procedure template related to the selected participant type.
      """

  @ui @AC_SIMPL-5698_AC2 @D14
  Scenario: SIMPL-5698 AC2 Given that the user responsible for onboarding an applicant dataspace participant is logge
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available
      """
    When the UI user does
      """
      the user selects a participant type and submits the documents provided by the onboarding procedure template specification
      """
    Then the UI shows
      """
      then the onboarding request is successfully created and stored in the Public Dataspace Onboarding Site.
      """

  @ui @AC_SIMPL-5698_AC3 @D14
  Scenario: SIMPL-5698 AC3 Given that the user responsible for onboarding an applicant dataspace participant is logge
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available
      """
    When the UI user does
      """
      the user selects a participant type but does not provide all the required documents specified by the onboarding procedure template for the selected participant type
      """
    Then the UI shows
      """
      then the system does not allow to submit the request.
      """

  @ui @AC_SIMPL-5698_AC4 @D14
  Scenario: SIMPL-5698 AC4 Given that the user responsible for onboarding an applicant dataspace participant is logge
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available
      """
    When the UI user does
      """
      the user submits an onboarding request with all the required documents specified by the onboarding procedure template for the selected participant type
      """
    Then the UI shows
      """
      then the UI displays a confirmation message indicating that the onboarding request has been successfully created and submitted.
      """

  @ui @AC_SIMPL-5698_AC5 @D14
  Scenario: SIMPL-5698 AC5 Given that the user responsible for onboarding an applicant dataspace participant is logge
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available
      """
    When the UI user does
      """
      the user selects a participant type but the corresponding onboarding procedure template does not exist or there is an error loading it
      """
    Then the UI shows
      """
      then the UI displays a message stating that "No onboarding procedure is defined for the selected participant type at the moment," and the onboarding process is halted, preventing the user from submitting the request.
      """
