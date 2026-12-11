@ui @a11y
Feature: UI: accessibility of the main pages
  One axe check (WCAG 2.1 level AA) per main page of the schema management UI (NFR-10).
  Violations are listed in the step output and in reports/a11y/.

  @NFR-10
  Scenario: The schemas list page meets WCAG 2.1 AA
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I open the schemas list page
    Then an axe check of the page finds no WCAG 2.1 AA violations

  @NFR-10
  Scenario: The details page of a schema meets WCAG 2.1 AA
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I open the details page of "A" from the schemas list
    Then an axe check of the page finds no WCAG 2.1 AA violations

  @NFR-10
  Scenario: The create schema form meets WCAG 2.1 AA
    Given I am logged in to the schema management UI as "ga-admin"
    When I open the create schema form
    Then an axe check of the page finds no WCAG 2.1 AA violations

  @NFR-10
  Scenario: The new version form meets WCAG 2.1 AA
    Given I am logged in to the schema management UI as "ga-admin"
    And a resource description schema "A" of resource type "Data"
    When I open the details page of "A" from the schemas list
    And I start the create new version action
    Then an axe check of the page finds no WCAG 2.1 AA violations
