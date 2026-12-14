@ui @SIMPL-277
Feature: SIMPL-277 [UI] Onboarding administration dashboard for NOTARY role - requests detail

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-277_AC1
  Scenario: SIMPL-277 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard and view the onboarding requests table list, each row in the table should be interactive, allowing me to click on them.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-277_AC2
  Scenario: SIMPL-277 AC2 Given that I click on a row in the onboarding requests table list, the system should navig
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I click on a row in the onboarding requests table list, the system should navigate me to a detailed information page specific to the selected request, displaying comprehensive information about that particular onboarding request.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-277_AC3
  Scenario: SIMPL-277 AC3 Given that I am viewing the detailed information page for a specific onboarding request, I
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the detailed information page for a specific onboarding request, I should be able to see relevant details such as requester email, participant type, request date and status.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
