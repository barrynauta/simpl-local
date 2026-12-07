Feature: Accessibility of the main pages (NFR-10, WCAG 2.1 level AA)
  Every main page and the confirmation dialog is checked with axe (WCAG 2.0 and 2.1, levels A and AA). Any violation fails the scenario and is listed.

  @ui @a11y @a11y-list @NFR-10 @D111 @E109
  Scenario: The participant list has no WCAG 2.1 AA violations
    Given [ui] I am logged in as operator1 and view the participant list with participants of every status
    When [ui] axe checks the page
    Then [ui] axe reports no violations

  @ui @a11y @a11y-detail @NFR-10 @D111 @E109
  Scenario: The participant detail page has no WCAG 2.1 AA violations
    Given [ui] I am logged in as operator1 and view the detail page of an ACTIVE participant
    When [ui] axe checks the page
    Then [ui] axe reports no violations

  @ui @a11y @a11y-dialog @NFR-10 @E109
  Scenario: The confirmation dialog has no WCAG 2.1 AA violations
    Given [ui] I am logged in as operator1 and the confirmation dialog of an ACTIVE participant is open
    When [ui] axe checks the page
    Then [ui] axe reports no violations
