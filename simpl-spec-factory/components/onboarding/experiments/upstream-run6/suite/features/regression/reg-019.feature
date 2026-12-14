Feature: REG-019 Validation rules: the type of an existing rule cannot change

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 5 suite (verbatim, Background steps written into the scenario), see ../REGRESSIONS.md.

  # from run 5 templates_validation_rules.feature (same class as REG-004)
  @regression @REG-019 @AC_SIMPL-6364_AC5 @negative
  Scenario: A content check rule cannot change its type
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER"
    And the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" puts the rule "C1" with
      """
      {"type": "presence", "document": "Statutes"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "C1" with "ruleType" "DOCUMENT_CONTENT_CHECK"
