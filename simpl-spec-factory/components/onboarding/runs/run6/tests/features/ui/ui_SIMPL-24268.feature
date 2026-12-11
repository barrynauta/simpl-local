@ui @SIMPL-24268
Feature: SIMPL-24268 [UI][IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details page

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-24268_AC1
  Scenario: SIMPL-24268 AC1 GIVEN that I am logged in as NOTARY When I open the list of onboarding requests (onboardin
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as NOTARY
      """
    When the UI user does
      """
      When I open the list of onboarding requests (onboarding/administration page)
      """
    Then the UI shows
      """
      Then the table has a column "Organisation name" where I can see the organisation name for each onboarding request And I can filter the table by organisation name
      """

  @AC_SIMPL-24268_AC2
  Scenario: SIMPL-24268 AC2 GIVEN that I am logged in as NOTARY When I open the details of an onboarding request (onbo
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as NOTARY
      """
    When the UI user does
      """
      When I open the details of an onboarding request (onboarding/administration/onboardingRequestId page)
      """
    Then the UI shows
      """
      Then the page shows the organisation name for the onboarding request
      """
