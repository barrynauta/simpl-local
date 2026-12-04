@ui
Feature: [IMPROVEMENT] Ensure notary understands finalization step to request applicant revision of an onboarding request
  UI criteria of SIMPL-13256. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-13256_AC1 @D10
  Scenario: SIMPL-13256 AC1 GIVEN that I want to request an additional document to an onboarding request in the IN REVIEW s
    # GIVEN that I want to request an additional document to an onboarding request in the
    # IN REVIEW status When the popup to add the request is shown Then I should see a
    # message stating that an explicit revision request must be triggered to allow the
    # applicant to upload the document (e.g. ( )"Make sure to click the "Request review"
    # button to allow the applicant to upload this document."( ))
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    And the user clicks "additional document"
    Then the dialog shows text matching "request (review|revision).{0,80}upload|upload.{0,80}request (review|revision)"

  @ui @AC_SIMPL-13256_AC2 @D10
  Scenario: SIMPL-13256 AC2 GIVEN that I have added an additional document to an onboarding request in the IN REVIEW status
    # GIVEN that I have added an additional document to an onboarding request in the IN
    # REVIEW status When the document request is shown in the list Then I should see a
    # message next to the document stating that an explicit revision request must be
    # triggered to allow the applicant to upload the document (e.g. ( )"Make sure to click
    # the "Request review" button to allow the applicant to upload this document."( ))
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the document "Extra {RID}" shows text matching "request (review|revision).{0,80}upload|upload.{0,80}request (review|revision)"

  @ui @AC_SIMPL-13256_AC3 @D10
  Scenario: SIMPL-13256 AC3 GIVEN that I have added an additional document to an onboarding request in a status which is di
    # GIVEN that I have added an additional document to an onboarding request in a status
    # which is different from IN REVIEW When the document request is shown in the list
    # Then I should see a message next to the document stating that the applicant has not
    # uploaded the document
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the document "Extra {RID}" shows text matching "not (yet )?(been )?uploaded"
