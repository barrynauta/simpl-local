@ui
Feature: Applicant dataspace participant write comments into an onboarding request
  UI criteria of SIMPL-4690. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4690_AC1 @D10 @D25
  Scenario: SIMPL-4690 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logged in
    # Decision override (D10, D25): comments only in the D10 windows; plain text, markup shown literally, no rich text.
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, logged in to the Public Dataspace Onboarding Site, navigating to the
    # onboarding request summary page, when accessing an onboarding request that is not
    # yet approved or rejected, I should see a comment box or text area on the page that
    # allows me to write a rich text comment.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the field "comment"
    And the field "comment" is editable

  @ui @AC_SIMPL-4690_AC2 @D10 @D25
  Scenario: SIMPL-4690 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, wanting t
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, wanting to write a comment, I should be able to type in the comment box
    # or text area and enter my comment.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Applicant note {RID}"
    Then the field "comment" holds "Applicant note {RID}"

  @ui @AC_SIMPL-4690_AC3 @D10 @D25
  Scenario: SIMPL-4690 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, having wr
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, having written a comment, I should be able to submit and save the
    # comment and see it displayed below the comment box or text area.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Applicant note {RID}"
    And the user sends the comment
    Then the page shows "Applicant note {RID}"

  @ui @AC_SIMPL-4690_AC4 @D10 @D25
  Scenario: SIMPL-4690 AC4 Given that I am a user responsible for onboarding an applicant dataspace participant, having wr
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, having written a comment, I should be able to see the comment saved and
    # displayed in the onboarding request summary page, with a timestamp and my username.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Applicant <b>note</b> {RID}"
    And the user sends the comment
    Then the comment "Applicant <b>note</b> {RID}" is shown with a timestamp and the username "applicant1"

  @ui @AC_SIMPL-4690_AC5 @D10 @D25
  Scenario: SIMPL-4690 AC5 Given that I am a user responsible for onboarding an applicant dataspace participant, having wr
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, having written a comment, I should be able to view the comment history,
    # including all previous comments made by me and dataspace governance authority NOTARY
    # users.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request "R" for "CONSUMER"
    And "applicant1" has added the comment "Applicant earlier {RID}"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And "notary1" has added the comment "Notary earlier {RID}"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Applicant now {RID}"
    And the user sends the comment
    Then the page shows "Applicant earlier {RID}"
    And the page shows "Notary earlier {RID}"
    And the page shows "Applicant now {RID}"
