@ui
Feature: SIMPL-24286 UIIMPROVEMENT Create onboarding request by referencing the onboarding template id
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-24286_AC1 @D14 @manual
  Scenario: SIMPL-24286 AC1 GIVEN that I am logged in as Applicant And no onboarding procedure templates have been def
    # @manual: Needs a store without any template. The tests may not reset the store (build profile) and existing requests block template deletion (D21).
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as Applicant And no onboarding procedure templates have been defined for any of the participant types
      """
    When the UI user does
      """
      I open the page to create an onboarding request
      """
    Then the UI shows
      """
      Then I see a message stating "The onboarding application has not been configured yet. Please try again later" And the form to create the onboarding request is not shown
      """

  @ui @AC_SIMPL-24286_AC2 @D14
  Scenario: SIMPL-24286 AC2 GIVEN that I am logged in as Applicant And an onboarding procedure template has been defin
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as Applicant And an onboarding procedure template has been defined for a participant type
      """
    When the UI user does
      """
      I open the page to create an onboarding request
      """
    Then the UI shows
      """
      Then I see the onboarding request creation form And the list of participant types is derived from the list of onboarding templates (GET /onboardingTemplates) And only the participant type with an active onboarding template is listed in the dedicated form item
      """

  @ui @AC_SIMPL-24286_AC3 @D14 @manual
  Scenario: SIMPL-24286 AC3 GIVEN that I am logged in as Applicant When I click on the button to create the onboarding
    # @manual: D14 overrides it: the body carries participantType.value and the template is not sent. Question: confirm D14 and retire the criterion.
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as Applicant
      """
    When the UI user does
      """
      I click on the button to create the onboarding request
      """
    Then the UI shows
      """
      Then the onboarding request is created by passing the onboarding template id instead of the participant type id (POST v2/onboardingRequests)
      """
