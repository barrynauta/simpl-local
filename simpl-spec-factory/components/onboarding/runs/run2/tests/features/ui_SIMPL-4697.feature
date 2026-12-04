@ui
Feature: Dataspace Governace Authority write a rejection cause in a rejected onboarding request
  UI criteria of SIMPL-4697. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4697_AC1 @D7
  Scenario: SIMPL-4697 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific
    # Given that I am a dataspace governance authority user with the NOTARY role, viewing
    # a specific onboarding request information page not yet approved or rejected, willing
    # to reject the onboarding request, I should see a "Reject" button on the page.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Reject" enabled

  @ui @AC_SIMPL-4697_AC2 @D7
  Scenario: SIMPL-4697 AC2 Given that I am a dataspace governance authority user with the NOTARY role, clicking the "Rejec
    # Given that I am a dataspace governance authority user with the NOTARY role, clicking
    # the "Reject" button, I should see a text box or text area that allows me to write
    # the rejection cause.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Reject"
    Then the dialog shows a text field

  @ui @AC_SIMPL-4697_AC3 @D7
  Scenario: SIMPL-4697 AC3 Given that I am a dataspace governance authority user with the NOTARY role, willing to write th
    # Given that I am a dataspace governance authority user with the NOTARY role, willing
    # to write the rejection cause, I should be able to type in the text box or text area
    # and enter the rejection cause.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Reject"
    And the user fills the text field of the dialog with "Cause {RID}"
    Then the dialog shows a text field

  @ui @AC_SIMPL-4697_AC4 @D7
  Scenario: SIMPL-4697 AC4 Given that I am a dataspace governance authority user with the NOTARY role, having written the
    # Given that I am a dataspace governance authority user with the NOTARY role, having
    # written the rejection cause, I should be able to save or submit the rejection cause
    # and see the onboarding request status changed to "Rejected".
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Reject"
    And the user fills the text field of the dialog with "Cause {RID}"
    And the user confirms the dialog
    Then the onboarding request "R" has the status "REJECTED"
    And the page shows the request status "Rejected"

  @ui @AC_SIMPL-4697_AC5 @D7
  Scenario: SIMPL-4697 AC5 Given that I am a dataspace governance authority user with the NOTARY role, having written the
    # Decision override (D35): no manager name is shown.
    # Given that I am a dataspace governance authority user with the NOTARY role, having
    # written the rejection cause, the rejection cause should be saved and displayed in
    # the onboarding request information page, with a timestamp and my username.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Reject"
    And the user fills the text field of the dialog with "Cause {RID}"
    And the user confirms the dialog
    Then the page shows "Cause {RID}"
    And the page shows text matching "Last update date.{0,5}\d"
