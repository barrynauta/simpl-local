@ui
Feature: SIMPL-23304 UI Deprecate the legacy onboarding request creation page
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-23304_AC1 @D14
  Scenario: SIMPL-23304 AC1 GIVEN that I am an applicant user wanting to create a new onboarding request or resume my
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am an applicant user wanting to create a new onboarding request or resume my existing ones
      """
    When the UI user does
      """
      I open the public onboarding page
      """
    Then the UI shows
      """
      Then I see an "Access the onboarding portal" button regardless eIDAS is enabled or not
      """

  @ui @AC_SIMPL-23304_AC2 @D14
  Scenario: SIMPL-23304 AC2 GIVEN that I am not logged in When I navigate to the legacy /onboarding/application/reques
    Given a visitor who is not signed in opens the UI
    And the UI situation is
      """
      GIVEN that I am not logged in
      """
    When the UI user does
      """
      I navigate to the legacy /onboarding/application/request (see attached screenshot)
      """
    Then the UI shows
      """
      Then I am redirected to the Keycloak login page
      """

  @ui @AC_SIMPL-23304_AC3 @D14
  Scenario: SIMPL-23304 AC3 GIVEN that I am logged in as applicant And I have already created an onboarding request in
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as applicant And I have already created an onboarding request in the past
      """
    When the UI user does
      """
      I navigate to the legacy /onboarding/application/request
      """
    Then the UI shows
      """
      Then I am redirected to the details of my onboarding request
      """

  @ui @AC_SIMPL-23304_AC4 @D14
  Scenario: SIMPL-23304 AC4 GIVEN that I am logged in as an applicant And I have not created an onboarding request in
    Given "newuser2" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as an applicant And I have not created an onboarding request in the past
      """
    When the UI user does
      """
      I navigate to the legacy /onboarding/application/request
      """
    Then the UI shows
      """
      Then I am redirected to the new onboarding request creation page (SIMPL-21608)
      """
