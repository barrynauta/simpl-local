@ui
Feature: SIMPL-6283 UI Governance Authority asks for a revision of the onboarding request to the Applicant
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-6283_AC1 @D10
  Scenario: SIMPL-6283 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I am view
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I am viewing the detailed information page for a specific onboarding request in the onboarding administration dashboard, if the status is IN REVIEW there
      """
    Then the UI shows
      """
      should be a button "Request Revision".
      """

  @ui @AC_SIMPL-6283_AC2 @D10
  Scenario: SIMPL-6283 AC2 Given the presence of the "Request Revision" buttons, when I click on the button, the syst
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the presence of the "Request Revision" buttons
      """
    When the UI user does
      """
      I click on the button
      """
    Then the UI shows
      """
      the system should prompt me to confirm the action before proceeding.
      """

  @ui @AC_SIMPL-6283_AC3 @D10
  Scenario: SIMPL-6283 AC3 Given that I confirm the action by clicking on the "Request Revision" button the system sh
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I confirm the action by clicking on the "Request Revision" button
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      the system should process the action and update the status of the request accordingly.
      """

  @ui @AC_SIMPL-6283_AC4 @D10
  Scenario: SIMPL-6283 AC4 Given that I have requested a revision, the system should provide clear feedback confirmin
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have requested a revision
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      the system should provide clear feedback confirming the action taken and display the updated status of the request on the detailed information page.
      """

  @ui @AC_SIMPL-6283_AC5 @D10
  Scenario: SIMPL-6283 AC5 Given that the onboarding request is not in status IN REVIEW, the "Request Revision" butto
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding request is not in status IN REVIEW, the "Request Revision" button
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      should be visibile but disabled
      """

  @ui @AC_SIMPL-6283_AC6 @D10
  Scenario: SIMPL-6283 AC6 Given that the onboarding request is not in status IN REVIEW the NOTARY cannot insert new
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      Given that the onboarding request is not in status IN REVIEW the NOTARY cannot insert new comments or request for new documents.
      """
