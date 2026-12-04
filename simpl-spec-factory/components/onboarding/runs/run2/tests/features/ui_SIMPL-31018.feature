@ui
Feature: Applicant deletes an onboarding request
  UI criteria of SIMPL-31018. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-31018_AC1 @D13
  Scenario: SIMPL-31018 AC1 GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me And
    # GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs
    # to me And the onboarding request is in 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING'
    # status (currently, these are the only statuses other than 'APPROVED' and 'REJECTED')
    # When I open the onboarding request details page
    # (application/onboarding-requests/(onboardingRequestId)) Then I see a "Delete" button
    # that is enabled
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Delete" enabled

  @ui @AC_SIMPL-31018_AC2 @D13
  Scenario: SIMPL-31018 AC2 GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me And
    # GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs
    # to me And the onboarding request is in 'APPROVED' or 'REJECTED' status When I open
    # the onboarding request details page
    # (application/onboarding-requests/(onboardingRequestId)) Then I see a "Delete" button
    # that is disabled
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Delete" disabled

  @ui @AC_SIMPL-31018_AC3 @D13
  Scenario: SIMPL-31018 AC3 GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs to me And
    # GIVEN that I am logged in with the APPLICANT role And the onboarding request belongs
    # to me And the onboarding request is in 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING'
    # status When I click the "Delete" button Then a confirmation modal appears with the
    # message "You are about to delete this onboarding request for the organisation
    # (organizationName). The onboarding request and all the linked documents will be
    # deleted. Do you wish to proceed?"
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Delete"
    Then the dialog shows "You are about to delete this onboarding request for the organisation {ORG:R}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?"

  @ui @AC_SIMPL-31018_AC4 @D13
  Scenario: SIMPL-31018 AC4 GIVEN that the confirmation modal is displayed When I confirm the deletion Then the onboarding
    # GIVEN that the confirmation modal is displayed When I confirm the deletion Then the
    # onboarding request and its associated documents are deleted (by invoking the DELETE
    # v1/onboardingRequests/(onboardingRequestId) API) AND I am redirected to the
    # onboarding request list
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has an onboarding request "KEEP" in status "IN_PROGRESS"
    And the onboarding request "R" is the current request
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Delete"
    And the user confirms the dialog
    Then the onboarding request no longer exists
    And the page shows the list of onboarding requests with "KEEP"
    And the table shows no row with "{ORG:R}"

  @ui @AC_SIMPL-31018_AC5 @D13
  Scenario: SIMPL-31018 AC5 GIVEN that the confirmation modal is displayed When I cancel or dismiss the modal Then the onbo
    # GIVEN that the confirmation modal is displayed When I cancel or dismiss the modal
    # Then the onboarding request is not deleted And I remain on the onboarding request
    # details page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And native confirmation dialogs are dismissed
    And the user clicks "Delete"
    And the user cancels the dialog
    Then the onboarding request still exists
    And the page shows the detail of the onboarding request "R"
