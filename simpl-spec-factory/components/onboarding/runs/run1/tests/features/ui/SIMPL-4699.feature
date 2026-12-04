@ui
Feature: SIMPL-4699 UI Applicant dataspace participant see rejection cause in the reject onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4699_AC1 @D7
  Scenario: SIMPL-4699 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the rejected onboarding request summary page
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see the onboarding request status as "Rejected".
      """

  @ui @AC_SIMPL-4699_AC2 @D7
  Scenario: SIMPL-4699 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, view
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, viewing the rejected onboarding request summary page
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see a section displaying the rejection cause written by the dataspace governance authority user.
      """

  @ui @AC_SIMPL-4699_AC3 @D7 @D35
  Scenario: SIMPL-4699 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, view
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, viewing the rejected onboarding request summary page, the rejection cause section
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      should also display the timestamp of the rejection (no name of the user who rejected, D35).
      """
