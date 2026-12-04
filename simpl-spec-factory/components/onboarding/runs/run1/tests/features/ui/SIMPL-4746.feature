@ui
Feature: SIMPL-4746 UI Dataspace Governance Authority onboarding procedure templates summary page
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-4746_AC1 @D21
  Scenario: SIMPL-4746 AC1 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page, the page
      """
    Then the UI shows
      """
      should have a tabular structure, with each tab representing a participant type.
      """

  @ui @AC_SIMPL-4746_AC2 @D21
  Scenario: SIMPL-4746 AC2 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page, when I click on a tab, the corresponding onboarding procedure for that participant type
      """
    Then the UI shows
      """
      should be displayed.
      """

  @ui @AC_SIMPL-4746_AC3 @D21
  Scenario: SIMPL-4746 AC3 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page, the page
      """
    Then the UI shows
      """
      should provide an editing interface, enabling me to make changes to the procedures as needed.
      """

  @ui @AC_SIMPL-4746_AC4 @D21
  Scenario: SIMPL-4746 AC4 Given that I am a dataspace governance authority user with the T2IAAM role, when I view th
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role
      """
    When the UI user does
      """
      I view the onboarding procedures summary page, the page
      """
    Then the UI shows
      """
      should provide a creation interface, allowing me to create new procedures from scratch.
      """

  @ui @AC_SIMPL-4746_AC5 @D21
  Scenario: SIMPL-4746 AC5 Given that I am a dataspace governance authority user with the T2IAAM role, each tab shoul
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the T2IAAM role, each tab
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      should display the participant type name, and the corresponding onboarding procedure details, such as the needed documents to submit.
      """
