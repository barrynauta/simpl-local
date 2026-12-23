# Generated from DOME-7.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-7 @P1
Feature: DOME-7 [API] Consumer search includes the DOME Marketplace as a search scope
  As a Consumer,
  I want to add the DOME Marketplace to the scopes of my search,
  so that I find DOME offerings together with the resources of my data space.

  @wip
  @AC_DOME-7_AC1 @main @DOME-R05 @I4 @getSearchScopes
  Scenario: DOME-7 AC1 (main)
    Given discovery is enabled for the data space
    And I am an authenticated Consumer
    When I request the search scopes
    Then I receive 200 OK
    And the scopes contain DOME

  @wip
  @AC_DOME-7_AC2 @main @DOME-R05 @I4 @getSearchScopes
  Scenario: DOME-7 AC2 (main)
    Given no discovery configuration exists
    And I am an authenticated Consumer
    When I request the search scopes
    Then I receive 200 OK
    And the scopes do not contain DOME

  @wip
  @AC_DOME-7_AC3 @main @DOME-R06 @DOME-R07 @AD-04
  Scenario: DOME-7 AC3 (main)
    Given discovery is enabled
    And the data space catalogue holds the resource Weather data
    And DOME holds the offering Translation AI
    When I search with scopes DATA_SPACE and DOME
    Then I receive 200 OK with Weather data in the data space results
    And Translation AI in the DOME offerings with origin DOME
    And the DOME status is OK

  @wip
  @AC_DOME-7_AC4 @main @DOME-R05
  Scenario: DOME-7 AC4 (main)
    Given discovery is enabled
    When I search with scope DATA_SPACE only
    Then I receive 200 OK with the data space results
    And no search call reaches the Bridge

  @wip
  @AC_DOME-7_AC5 @main @DOME-R10 @AD-04
  Scenario: DOME-7 AC5 (main)
    Given discovery is enabled
    And the Bridge answers 503
    When I search with scopes DATA_SPACE and DOME
    Then I receive 200 OK with the data space results
    And an empty DOME offerings list with DOME status DEGRADED

  @wip
  @AC_DOME-7_AC6 @corner @DOME-R05
  Scenario: DOME-7 AC6 (corner)
    Given I am an authenticated Consumer
    When I search with scope FOO
    Then I receive 400 Bad Request with problem type urn:problem-type:simpl:catalogue:unknownScope

  @wip
  @AC_DOME-7_AC7 @corner @DOME-R05
  Scenario: DOME-7 AC7 (corner)
    Given no discovery configuration exists
    When I search with scopes DATA_SPACE and DOME
    Then I receive 400 Bad Request with problem type urn:problem-type:simpl:catalogue:scopeNotAvailable
    And no search call reaches the Bridge

  @wip
  @AC_DOME-7_AC8 @corner @DOME-R08
  Scenario: DOME-7 AC8 (corner)
    Given a data space policy hides resources of the provider Acme from me
    And DOME holds the offering Acme Vision from the provider Acme
    When I search with scopes DATA_SPACE and DOME
    Then Acme Vision is in the DOME offerings

  @wip
  @AC_DOME-7_AC9 @corner @DOME-R27
  Scenario: DOME-7 AC9 (corner)
    Given discovery is enabled
    And the data space catalogue holds the resource Weather data with quality rating 2 and the resource Soil data with quality rating 5
    And DOME holds the offering Translation AI
    When I search with scopes DATA_SPACE and DOME and the quality filter minimum rating 4
    Then the data space results contain Soil data
    And the data space results do not contain Weather data
    And the DOME offerings contain Translation AI

  @wip
  @AC_DOME-7_AC10 @corner @DOME-R05 @getSearchScopes
  Scenario: DOME-7 AC10 (corner)
    Given discovery was enabled
    And the Bridge cannot be reached
    And no scope status is kept
    When I request the search scopes
    Then I receive 200 OK
    And the scopes do not contain DOME

  @wip
  @AC_DOME-7_AC11 @corner @DOME-R05 @getSearchScopes
  Scenario: DOME-7 AC11 (corner)
    Given the adapter read that discovery is enabled
    And discovery was removed 61 seconds ago
    When I request the search scopes
    Then I receive 200 OK
    And the scopes do not contain DOME

  @wip
  @AC_DOME-7_AC12 @corner @DOME-R10 @DOME-R11 @DOME-R25 @quickSearch
  Scenario: DOME-7 AC12 (corner)
    Given discovery is enabled
    And the Bridge does not answer within 11 seconds
    When I search with scopes DATA_SPACE and DOME
    Then I receive 200 OK with the data space results within 12 seconds
    And an empty DOME offerings list with DOME status ERROR

  @wip
  @AC_DOME-7_AC13 @corner @DOME-R11 @quickSearch
  Scenario: DOME-7 AC13 (corner)
    Given discovery is enabled
    And the Bridge answers 500 with a body that contains the text internal-detail
    When I search with scopes DATA_SPACE and DOME
    Then I receive 200 OK with the data space results
    And an empty DOME offerings list with DOME status ERROR
    And the answer does not contain internal-detail

  @wip
  @AC_DOME-7_AC14 @main @DOME-R27 @advancedSearch
  Scenario: DOME-7 AC14 (main)
    Given discovery is enabled
    And the Bridge answers with unsupportedCriteria colour
    When I use advanced search with a criterion on colour and scopes DATA_SPACE and DOME
    Then I receive 200 OK
    And the DOME block names colour in unsupportedCriteria

  @wip
  @AC_DOME-7_AC15 @corner @DOME-R10 @DOME-R11 @AD-04 @quickSearch
  Scenario: DOME-7 AC15 (corner)
    Given discovery is enabled
    And the Bridge answers 502 with problem type urn:problem-type:simpl:domeBridge:domeError
    When I search with scopes DATA_SPACE and DOME
    Then I receive 200 OK with the data space results
    And an empty DOME offerings list with DOME status DEGRADED

  @wip
  @AC_DOME-7_AC16 @corner @DOME-R05 @DOME-R10 @quickSearch @getSearchScopes
  Scenario: DOME-7 AC16 (corner)
    Given the adapter read that discovery is enabled
    And discovery was removed 10 seconds ago
    And the Bridge answers the search with 409 and problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled
    When I search with scopes DATA_SPACE and DOME
    Then I receive 200 OK with the data space results
    And an empty DOME offerings list with DOME status DEGRADED
    And a following request for the search scopes does not list DOME

  @wip
  @AC_DOME-7_AC17 @main @DOME-R06 @AD-04 @quickSearch
  Scenario: DOME-7 AC17 (main)
    Given discovery is enabled
    When I search for translation with scopes DATA_SPACE and DOME
    Then the Bridge receives a search with text translation

  @wip
  @AC_DOME-7_AC18 @main @DOME-R27 @advancedSearch
  Scenario: DOME-7 AC18 (main)
    Given discovery is enabled
    When I use advanced search with the criterion category equals AI with scopes DATA_SPACE and DOME
    Then the Bridge receives a search with the filter category AI

  @wip
  @AC_DOME-7_AC19 @corner @DOME-R27 @advancedSearch
  Scenario: DOME-7 AC19 (corner)
    Given discovery is enabled
    When I use advanced search with a criterion on category with an operator other than equality with scopes DATA_SPACE and DOME
    Then the Bridge receives a search without a filter on category
    And the DOME block names category in unsupportedCriteria

  @wip
  @AC_DOME-7_AC20 @corner @DOME-R07 @AD-04 @quickSearch
  Scenario: DOME-7 AC20 (corner)
    Given discovery is enabled
    And the Bridge holds 25 matching offerings
    When I search with scopes DATA_SPACE and DOME, domePage 1 and domeSize 20
    Then the Bridge receives a search with page 1 and size 20
    And the DOME block holds 5 offerings with page 1, size 20 and total 25
