Feature: Accessibility of the main pages of the UI (WCAG 2.1 AA, axe check; written for a browser run)

  @a11y @ui @NFR-10 @D129 @E109
  Scenario: the participant list has no WCAG 2.1 AA violation
    Given in the UI I am on the participant list
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  @a11y @ui @NFR-10 @D129 @E109
  Scenario: the participant detail page has no WCAG 2.1 AA violation
    Given in the UI I am on the detail page of a participant
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  @a11y @ui @NFR-10 @D129 @E109
  Scenario: the confirmation dialog of the off-boarding has no WCAG 2.1 AA violation
    Given in the UI the confirmation dialog of the off-boarding is open on the participant list
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation
