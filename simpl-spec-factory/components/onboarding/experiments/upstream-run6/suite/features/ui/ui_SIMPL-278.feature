@ui @SIMPL-278
Feature: SIMPL-278 [UI] Onboarding administration dashboard for NOTARY role - requests approval and rejection

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-278_AC1
  Scenario: SIMPL-278 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I am view
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, when I am viewing the detailed information page for a specific onboarding request in the onboarding administration dashboard, there should be two buttons displayed, labeled "Approve" and "Reject".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-278_AC2
  Scenario: SIMPL-278 AC2 Given the presence of the "Approve" and "Reject" buttons, when I click on the "Approve" bu
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the presence of the "Approve" and "Reject" buttons, when I click on the "Approve" button, the system should prompt me to confirm the approval action before proceeding.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-278_AC3
  Scenario: SIMPL-278 AC3 Given that I confirm the approval action by clicking on the "Approve" button the system sh
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I confirm the approval action by clicking on the "Approve" button the system should process the approval of the onboarding request and update the status of the request accordingly.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-278_AC4
  Scenario: SIMPL-278 AC4 Given the presence of the "Approve" and "Reject" buttons, when I click on the "Reject" but
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the presence of the "Approve" and "Reject" buttons, when I click on the "Reject" button, the system should prompt me to confirm the rejection action before proceeding.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
