@ui
Feature: SIMPL-277 UI Onboarding administration dashboard for NOTARY role - requests detail
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-277_AC1 @D28
  Scenario: SIMPL-277 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I access the onboarding administration dashboard and view the onboarding requests table list, each row in the table
      """
    Then the UI shows
      """
      should be interactive, allowing me to click on them.
      """

  @ui @AC_SIMPL-277_AC2 @D28
  Scenario: SIMPL-277 AC2 Given that I click on a row in the onboarding requests table list, the system should navig
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I click on a row in the onboarding requests table list
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      the system should navigate me to a detailed information page specific to the selected request, displaying comprehensive information about that particular onboarding request.
      """

  @ui @AC_SIMPL-277_AC3 @D28 @D34
  Scenario: SIMPL-277 AC3 Given that I am viewing the detailed information page for a specific onboarding request, I
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the detailed information page for a specific onboarding request
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should be able to see relevant details such as Applicant email, participant type, request date and status.
      """
