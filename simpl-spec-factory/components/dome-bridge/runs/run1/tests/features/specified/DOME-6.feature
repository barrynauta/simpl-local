# Generated from DOME-6.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-6 @P1
Feature: DOME-6 [API] Query Mapper Adapter searches the DOME Marketplace through the Bridge
  As a Query Mapper Adapter,
  I want to send a Consumer search to the DOME Marketplace and get the matching offerings back,
  so that DOME offerings can be returned with the data space results.

  @D8 @D10 @D6
  @AC_DOME-6_AC1 @main @DOME-R06 @DOME-R07 @searchDome
  Scenario: DOME-6 AC1 (main)
    Given discovery is enabled for sandbox
    And DOME holds the offering Translation AI with the provider contact point support@translation-ai.example
    And I call with the Query Mapper Adapter service account
    When I send POST /domeBridge/v1/searches with text translation
    Then I receive 200 OK
    And the offerings contain Translation AI with origin DOME, its description and an href to the offering in DOME
    And that offering carries the provider contact point support@translation-ai.example

  @D6 @E3
  @AC_DOME-6_AC2 @main @DOME-R09 @searchDome
  Scenario: DOME-6 AC2 (main)
    Given discovery is enabled with the default quick-search attributes
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then the query the Bridge sends to DOME matches translation on name, description, category name and product specification name

  @AC_DOME-6_AC3 @main @DOME-R08 @searchDome
  Scenario: DOME-6 AC3 (main)
    Given a search for translation returned the offering Translation AI
    And DOME has since removed Translation AI
    When the Query Mapper Adapter sends the same search again
    Then the answer does not contain Translation AI

  @D9 @negative @Q1
  @AC_DOME-6_AC4 @main @DOME-R10 @DOME-R25 @AD-05 @searchDome
  Scenario: DOME-6 AC4 (main)
    Given discovery is enabled
    And DOME does not answer within 5 seconds
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then it receives 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable within 10.5 seconds
    And DOME receives 2 requests

  @D9 @negative @D10 @D31 @BLG-err-sanit
  @AC_DOME-6_AC5 @main @DOME-R11 @searchDome
  Scenario: DOME-6 AC5 (main)
    Given discovery is enabled
    And DOME answers 500 with a body that contains the text internal-detail
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then it receives 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:domeError
    And the answer does not contain internal-detail
    And the technical log holds the DOME status with the correlation id of the request

  @D9 @negative
  @AC_DOME-6_AC6 @corner @DOME-R25 @AD-05 @searchDome
  Scenario: DOME-6 AC6 (corner)
    Given discovery is enabled
    And the last 5 call attempts to DOME each answered 500
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then it receives 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable
    And no call reaches DOME

  @negative
  @AC_DOME-6_AC7 @corner @DOME-R05 @searchDome
  Scenario: DOME-6 AC7 (corner)
    Given no discovery configuration exists
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then it receives 409 Conflict with problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled
    And no call reaches DOME

  @negative @D2
  @AC_DOME-6_AC8 @corner @DOME-R22 @searchDome
  Scenario: DOME-6 AC8 (corner)
    Given discovery is enabled
    And I call with a user token of a Federation Manager
    When I send POST /domeBridge/v1/searches with text translation
    Then I receive 403 Forbidden

  @negative @D27 @NFR-04
  @AC_DOME-6_AC9 @corner @searchDome
  Scenario: DOME-6 AC9 (corner)
    Given discovery is enabled
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with size 101
    Then it receives 400 Bad Request with a problem body whose invalidParams names size

  @D6
  @AC_DOME-6_AC10 @corner @DOME-R04 @DOME-R27 @searchDome
  Scenario: DOME-6 AC10 (corner)
    Given discovery is enabled
    And the DOME search schema has the fields name, description and category
    And DOME holds the offering Translation AI
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation and a filter on colour
    Then it receives 200 OK with Translation AI
    And unsupportedCriteria names colour
    And the query the Bridge sends to DOME has no filter on colour

  @negative @D2
  @AC_DOME-6_AC11 @corner @DOME-R22 @searchDome
  Scenario: DOME-6 AC11 (corner)
    Given discovery is enabled
    And I send no bearer token
    When I send POST /domeBridge/v1/searches with text translation
    Then I receive 401 Unauthorized
    And no request reaches DOME

  @D6
  @AC_DOME-6_AC12 @main @DOME-R27 @searchDome
  Scenario: DOME-6 AC12 (main)
    Given discovery is enabled
    And the DOME search schema has the fields name, description and category
    And DOME holds the offering Translation AI in category AI and the offering Weather Feed in category Data
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with a filter category equal to AI
    Then I receive 200 OK
    And the offerings contain Translation AI
    And the offerings do not contain Weather Feed

  @AC_DOME-6_AC13 @main @DOME-R05 @getSearchScopeStatus
  Scenario: DOME-6 AC13 (main)
    Given discovery is enabled
    And I call with the Query Mapper Adapter service account
    When I send GET /domeBridge/v1/searchScope
    Then I receive 200 OK with discoveryEnabled true

  @AC_DOME-6_AC14 @main @DOME-R05 @getSearchScopeStatus
  Scenario: DOME-6 AC14 (main)
    Given no discovery configuration exists
    And I call with the Query Mapper Adapter service account
    When I send GET /domeBridge/v1/searchScope
    Then I receive 200 OK with discoveryEnabled false

  @D2
  @AC_DOME-6_AC15 @corner @DOME-R22 @getSearchScopeStatus
  Scenario: DOME-6 AC15 (corner)
    Given I call with a user token of a Federation Manager
    When I send GET /domeBridge/v1/searchScope
    Then I receive 403 Forbidden

  @D9
  @AC_DOME-6_AC16 @corner @DOME-R25 @AD-05 @searchDome
  Scenario: DOME-6 AC16 (corner)
    Given discovery is enabled
    And the last 4 call attempts to DOME each answered 500
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then a request reaches DOME

  @D9
  @AC_DOME-6_AC17 @corner @DOME-R25 @AD-05 @searchDome
  Scenario: DOME-6 AC17 (corner)
    Given discovery is enabled
    And 4 call attempts to DOME answered 500, then 1 succeeded, then 4 more answered 500
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then a request reaches DOME

  @D9
  @AC_DOME-6_AC18 @corner @DOME-R25 @AD-05 @searchDome
  Scenario: DOME-6 AC18 (corner)
    Given discovery is enabled
    And the circuit opened after 5 failed call attempts
    And 30 seconds have passed since it opened
    And DOME answers again
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then a request reaches DOME
    And I receive 200 OK

  @D6
  @AC_DOME-6_AC19 @main @DOME-R07 @AD-04 @searchDome
  Scenario: DOME-6 AC19 (main)
    Given discovery is enabled
    And DOME holds 25 offerings that match translation
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation, page 0 and size 20
    Then it receives 200 OK with 20 offerings and total 25

  @D6
  @AC_DOME-6_AC20 @corner @DOME-R07 @AD-04 @searchDome
  Scenario: DOME-6 AC20 (corner)
    Given discovery is enabled
    And DOME holds 25 offerings that match translation
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation, page 1 and size 20
    Then it receives 200 OK with 5 offerings and total 25

  @D6 @E8 @needs_stack_hook @stack
  @AC_DOME-6_AC21 @corner @DOME-R09 @searchDome
  Scenario: DOME-6 AC21 (corner)
    Given discovery is enabled
    And the deployment sets the quick-search attributes name and productSpecification.name
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then the query the Bridge sends to DOME matches translation on name and product specification name only

  @negative @D27 @NFR-04
  @AC_DOME-6_AC22 @corner @searchDome
  Scenario: DOME-6 AC22 (corner)
    Given discovery is enabled
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with size 0
    Then it receives 400 Bad Request with a problem body whose invalidParams names size

  @D27 @NFR-04
  @AC_DOME-6_AC23 @corner @searchDome
  Scenario: DOME-6 AC23 (corner)
    Given discovery is enabled
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation and size 100
    Then it receives 200 OK

  @negative @D27 @NFR-04
  @AC_DOME-6_AC24 @corner @searchDome
  Scenario: DOME-6 AC24 (corner)
    Given discovery is enabled
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with page -1
    Then it receives 400 Bad Request with a problem body whose invalidParams names page

  @negative @D27 @NFR-04
  @AC_DOME-6_AC25 @corner @searchDome
  Scenario: DOME-6 AC25 (corner)
    Given discovery is enabled
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with a text of 501 characters
    Then it receives 400 Bad Request with a problem body whose invalidParams names text

  @negative @D2
  @AC_DOME-6_AC26 @corner @DOME-R22 @getSearchScopeStatus
  Scenario: DOME-6 AC26 (corner)
    Given I send no bearer token
    When I send GET /domeBridge/v1/searchScope
    Then I receive 401 Unauthorized

  @negative @D11 @E7 @stack
  @AC_DOME-6_AC27 @corner @DOME-R04 @A22 @searchDome
  Scenario: DOME-6 AC27 (corner)
    Given discovery is enabled
    And the Bridge holds no DOME search schema in memory
    And the Schema Manager cannot provide it
    When the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation
    Then it receives 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded
    And no call reaches DOME
