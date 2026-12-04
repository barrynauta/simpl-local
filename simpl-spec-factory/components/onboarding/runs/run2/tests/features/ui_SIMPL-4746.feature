@ui
Feature: Dataspace Governance Authority onboarding procedure templates summary page
  UI criteria of SIMPL-4746. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4746_AC1 @D21
  Scenario: SIMPL-4746 AC1 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page, the page should have a tabular
    # structure, with each tab representing a participant type.
    Given "manager1" is logged in to the onboarding UI
    Then the page shows the control "Consumer"
    And the page shows the control "Data Provider"
    And the page shows the control "Infrastructure Provider"
    And the page shows the control "Application Provider"

  @ui @AC_SIMPL-4746_AC2 @D21
  Scenario: SIMPL-4746 AC2 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page, when I click on a tab, the
    # corresponding onboarding procedure for that participant type should be displayed.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Consumer"
    Then the page shows "Document A"
    And the page shows "Description of Document A"

  @ui @AC_SIMPL-4746_AC3 @D21
  Scenario: SIMPL-4746 AC3 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page, the page should provide an editing
    # interface, enabling me to make changes to the procedures as needed.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Consumer"
    Then the page shows the control "Edit" enabled

  @ui @AC_SIMPL-4746_AC4 @D21
  Scenario: SIMPL-4746 AC4 Given that I am a dataspace governance authority user with the T2IAA M role, when I view the on
    # Given that I am a dataspace governance authority user with the T2IAA M role, when I
    # view the onboarding procedures summary page, the page should provide a creation
    # interface, allowing me to create new procedures from scratch.
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    Then the page shows the control "Define Onboarding Procedure" enabled

  @ui @AC_SIMPL-4746_AC5 @D21
  Scenario: SIMPL-4746 AC5 Given that I am a dataspace governance authority user with the T2IAA M role, each tab should di
    # Given that I am a dataspace governance authority user with the T2IAA M role, each
    # tab should display the participant type name, and the corresponding onboarding
    # procedure details, such as the needed documents to submit.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Consumer"
    Then the page shows "Consumer"
    And the page shows "Document A"
    And the page shows "Description of Document A"
