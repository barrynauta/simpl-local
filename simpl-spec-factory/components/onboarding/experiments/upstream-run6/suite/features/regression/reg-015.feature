Feature: REG-015 Templates: the eIDAS document form is prefilled

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (verbatim), see ../REGRESSIONS.md.

  # from run 3 ui_governance_templates.feature
  @regression @REG-015 @AC_SIMPL-20516_AC2 @D24 @ui @ui-governance
  Scenario: The eIDAS document form is prefilled
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    And on the template page the user clicks "Edit Documents" and then "Add Documents"
    When on the template page the user picks "eIDAS document" in the Add Documents list
    Then the template page document form field "Document Name" holds "eIDAS Document"
    And the template page document form field "Document Description" holds "eIDAS Document. Upload your eID identity"
    And the template page document form toggle "Mandatory" is off
    And the template page document form field "Document Type" is read-only and holds "eIDAS document"
