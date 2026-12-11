@ui @SIMPL-276
Feature: SIMPL-276 [UI] Onboarding administration dashboard for NOTARY role - requests filtering

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-276_AC1
  Scenario: SIMPL-276 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard and view the onboarding requests table list, there should be a filter section available.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-276_AC2
  Scenario: SIMPL-276 AC2 Given the filter section, when I specify a particular status (e.g., "in progress", "accept
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the filter section, when I specify a particular status (e.g., "in progress", "accepted", "rejected") and apply the filter, the onboarding requests table list should display only the requests that match the specified status.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-276_AC3
  Scenario: SIMPL-276 AC3 Given the filter section, when I specify a particular requester email and apply the filter
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the filter section, when I specify a particular requester email and apply the filter, the onboarding requests table list should display only the requests submitted by the specified requester email.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-276_AC4
  Scenario: SIMPL-276 AC4 Given the filter section, when I apply multiple filters simultaneously (e.g., status and r
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given the filter section, when I apply multiple filters simultaneously (e.g., status and requester email), the onboarding requests table list should display only the requests that satisfy all specified filter criteria, allowing for more refined search results.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
