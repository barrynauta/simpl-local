@ui @a11y
Feature: UI: accessibility of the main pages
  One axe check per main page against WCAG 2.1 level A and AA (axe tags wcag2a, wcag2aa,
  wcag21a, wcag21aa). Violations are listed in reports/a11y.json. No decision or story sets an
  accessibility level; WCAG 2.1 AA is the level of the step 60 brief.

  Scenario: The schema list page has no WCAG 2.1 AA violations
    Given the user "ga-admin" is logged in to the schema management UI
    And a published resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the schema list page
    When the accessibility check runs on the page
    Then it reports no WCAG 2.1 AA violations

  Scenario: The schema details page has no WCAG 2.1 AA violations
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" with 2 versions exists for the UI
    And the user is on the details page of "A"
    When the accessibility check runs on the page
    Then it reports no WCAG 2.1 AA violations

  Scenario: The create schema form has no WCAG 2.1 AA violations
    Given the user "ga-admin" is logged in to the schema management UI
    When the user opens the "Create New Schema" form
    And the accessibility check runs on the page
    Then it reports no WCAG 2.1 AA violations

  Scenario: The new version form has no WCAG 2.1 AA violations
    Given the user "ga-admin" is logged in to the schema management UI
    And a resource description schema "A" of resource type "Data" exists for the UI
    And the user is on the details page of "A"
    When the user starts "Create New Version"
    And the accessibility check runs on the page
    Then it reports no WCAG 2.1 AA violations
