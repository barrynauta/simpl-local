@ui @SIMPL-4746
Feature: SIMPL-4746 [UI] Dataspace Governance Authority onboarding procedure templates summary page

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4746_AC1
  Scenario: SIMPL-4746 AC1 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page, the page should have a tabular structure, with each tab representing a participant type.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4746_AC2
  Scenario: SIMPL-4746 AC2 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page, when I click on a tab, the corresponding onboarding procedure for that participant type should be displayed.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4746_AC3
  Scenario: SIMPL-4746 AC3 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page, the page should provide an editing interface, enabling me to make changes to the procedures as needed.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4746_AC4
  Scenario: SIMPL-4746 AC4 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, when I view the onboarding procedures summary page, the page should provide a creation interface, allowing me to create new procedures from scratch.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4746_AC5
  Scenario: SIMPL-4746 AC5 Given that I am a dataspace governance authority user with the T2IAAM role, each tab shoul
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, each tab should display the participant type name, and the corresponding onboarding procedure details, such as the needed documents to submit.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
