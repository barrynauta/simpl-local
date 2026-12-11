@ui @SIMPL-24286
Feature: SIMPL-24286 [UI][IMPROVEMENT] Create onboarding request by referencing the onboarding template id

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-24286_AC1
  Scenario: SIMPL-24286 AC1 GIVEN that I am logged in as Applicant And no onboarding procedure templates have been def
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as Applicant And no onboarding procedure templates have been defined for any of the participant types
      """
    When the UI user does
      """
      When I open the page to create an onboarding request
      """
    Then the UI shows
      """
      Then I see a message stating "The onboarding application has not been configured yet. Please try again later" And the form to create the onboarding request is not shown
      """

  @AC_SIMPL-24286_AC2
  Scenario: SIMPL-24286 AC2 GIVEN that I am logged in as Applicant And an onboarding procedure template has been defin
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as Applicant And an onboarding procedure template has been defined for a participant type
      """
    When the UI user does
      """
      When I open the page to create an onboarding request
      """
    Then the UI shows
      """
      Then I see the onboarding request creation form And the list of participant types is derived from the list of onboarding templates (GET /onboardingTemplates) And only the participant type with an active onboarding template is listed in the dedicated form item
      """

  @AC_SIMPL-24286_AC3
  Scenario: SIMPL-24286 AC3 GIVEN that I am logged in as Applicant When I click on the button to create the onboarding
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as Applicant
      """
    When the UI user does
      """
      When I click on the button to create the onboarding request
      """
    Then the UI shows
      """
      Then the onboarding request is created by passing the onboarding template id instead of the participant type id (POST v2/onboardingRequests)
      """
