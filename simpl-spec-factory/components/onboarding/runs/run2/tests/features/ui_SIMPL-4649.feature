@ui
Feature: Dataspace Governace Authority request more documents for an onboarding request
  UI criteria of SIMPL-4649. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4649_AC1 @D10 @D75
  Scenario: SIMPL-4649 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing the informa
    # Given that I am a dataspace governance authority user with the NOTARY role, viewing
    # the information page of a specific onboarding request that is not yet approved or
    # rejected, when I request additional documents, I should see a form to specify the
    # additional documents required.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    And the user clicks "additional document"
    Then a confirmation dialog is shown
    And the dialog shows text matching "description"

  @ui @AC_SIMPL-4649_AC2 @D10 @D75
  Scenario: SIMPL-4649 AC2 Given that I am specifying the additional documents required, for each document, I should be ab
    # Decision override (D11): the NOTARY picks the MIME type from the managed list (no free text); D10: the request status does not change.
    # Given that I am specifying the additional documents required, for each document, I
    # should be able to enter the expected mime type of the document (following RFC6838)
    # and a description to explain the purpose of the requested document.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    And the user clicks "additional document"
    And the user fills "Description" in the dialog with "Extra {RID}"
    And the user selects "application/pdf" in "MIME type"
    And the user confirms the dialog
    Then the onboarding request "R" has a document requested with the description "Extra {RID}"
    And the onboarding request status is "IN_REVIEW"

  @ui @AC_SIMPL-4649_AC3 @D10 @D75
  Scenario: SIMPL-4649 AC3 Given that I have specified the additional documents required, when I try to submit the form, t
    # Given that I have specified the additional documents required, when I try to submit
    # the form, the system does not permit to finish the action if any of the fields are
    # not filled.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    And the user clicks "additional document"
    Then the dialog does not let the user confirm

  @ui @AC_SIMPL-4649_AC4 @D10 @D75
  Scenario: SIMPL-4649 AC4 Given that I have successfully submitted the request for additional documents, when I view the
    # Decision override (D75): the badge is on the applicant's list and detail, not on the NOTARY views.
    # Given that I have successfully submitted the request for additional documents, when
    # I view the onboarding request information page, I should see an update to the
    # onboarding request status indicating that additional documents are requested.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Additional documents requested"
    And the page shows the request status "In review"
