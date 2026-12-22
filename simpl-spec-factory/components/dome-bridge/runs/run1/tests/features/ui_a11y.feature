# Accessibility, one axe check (WCAG 2.1 AA) per main page of the UX screen list.
# Manual and not run: this build has no user interface (build.yaml 'ui: none').
Feature: Accessibility of the DOME screens

  @wip @ui @a11y @manual
  Scenario: SC1 Catalogue search has no WCAG 2.1 AA violations
    Given I am signed in with the Consumer role
    When the Catalogue search page is shown
    Then an axe check for WCAG 2.1 AA reports no violations

  @wip @ui @a11y @manual
  Scenario: SC2 DOME discovery configuration has no WCAG 2.1 AA violations
    Given I am signed in with the Federation Manager role
    When the DOME discovery configuration page is shown
    Then an axe check for WCAG 2.1 AA reports no violations

  @wip @ui @a11y @manual
  Scenario: SC3 DOME onboarding has no WCAG 2.1 AA violations
    Given I am signed in with the Federation Manager role
    When the DOME onboarding page is shown
    Then an axe check for WCAG 2.1 AA reports no violations

  @wip @ui @a11y @manual
  Scenario: SC4 DOME profile has no WCAG 2.1 AA violations
    Given I am signed in with the Federation Manager role
    When the DOME profile page is shown
    Then an axe check for WCAG 2.1 AA reports no violations
