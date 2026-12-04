@ui
Feature: SIMPL-275 UI Onboarding administration dashboard for NOTARY role - requests ordering
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-275_AC1 @D34
  Scenario: SIMPL-275 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I access the onboarding administration dashboard and view the onboarding requests table list
      """
    Then the UI shows
      """
      I should see options to select the sort order by "request date" or "last update date" columns.
      """

  @ui @AC_SIMPL-275_AC2 @D34
  Scenario: SIMPL-275 AC2 Given that I have selected the "request date" or "last update date" as the sort criterion
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have selected the "request date" or "last update date" as the sort criterion
      """
    When the UI user does
      """
      I choose the ascending direction, the onboarding requests table list
      """
    Then the UI shows
      """
      should be sorted in ascending order based on the selected date column.
      """

  @ui @AC_SIMPL-275_AC3 @D34
  Scenario: SIMPL-275 AC3 Given that I have selected the "request date" or "last update date" as the sort criterion
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have selected the "request date" or "last update date" as the sort criterion
      """
    When the UI user does
      """
      I choose the descending direction, the onboarding requests table list
      """
    Then the UI shows
      """
      should be sorted in descending order based on the selected date column.
      """

  @ui @AC_SIMPL-275_AC4 @D34
  Scenario: SIMPL-275 AC4 Given that I have sorted the onboarding requests table list based on the selected date col
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have sorted the onboarding requests table list based on the selected date column and direction
      """
    When the UI user does
      """
      I navigate through the paginated list, the sorting order
      """
    Then the UI shows
      """
      should be maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed requests.
      """
