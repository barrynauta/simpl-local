@ui
Feature: SIMPL-274 UI Onboarding administration dashboard for NOTARY role - requests are present
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-274_AC1 @D28 @D16 @D34
  Scenario: SIMPL-274 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I access the onboarding administration dashboard
      """
    Then the UI shows
      """
      I should see a table with the following headings: "Status", "Applicant email", "Participant Type", and "Request Date".
      """

  @ui @AC_SIMPL-274_AC2 @D28 @D16 @D34
  Scenario: SIMPL-274 AC2 Given that the onboarding administration dashboard displays a list of onboarding requests
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding administration dashboard displays a list of onboarding requests
      """
    When the UI user does
      """
      there are requests present, the table
      """
    Then the UI shows
      """
      should populate with relevant data for each request, including the status (the D28 labels: In progress, Evaluating, In review, Approved, Rejected), Applicant email, participant type, and request date.
      """

  @ui @AC_SIMPL-274_AC3 @D28 @D16
  Scenario: SIMPL-274 AC3 Given that the onboarding administration dashboard displays a list of onboarding requests
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding administration dashboard displays a list of onboarding requests
      """
    When the UI user does
      """
      I navigate to subsequent pages of the paginated list, if pagination is implemented
      """
    Then the UI shows
      """
      I should be able to view additional requests on each page, ensuring that all requests are accessible and manageable within the dashboard.
      """
