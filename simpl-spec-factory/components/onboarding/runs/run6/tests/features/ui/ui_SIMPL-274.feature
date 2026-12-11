@ui @SIMPL-274
Feature: SIMPL-274 [UI] Onboarding administration dashboard for NOTARY role - requests are present

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-274_AC1
  Scenario: SIMPL-274 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard, I should see a table with the following headings: "Status", "Requester Email", "Participant Type", and "Request Date".
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-274_AC2 @D28
  Scenario: SIMPL-274 AC2 Given that the onboarding administration dashboard displays a list of onboarding requests,
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding administration dashboard displays a list of onboarding requests, when there are requests present, the table should populate with relevant data for each request, including the status (in progress/accepted/rejected), requester email, participant type, and request date.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes Decision reading: The status label is "Approved"; "accepted" is retired (D28).
      """

  @AC_SIMPL-274_AC3
  Scenario: SIMPL-274 AC3 Given that the onboarding administration dashboard displays a list of onboarding requests,
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding administration dashboard displays a list of onboarding requests, when I navigate to subsequent pages of the paginated list, if pagination is implemented, I should be able to view additional requests on each page, ensuring that all requests are accessible and manageable within the dashboard.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
