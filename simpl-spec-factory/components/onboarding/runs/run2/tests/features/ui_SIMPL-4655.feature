@ui
Feature: Dataspace Governace Authority write comments into an onboarding request
  UI criteria of SIMPL-4655. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4655_AC1 @D10 @D25
  Scenario: SIMPL-4655 AC1 Given that I am a dataspace governance authority user with NOTARY role, viewing a specific onbo
    # Decision override (D10, D25): comments only in the D10 windows; plain text, markup shown literally.
    # Given that I am a dataspace governance authority user with NOTARY role, viewing a
    # specific onboarding request information page, where the onboarding request is not
    # yet approved or rejected, I should see a comment box or text area on the page that
    # allows me to write a rich text comment.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the field "comment"
    And the field "comment" is editable

  @ui @AC_SIMPL-4655_AC2 @D10 @D25
  Scenario: SIMPL-4655 AC2 Given that I am a dataspace governance authority user with NOTARY role, wanting to write a comm
    # Given that I am a dataspace governance authority user with NOTARY role, wanting to
    # write a comment, I should be able to type in the comment box or text area and enter
    # my comment.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Notary note {RID}"
    Then the field "comment" holds "Notary note {RID}"

  @ui @AC_SIMPL-4655_AC3 @D10 @D25
  Scenario: SIMPL-4655 AC3 Given that I am a dataspace governance authority user with NOTARY role, having written a commen
    # Given that I am a dataspace governance authority user with NOTARY role, having
    # written a comment, I should be able to save or submit the comment and see it
    # displayed below the comment box or text area.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Notary note {RID}"
    And the user sends the comment
    Then the page shows "Notary note {RID}"

  @ui @AC_SIMPL-4655_AC4 @D10 @D25
  Scenario: SIMPL-4655 AC4 Given that I am a dataspace governance authority user with NOTARY role, having written a commen
    # Given that I am a dataspace governance authority user with NOTARY role, having
    # written a comment, I should be able to see the comment should be saved and displayed
    # in the onboarding request information page, with a timestamp and my username.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Notary note {RID}"
    And the user sends the comment
    Then the comment "Notary note {RID}" is shown with a timestamp and the username "notary1"

  @ui @AC_SIMPL-4655_AC5 @D10 @D25
  Scenario: SIMPL-4655 AC5 Given that I am a dataspace governance authority user with NOTARY role, having written a commen
    # Given that I am a dataspace governance authority user with NOTARY role, having
    # written a comment, I should be able to view the comment history, including all
    # previous comments made by me, other dataspace governance authority NOTARY users and
    # the applicant dataspace participant.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request "R" for "CONSUMER"
    And "applicant1" has added the comment "Applicant earlier {RID}"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And "notary1" has added the comment "Notary earlier {RID}"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Notary now {RID}"
    And the user sends the comment
    Then the page shows "Applicant earlier {RID}"
    And the page shows "Notary earlier {RID}"
    And the page shows "Notary now {RID}"
