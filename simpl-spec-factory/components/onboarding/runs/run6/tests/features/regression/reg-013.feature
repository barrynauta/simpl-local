Feature: REG-013 Applicant page: the upload after the review is announced

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (verbatim), see ../REGRESSIONS.md.

  # from run 3 ui_applicant_documents_comments.feature
  @regression @REG-013 @AC_SIMPL-13257_AC1 @D10 @D75 @ui
  Scenario: While the request is in review the applicant is told the upload comes after the review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And the response status is 200
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "Bank statement {RID}" in the document list
    And the page shows the text "only after the review has completed"
    And the upload controls of the document "Bank statement {RID}" are disabled
    And the page shows the status label "In review" for the request "R1"
