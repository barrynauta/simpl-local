@ui
Feature: SIMPL-4637 UI Onboarding request summary page
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4637_AC1 @D25 @D28 @D18 @D35
  Scenario: SIMPL-4637 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant
      """
    When the UI user does
      """
      I navigate to the onboarding request summary page
      """
    Then the UI shows
      """
      I should see the onboarding request summary page with the following information: ## Participant type specified ## Status of the onboarding request (the D28 labels: In progress, Evaluating, In review, Approved, Rejected) (no CSR link and no credential download, D18) (no name of the user who manages or decided the request, D35) ## Last update date of the onboarding request ## The complete list of additional documents: the ones requested during the onboarding request creation and the ones requested during the onboarding review process
      """

  @ui @AC_SIMPL-4637_AC3 @D25
  Scenario: SIMPL-4637 AC3 Given that I am viewing the onboarding request summary page, if the onboarding request is
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding request summary page, if the onboarding request is rejected
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see the reason for the rejection.
      """

  @ui @AC_SIMPL-4637_AC4 @D25
  Scenario: SIMPL-4637 AC4 Given that I am viewing the onboarding request summary page, I should see a text input fie
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding request summary page
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      I should see a text input field and a submit button to allow me to submit a rich text comment to trace any communication related to the onboarding request.
      """

  @ui @AC_SIMPL-4637_AC5 @D25
  Scenario: SIMPL-4637 AC5 Given that I have submitted a comment, when I save the comment, I should see the comment d
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I have submitted a comment
      """
    When the UI user does
      """
      I save the comment
      """
    Then the UI shows
      """
      I should see the comment displayed below the onboarding request details with a timestamp.
      """
