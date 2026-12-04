@ui
Feature: SIMPL-24268 UIIMPROVEMENT Notary sees the organisation name in the onboarding request list and details page
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-24268_AC1 @D28
  Scenario: SIMPL-24268 AC1 GIVEN that I am logged in as NOTARY When I open the list of onboarding requests (onboardin
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as NOTARY
      """
    When the UI user does
      """
      I open the list of onboarding requests (onboarding/administration page)
      """
    Then the UI shows
      """
      Then the table has a column "Organisation name" where I can see the organisation name for each onboarding request And I can filter the table by organisation name
      """

  @ui @AC_SIMPL-24268_AC2 @D28
  Scenario: SIMPL-24268 AC2 GIVEN that I am logged in as NOTARY When I open the details of an onboarding request (onbo
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as NOTARY
      """
    When the UI user does
      """
      I open the details of an onboarding request (onboarding/administration/onboardingRequestId page)
      """
    Then the UI shows
      """
      Then the page shows the organisation name for the onboarding request
      """
