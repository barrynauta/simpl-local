@ui
Feature: Governance authority deletes an onboarding request
  UI criteria of SIMPL-31019. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-31019_AC1 @D13
  Scenario: SIMPL-31019 AC1 GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'APPROVED' or '
    # GIVEN that I am logged in with the NOTARY role And the onboarding request is in
    # 'APPROVED' or 'REJECTED' status When I open the onboarding request details page
    # (identity-provider/onboarding-requests/(onboardingRequestId)) Then I see a "Delete"
    # button that is enabled
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "APPROVED"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Delete" enabled

  @ui @AC_SIMPL-31019_AC2 @D13
  Scenario: SIMPL-31019 AC2 GIVEN that I am logged in with the NOTARY role And the onboarding request is in a status other
    # GIVEN that I am logged in with the NOTARY role And the onboarding request is in a
    # status other than 'APPROVED' or 'REJECTED' (currently 'IN PROGRESS', 'IN REVIEW', or
    # 'EVALUATING') When I open the onboarding request details page
    # (identity-provider/onboarding-requests/(onboardingRequestId)) Then I see a "Delete"
    # button that is disabled
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Delete" disabled

  @ui @AC_SIMPL-31019_AC3 @D13
  Scenario: SIMPL-31019 AC3 GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'REJECTED' stat
    # Decision override (D2, D13): the redirect happens after the delete is confirmed and answered.
    # GIVEN that I am logged in with the NOTARY role And the onboarding request is in
    # 'REJECTED' status When I click the "Delete" button Then a confirmation modal appears
    # with the message "You are about to delete a rejected onboarding request for the
    # organisation (organizationName). Do you wish to proceed?" And I am redirected away
    # from the onboarding request details page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Delete"
    Then the dialog shows "You are about to delete a rejected onboarding request for the organisation {ORG:R}. Do you wish to proceed?"
    When the user confirms the dialog
    Then the onboarding request no longer exists
    And the page does not show "{ORG:R}"

  @ui @AC_SIMPL-31019_AC4 @D13
  Scenario: SIMPL-31019 AC4 GIVEN that I am logged in with the NOTARY role And the onboarding request is in 'APPROVED' stat
    # GIVEN that I am logged in with the NOTARY role And the onboarding request is in
    # 'APPROVED' status When I click the "Delete" button Then a confirmation modal appears
    # with the message "You are about to delete an onboarding request for an onboarded
    # participant. The onboarding request and all the linked documents will be deleted,
    # but the participant for the organisation (organizationName) will keep operating in
    # the data space. Do you wish to proceed?"
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "APPROVED"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Delete"
    Then the dialog shows "You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {ORG:R} will keep operating in the data space. Do you wish to proceed?"

  @ui @AC_SIMPL-31019_AC5 @D13
  Scenario: SIMPL-31019 AC5 GIVEN that the confirmation modal is displayed When I confirm the deletion Then the onboarding
    # GIVEN that the confirmation modal is displayed When I confirm the deletion Then the
    # onboarding request and its associated documents are deleted (by invoking the DELETE
    # /onboardingRequests/(onboardingRequestId) API) And I am redirected to the onboarding
    # request list
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "APPROVED"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Delete"
    And the user confirms the dialog
    Then the onboarding request no longer exists
    And the page shows the list of onboarding requests

  @ui @AC_SIMPL-31019_AC6 @D13
  Scenario: SIMPL-31019 AC6 GIVEN that the confirmation modal is displayed When I cancel or dismiss the modal Then the onbo
    # GIVEN that the confirmation modal is displayed When I cancel or dismiss the modal
    # Then the onboarding request is not deleted And I remain on the onboarding request
    # details page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And native confirmation dialogs are dismissed
    And the user clicks "Delete"
    And the user cancels the dialog
    Then the onboarding request still exists
    And the page shows the detail of the onboarding request "R"
