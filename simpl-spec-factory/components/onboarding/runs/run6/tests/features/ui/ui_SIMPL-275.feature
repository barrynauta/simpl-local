@ui @SIMPL-275
Feature: SIMPL-275 [UI] Onboarding administration dashboard for NOTARY role - requests ordering

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-275_AC1
  Scenario: SIMPL-275 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard and view the onboarding requests table list, I should see options to select the sort order by "request date" or "last update date" columns.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-275_AC2
  Scenario: SIMPL-275 AC2 Given that I have selected the "request date" or "last update date" as the sort criterion,
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have selected the "request date" or "last update date" as the sort criterion, when I choose the ascending direction, the onboarding requests table list should be sorted in ascending order based on the selected date column.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-275_AC3
  Scenario: SIMPL-275 AC3 Given that I have selected the "request date" or "last update date" as the sort criterion,
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have selected the "request date" or "last update date" as the sort criterion, when I choose the descending direction, the onboarding requests table list should be sorted in descending order based on the selected date column.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-275_AC4
  Scenario: SIMPL-275 AC4 Given that I have sorted the onboarding requests table list based on the selected date col
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have sorted the onboarding requests table list based on the selected date column and direction, when I navigate through the paginated list, the sorting order should be maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed requests.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
