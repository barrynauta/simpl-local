@ui
Feature: Governance Authority manages composite validation rules on onboarding procedure template
  UI criteria of SIMPL-8500. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-8500_AC1 @D8
  Scenario: SIMPL-8500 AC1 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I navigate to the read onl
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I navigate to
    # the read only screen of an onboarding procedure template AND composite rules have
    # been created WHEN the Rules tab is opened, THEN I should see the list of the already
    # created rules and the composite rules can be expanded to see child rules
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    Then the page shows "comp-{RID}"
    When the user clicks "comp-{RID}"
    Then the page shows "comp-c0-{RID}"
    And the page shows "comp-c1-{RID}"

  @ui @AC_SIMPL-8500_AC2 @D8
  Scenario: SIMPL-8500 AC2 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I navigate to the read onl
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I navigate to
    # the read only screen of an onboarding procedure template WHEN I click on a composite
    # rule preview title THEN I should see the composite rule detail preview along the
    # child rules
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "comp-{RID}"
    Then the page shows "Rule comp-{RID}"
    And the page shows "comp-c0-{RID}"
    And the page shows "comp-c1-{RID}"

  @ui @AC_SIMPL-8500_AC3 @D8
  Scenario: SIMPL-8500 AC3 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I navigate to the read onl
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I navigate to
    # the read only screen of an onboarding procedure template WHEN I click on the "Edit
    # rules" button THEN I should be able to modify the heading of the composite rule by
    # modifying the rule name, rule description, enabled flag, required flag, autoapprove
    # flag
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    Then the field "Rule Name" holds "comp-{RID}"
    And the field "Rule Name" is editable
    And the field "Rule Description" is editable
    And the field "Enabled" is editable
    And the field "Required" is editable
    And the field "Autoapprove" is editable

  @ui @AC_SIMPL-8500_AC4 @D8 @manual
  Scenario: SIMPL-8500 AC4 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule WHEN I click the edit icon of a child rule THEN I should see the
    # child rule in edit mode and the rule menu on the side highlights the currently
    # selected rule
    Given the criterion is checked by hand

  @ui @AC_SIMPL-8500_AC5 @D8
  Scenario: SIMPL-8500 AC5 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule WHEN I click the add child rule THEN I should be able to add a child
    # rule of type PRESENCE, CONTENT or COMPOSITE
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add child rule" when it is shown
    Then the section of "Add child rule" shows "Presence check"
    And the section of "Add child rule" shows "Content check"
    And the section of "Add child rule" shows "Composite"

  @ui @AC_SIMPL-8500_AC6 @D8
  Scenario: SIMPL-8500 AC6 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule WHEN I click on the trash icon THEN I should be prompted to confirm
    # the removal of the child rule
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks the trash icon of "comp-c0-{RID}"
    Then a confirmation dialog is shown

  @ui @AC_SIMPL-8500_AC7 @D8
  Scenario: SIMPL-8500 AC7 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule WHEN any validation error is detected in a presence check rule at any
    # level (due to a missing or invalid parameter such as name, description, validation
    # interval, document template) THEN the error should be highlighted and the save
    # button disabled
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user fills the last "Rule Name" field with ""
    Then a field of the page is marked invalid
    And the page shows the control "Save Changes" disabled

  @ui @AC_SIMPL-8500_AC8 @D8
  Scenario: SIMPL-8500 AC8 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule WHEN any validation error is detected in a content check rule at any
    # level (due to a missing or invalid parameter such as name, description, validation
    # interval, document template, external validation endpoint) THEN the error should be
    # highlighted and the save button disabled
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has a composite rule "mixed" with a presence check child and a content check child on "Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user fills the last "endpoint" field with ""
    Then a field of the page is marked invalid
    And the page shows the control "Save Changes" disabled

  @ui @AC_SIMPL-8500_AC9 @D8
  Scenario: SIMPL-8500 AC9 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule WHEN any validation error is detected in a composite rule at any
    # level (due to a missing or invalid parameter such as name, description, validation
    # interval, document template or due to less than two child rules defined) THEN the
    # error should be highlighted and the save button disabled
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user fills the first "Rule Name" field with ""
    Then a field of the page is marked invalid
    And the page shows the control "Save Changes" disabled

  @ui @AC_SIMPL-8500_AC10 @D8 @manual
  Scenario: SIMPL-8500 AC10 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule WHEN the nesting level has reached the configured maximum THEN I
    # should NOT be able to add a child rule
    Given the criterion is checked by hand

  @ui @AC_SIMPL-8500_AC11 @D8
  Scenario: SIMPL-8500 AC11 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a composite r
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ) AND I am editing a
    # composite rule and no validation error are detected in the rule at any level WHEN I
    # Click on the Save Changes button then the composite rule is persistent and the UI is
    # back to the read only state
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template for "APPLICATION_PROVIDER" has an active composite rule "comp" with strategy "ALL" over presence checks on "Document A,Document A"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user fills the first "Rule Description" field with "Saved {RID}"
    And the user clicks "Save Changes"
    Then the page shows the control "Edit Rules"
    And the template for "APPLICATION_PROVIDER" has a rule with the description "Saved {RID}"

  @ui @AC_SIMPL-8500_AC12 @D8
  Scenario: SIMPL-8500 AC12 GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ), navigating to the Rules tab i
    # GIVEN I am logged in as Tier 2 authorization Manager ( T2IAA M ), navigating to the
    # Rules tab in edit mode, WHEN I click on the button to create a COMPOSITE rule, THEN
    # I should see a section that allows me to input the rule name, rule description,
    # enabled flag, required flag and the autoapprove flag
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Rules"
    And the user clicks "Edit Rules"
    And the user clicks "Add Rules"
    And the user clicks "Composite"
    Then the page shows the fields "Rule Name, Rule Description, Enabled, Required, Autoapprove"
