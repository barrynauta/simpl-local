@ui
Feature: SIMPL-273 UI Onboarding administration dashboard for NOTARY role - no requests
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-273_AC1 @D28 @D34
  Scenario: SIMPL-273 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I access the onboarding administration dashboard
      """
    Then the UI shows
      """
      I should see a table with the following headings: "Status", "Applicant email", "Participant Type", and "Request Date".
      """

  @ui @AC_SIMPL-273_AC2 @D28
  Scenario: SIMPL-273 AC2 Given that I am viewing the onboarding administration dashboard, when there are no onboard
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding administration dashboard
      """
    When the UI user does
      """
      there are no onboarding requests present, the table
      """
    Then the UI shows
      """
      should display a message indicating that there are no requests available, ensuring clarity for the user.
      """
