@ui
Feature: SIMPL-276 UI Onboarding administration dashboard for NOTARY role - requests filtering
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-276_AC1 @D34
  Scenario: SIMPL-276 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I access the onboarding administration dashboard and view the onboarding requests table list, there
      """
    Then the UI shows
      """
      should be a filter section available.
      """

  @ui @AC_SIMPL-276_AC2 @D34 @D28
  Scenario: SIMPL-276 AC2 Given the filter section, when I specify a particular status (e.g., "In progress", "Approv
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the filter section
      """
    When the UI user does
      """
      I specify a particular status (e.g., "In progress", "Approved", "Rejected") and apply the filter, the onboarding requests table list
      """
    Then the UI shows
      """
      should display only the requests that match the specified status.
      """

  @ui @AC_SIMPL-276_AC3 @D34
  Scenario: SIMPL-276 AC3 Given the filter section, when I specify a particular Applicant email and apply the filter
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the filter section
      """
    When the UI user does
      """
      I specify a particular Applicant email and apply the filter, the onboarding requests table list
      """
    Then the UI shows
      """
      should display only the requests submitted by the specified Applicant email.
      """

  @ui @AC_SIMPL-276_AC4 @D34
  Scenario: SIMPL-276 AC4 Given the filter section, when I apply multiple filters simultaneously (e.g., status and A
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the filter section
      """
    When the UI user does
      """
      I apply multiple filters simultaneously (e.g., status and Applicant email), the onboarding requests table list
      """
    Then the UI shows
      """
      should display only the requests that satisfy all specified filter criteria, allowing for more refined search results.
      """
