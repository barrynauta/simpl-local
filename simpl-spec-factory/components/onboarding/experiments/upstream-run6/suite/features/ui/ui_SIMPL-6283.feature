@ui @SIMPL-6283
Feature: SIMPL-6283 [UI] Governance Authority asks for a revision of the onboarding request to the Applicant

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-6283_AC1
  Scenario: SIMPL-6283 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I am view
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, when I am viewing the detailed information page for a specific onboarding request in the onboarding administration dashboard, if the status is IN REVIEW there should be a button "Request Revision".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-6283_AC2
  Scenario: SIMPL-6283 AC2 Given the presence of the "Request Revision" buttons, when I click on the button, the syst
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the presence of the "Request Revision" buttons, when I click on the button, the system should prompt me to confirm the action before proceeding.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-6283_AC3
  Scenario: SIMPL-6283 AC3 Given that I confirm the action by clicking on the "Request Revision" button the system sh
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I confirm the action by clicking on the "Request Revision" button the system should process the action and update the status of the request accordingly.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-6283_AC4
  Scenario: SIMPL-6283 AC4 Given that I have requested a revision, the system should provide clear feedback confirmin
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have requested a revision, the system should provide clear feedback confirming the action taken and display the updated status of the request on the detailed information page.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-6283_AC5
  Scenario: SIMPL-6283 AC5 Given that the onboarding request is not in status IN REVIEW, the "Request Revision" butto
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding request is not in status IN REVIEW, the "Request Revision" button should be visibile but disabled
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-6283_AC6
  Scenario: SIMPL-6283 AC6 Given that the onboarding request is not in status IN REVIEW the NOTARY cannot insert new
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding request is not in status IN REVIEW the NOTARY cannot insert new comments or request for new documents.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
