Feature: REG-014 Templates: a document template used by a rule cannot be deleted

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (verbatim), see ../REGRESSIONS.md.

  # from run 3 ui_governance_templates.feature
  @regression @REG-014 @AC_SIMPL-18911_AC1 @D21 @D5 @negative @ui @ui-governance
  Scenario: A document template used by a rule cannot be deleted
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "P1"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "required": true}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user deletes the document template "Statutes" and saves
    Then the template page says that the document cannot be deleted because it is linked to one or more validation rules
    And the template page shows the document template "Statutes"
