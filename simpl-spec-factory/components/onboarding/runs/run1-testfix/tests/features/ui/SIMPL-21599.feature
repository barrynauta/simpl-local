@ui
Feature: SIMPL-21599 UI Governance Authority views eIDAS attributes from the uploaded eIDAS document
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-21599_AC1 @D24
  Scenario: SIMPL-21599 AC1 GIVEN that I am logged in as NOTARY And the user has uploaded their eIDAS document as part
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in as NOTARY And the user has uploaded their eIDAS document as part of the onboarding procedure
      """
    When the UI user does
      """
      I open the onboarding request details And see the eIDAS document in the list of documents for the onboarding request
      """
    Then the UI shows
      """
      Then I can click a "View eIDAS Data" button And I see a pop-up window that shows eIDAS identity attributes shared by the applicant upon eIDAS login
      """
