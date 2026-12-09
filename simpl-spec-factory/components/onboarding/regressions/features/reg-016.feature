Feature: REG-016 Templates: selected identity attributes are shown after saving

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (verbatim), see ../REGRESSIONS.md.

  # from run 3 ui_governance_templates.feature
  # @D73 is dropped (8 Dec 2026); the scenario checks that the attribute is saved and shown, not a check against a catalogue.
  @regression @REG-016 @AC_SIMPL-8227_AC4 @D17 @ui @ui-governance
  Scenario: Selected attributes are added and saved on the template
    Given I save identity attribute code number 1 as "IA1"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Identity Attributes"
    And on the template page the user clicks "Edit Attributes"
    And on the template page the user clicks "Add Attribute"
    When on the template page the user selects "{IA1}" in the pop-up and adds it
    And on the template page the user clicks "Save"
    Then the template page identity attribute list shows "{IA1}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" has an item with "code" equal to "{IA1}"
