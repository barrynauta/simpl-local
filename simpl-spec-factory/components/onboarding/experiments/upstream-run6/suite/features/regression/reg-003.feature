Feature: REG-003 Comments: the author is the username, not the full name

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 2 suite (verbatim), see ../REGRESSIONS.md.

  # from run 2 comments.feature
  @regression @REG-003 @AC_SIMPL-5152_AC6 @D10
  Scenario: A comment carries the author, a timestamp and the content, newest first
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has added the comment "First {RID}"
    And 1 seconds have passed
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Second {RID}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments[0].content" is "Second {RID}"
    And the response field "comments[1].content" is "First {RID}"
    And the response field "comments[0].author" is "{USERNAME:applicant1}"
    And the response field "comments[0].creationTimestamp" is present
    And the response list "comments" is sorted by "creationTimestamp" descending

  # from run 2 ui_SIMPL-4655.feature
  @regression @REG-003 @ui @AC_SIMPL-4655_AC4 @D10 @D25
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

  # from run 2 ui_SIMPL-4690.feature
  @regression @REG-003 @ui @AC_SIMPL-4690_AC4 @D10 @D25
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
