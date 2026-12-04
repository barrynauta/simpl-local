@ui
Feature: SIMPL-278 UI Onboarding administration dashboard for NOTARY role - requests approval and rejection
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-278_AC1 @D7
  Scenario: SIMPL-278 AC1 I am a dataspace governance authority user with the NOTARY role, when I am viewing the det
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I am viewing the detailed information page for a specific onboarding request in the onboarding administration dashboard, there
      """
    Then the UI shows
      """
      should be two buttons displayed, labeled "Approve" and "Reject".
      """

  @ui @AC_SIMPL-278_AC2 @D7
  Scenario: SIMPL-278 AC2 presence of the "Approve" and "Reject" buttons, when I click on the "Approve" button, the
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      the presence of the "Approve" and "Reject" buttons
      """
    When the UI user does
      """
      I click on the "Approve" button
      """
    Then the UI shows
      """
      the system should prompt me to confirm the approval action before proceeding.
      """

  @ui @AC_SIMPL-278_AC3 @D7
  Scenario: SIMPL-278 AC3 I confirm the approval action by clicking on the "Approve" button the system should proces
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      that I confirm the approval action by clicking on the "Approve" button
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      the system should process the approval of the onboarding request and update the status of the request accordingly.
      """

  @ui @AC_SIMPL-278_AC4 @D7
  Scenario: SIMPL-278 AC4 presence of the "Approve" and "Reject" buttons, when I click on the "Reject" button, the s
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      the presence of the "Approve" and "Reject" buttons
      """
    When the UI user does
      """
      I click on the "Reject" button
      """
    Then the UI shows
      """
      the system should prompt me to confirm the rejection action before proceeding.
      """
