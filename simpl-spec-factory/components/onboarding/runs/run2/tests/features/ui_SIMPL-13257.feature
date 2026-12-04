@ui
Feature: [IMPROVEMENT] Ensure applicant understands new documents can be uploaded after notary revision request
  UI criteria of SIMPL-13257. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-13257_AC1 @D10
  Scenario: SIMPL-13257 AC1 GIVEN the notary has requested an additional document on an onboarding request And the onboardi
    # GIVEN the notary has requested an additional document on an onboarding request And
    # the onboarding request is still in the IN REVIEW status When I open the page showing
    # the onboarding request containing the additional document request Then I should see
    # a message stating that I will be able to upload the document only after the review
    # has completed
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Extra {RID}"
    And the page shows text matching "after.{0,60}review|review.{0,60}(complete|finish)"
    And the document "Extra {RID}" cannot be uploaded

  @ui @AC_SIMPL-13257_AC2 @D10
  Scenario: SIMPL-13257 AC2 GIVEN the notary has requested an additional document on an onboarding request And the onboardi
    # Decision override (D75): the badge 'Additional documents requested' is shown (not 'no message').
    # GIVEN the notary has requested an additional document on an onboarding request And
    # the onboarding request is in the IN PROGRESS status When I open the page showing the
    # onboarding request containing the additional document request Then I will not see
    # any message and will be able to upload the new document
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Additional documents requested"
    And the page shows the request status "In progress"
    And the document "Extra {RID}" has an enabled file input
