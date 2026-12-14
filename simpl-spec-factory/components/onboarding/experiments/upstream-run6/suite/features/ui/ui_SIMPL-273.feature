@ui @SIMPL-273
Feature: SIMPL-273 [UI] Onboarding administration dashboard for NOTARY role - no requests

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-273_AC1
  Scenario: SIMPL-273 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard, I should see a table with the following headings: "Status", "Requester Email", "Participant Type", and "Request Date".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-273_AC2
  Scenario: SIMPL-273 AC2 Given that I am viewing the onboarding administration dashboard, when there are no onboard
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding administration dashboard, when there are no onboarding requests present, the table should display a message indicating that there are no requests available, ensuring clarity for the user.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
