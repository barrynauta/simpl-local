# Generated from DOME-8.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-8 @P1
Feature: DOME-8 [UI] Consumer selects the DOME Marketplace scope and sees where each result comes from
  As a Consumer,
  I want to choose the DOME Marketplace as an extra scope on the search page and see which results come from DOME,
  so that I can tell DOME offerings apart from resources of my data space.

  @wip
  @AC_DOME-8_AC1 @main @DOME-R05
  Scenario: DOME-8 AC1 (main)
    Given discovery is enabled
    And I am signed in as a Consumer
    When I open the search page
    Then I see the DOME scope control
    And it is not selected

  @wip
  @AC_DOME-8_AC2 @main @DOME-R05
  Scenario: DOME-8 AC2 (main)
    Given no discovery configuration exists
    And I am signed in as a Consumer
    When I open the search page
    Then I do not see the DOME scope control

  @wip
  @AC_DOME-8_AC3 @main @DOME-R07
  Scenario: DOME-8 AC3 (main)
    Given discovery is enabled
    And DOME holds the offering Translation AI
    And I selected the DOME scope control
    When I search for translation
    Then I see Translation AI with the DOME origin label
    And its link opens the offering in DOME in a new tab

  @wip
  @AC_DOME-8_AC4 @main @DOME-R10
  Scenario: DOME-8 AC4 (main)
    Given discovery is enabled
    And DOME results are degraded
    And I selected the DOME scope control
    When I search for weather
    Then I see the data space results
    And I see the DOME unavailable notice

  @wip
  @AC_DOME-8_AC5 @corner @DOME-R07
  Scenario: DOME-8 AC5 (corner)
    Given DOME results are shown
    When I use a screen reader on a DOME result
    Then the DOME origin label is read as text, not given by colour only

  @wip
  @AC_DOME-8_AC6 @corner @DOME-R05
  Scenario: DOME-8 AC6 (corner)
    Given discovery is enabled
    When I reach the DOME scope control with the keyboard only
    Then I can select it with the space key

  @wip
  @AC_DOME-8_AC7 @main @DOME-R07
  Scenario: DOME-8 AC7 (main)
    Given discovery is enabled
    And DOME holds the offering Translation AI with the provider contact point support@translation-ai.example
    And I searched for translation with the DOME scope selected
    When I open the result Translation AI
    Then I see the offering information
    And the provider contact point support@translation-ai.example
    And a link to the offering in DOME

  @wip
  @AC_DOME-8_AC8 @corner @DOME-R11
  Scenario: DOME-8 AC8 (corner)
    Given discovery is enabled
    And the DOME part of the answer has status ERROR
    And I selected the DOME scope control
    When I search for weather
    Then I see the data space results
    And I see the generic DOME error notice

  @wip
  @AC_DOME-8_AC9 @corner @DOME-R27
  Scenario: DOME-8 AC9 (corner)
    Given discovery is enabled
    And the DOME block names colour in unsupportedCriteria
    When I see the results of that search
    Then I see a notice that names colour as a criterion DOME did not apply

  @wip
  @AC_DOME-8_AC10 @corner @DOME-R07 @AD-04 @I4 @quickSearch
  Scenario: DOME-8 AC10 (corner)
    Given discovery is enabled
    And DOME holds 25 offerings that match translation
    And I searched for translation with the DOME scope selected
    And I see 20 DOME results
    When I use the next page control of the DOME list
    Then the search is sent with domePage 1 and domeSize 20
    And I see 5 DOME results
