@ui @SIMPL-266
Feature: SIMPL-266 [UI] Applicant dataspace participant user view "rejected" onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-266_AC1
  Scenario: SIMPL-266 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding, when I navigate to the onboarding request status summary page, I should see the onboarding request status summary page.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-266_AC2
  Scenario: SIMPL-266 AC2 Given that a dataspace governance authority user with NOTARY role has rejected my onboardi
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that a dataspace governance authority user with NOTARY role has rejected my onboarding request, when I refresh the onboarding request status summary page, the status of my request should be updated to "rejected".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-266_AC3
  Scenario: SIMPL-266 AC3 Given that my onboarding request is marked as "rejected", when I click on the request deta
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that my onboarding request is marked as "rejected", when I click on the request details or a specific link associated with it, I should be able to view additional information about the rejection reason provided by the approving authority user, and any relevant timestamps.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
