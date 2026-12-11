@ui @SIMPL-4637
Feature: SIMPL-4637 [UI] Onboarding request summary page

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4637_AC1
  Scenario: SIMPL-4637 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant, when I navigate to the onboarding request summary page, I should see the onboarding request summary page with the following information: ## Participant type specified ## Status of the onboarding request ("in progress", "approved", "rejected") ## Link to the CSR document, if the onboarding request is approved and the user uploaded, with subject information shown for better readability (nothing if is pending, rejected or the CSR is not uploaded) ## Dataspace Authority username that manages the onboarding request (if any) ## Last update date of the onboarding request ## The complete list of additional documents: the ones requested during the onboarding request creation and the ones requested during the onboarding review process
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4637_AC3
  Scenario: SIMPL-4637 AC3 Given that I am viewing the onboarding request summary page, if the onboarding request is
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding request summary page, if the onboarding request is rejected, I should see the reason for the rejection.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4637_AC4 @D25
  Scenario: SIMPL-4637 AC4 Given that I am viewing the onboarding request summary page, I should see a text input fie
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding request summary page, I should see a text input field and a submit button to allow me to submit a rich text comment to trace any communication related to the onboarding request.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes Decision reading: The comment is plain text stored as sent; rich text is not built (D25 amended).
      """

  @AC_SIMPL-4637_AC5
  Scenario: SIMPL-4637 AC5 Given that I have submitted a comment, when I save the comment, I should see the comment d
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I have submitted a comment, when I save the comment, I should see the comment displayed below the onboarding request details with a timestamp.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
