Feature: REG-003 The status filter of the participant list has its visible text in its accessible name

  Regression scenarios: kept in every suite from now on. Source: Off-boarding run 5 suite (verbatim), see ../REGRESSIONS.md.

  # from run 5 x_ui_accessibility.feature
  # Step 60: switch on the axe rule label-content-name-mismatch (experimental, off by default); it is the bug of REG-003.
  @regression @REG-003 @ui @a11y @NFR-10 @D129 @E109
  Scenario: the participant list SC1 has no WCAG 2.1 AA violation
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation
