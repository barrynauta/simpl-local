@ui
Feature: Governance Authority views eIDAS attributes from the uploaded eIDAS document
  UI criteria of SIMPL-21599. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-21599_AC1 @D24
  Scenario: SIMPL-21599 AC1 GIVEN that I am logged in as NOTARY And the user has uploaded their eIDAS document as part of t
    # GIVEN that I am logged in as NOTARY And the user has uploaded their eIDAS document
    # as part of the onboarding procedure When I open the onboarding request details And
    # see the eIDAS document in the list of documents for the onboarding request Then I
    # can click a "View eIDAS Data" button And I see a pop-up window that shows eIDAS
    # identity attributes shared by the applicant upon eIDAS login
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request "R" for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" has uploaded all mandatory documents
    And "eidas1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the page shows "eIDAS Document"
    When the user clicks "View eIDAS Data"
    Then the dialog shows the eIDAS attribute values of the document "eIDAS Document"
