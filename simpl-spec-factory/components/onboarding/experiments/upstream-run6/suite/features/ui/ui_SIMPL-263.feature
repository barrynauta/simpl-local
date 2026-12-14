@ui @SIMPL-263
Feature: SIMPL-263 [UI] Applicant dataspace participant user view "in progress" onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-263_AC1
  Scenario: SIMPL-263 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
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

  @AC_SIMPL-263_AC2
  Scenario: SIMPL-263 AC2 Given that I am viewing the onboarding request status summary page its status should be cl
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding request status summary page its status should be clearly displayed as "in progress".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-263_AC3
  Scenario: SIMPL-263 AC3 Given that my onboarding request is marked as "in progress", when I click on the request d
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that my onboarding request is marked as "in progress", when I click on the request details or a specific link associated with it, I should be able to view additional information about the request, such as submission date.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
