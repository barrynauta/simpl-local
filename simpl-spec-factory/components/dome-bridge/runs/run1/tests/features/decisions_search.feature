@decisions
Feature: Search (decisions)

  @D6 @AC_DOME-6_AC20
  Scenario: filters become equality parameters with offset and limit
    Given discovery is enabled
    When qma sends POST "/searches"
      """
      {"text": "ai", "filters": {"category": "AI", "name": "Translation AI"}, "page": 2, "size": 5}
      """
    Then the answer is 200
    And the DOME query has the parameters
      | name          | value          |
      | q             | ai             |
      | category.name | AI             |
      | name          | Translation AI |
      | offset        | 10             |
      | limit         | 5              |

  @D6
  Scenario: without X-Total-Count the total is offset plus the items returned
    Given discovery is enabled
    And DOME answers a search with one item and no X-Total-Count header
    When qma sends POST "/searches"
      """
      {"page": 2, "size": 5}
      """
    Then the answer is 200
    And the answer field "total" is 11

  @D7 @D8
  Scenario: retired offerings are returned and absent contacts stay absent
    Given discovery is enabled
    When qma sends POST "/searches"
      """
      {"text": "Parcel Route"}
      """
    Then the answer is 200
    And the result ids are po-004
    And no result has providerContacts

  @D8
  Scenario: provider contacts are copied unchanged
    Given discovery is enabled
    And DOME holds these offerings
      """
      [{"id": "po-c", "name": "Contacts", "providerContacts": [{"email": "a@b.example", "other": {"x": 1}}, {"phone": "1"}]}]
      """
    When qma sends POST "/searches"
      """
      {"text": "Contacts"}
      """
    Then the first result field "providerContacts" is [{"email": "a@b.example", "other": {"x": 1}}, {"phone": "1"}]

  @D10 @OWA-API10
  Scenario: items without id or name are dropped and links are built by the Bridge
    Given discovery is enabled
    And DOME holds these offerings
      """
      [{"id": "po-ok", "name": "Good <b>x</b>", "href": "https://evil.example/x"},
       {"id": "po-noname", "description": "no name"},
       {"name": "no id"}]
      """
    When qma sends POST "/searches"
      """
      {}
      """
    Then the answer is 200
    And the result ids are po-ok
    And the answer field "total" is 3
    And the first result field "name" is "Good <b>x</b>"
    And the hrefs are built from the environment base URL, not copied from DOME

  @D10 @D27 @Q2 @OWA-API10 @negative
  Scenario Outline: DOME answers <kind>
    Given discovery is enabled
    And DOME answers a search with <kind>
    When qma sends POST "/searches"
      """
      {}
      """
    Then the answer is 502 with problem domeError

    Examples:
      | kind                      |
      | a body that is not an array |
      | a body larger than 5 MB   |

  @D9 @negative
  Scenario Outline: DOME status <status> is retried once and answers 502
    Given discovery is enabled
    And DOME answers every search with status <status>
    When qma sends POST "/searches"
      """
      {"text": "x"}
      """
    Then the answer is 502 with problem domeError
    And DOME was tried 2 times

    Examples:
      | status |
      | 408    |
      | 429    |
      | 503    |

  @D9 @negative
  Scenario Outline: DOME status <status> is not retried
    Given discovery is enabled
    And DOME answers every search with status <status>
    When qma sends POST "/searches"
      """
      {"text": "x"}
      """
    Then the answer is 502 with problem domeError
    And DOME was tried 1 time

    Examples:
      | status |
      | 400    |
      | 401    |
      | 404    |

  @D9
  Scenario: one technical error is retried and then served
    Given discovery is enabled
    And DOME answers the first search attempt with status 503
    When qma sends POST "/searches"
      """
      {"text": "translation"}
      """
    Then the answer is 200
    And DOME was tried 2 times

  @D9 @negative @stack
  Scenario: a connection error is retried and answers 503
    Given discovery is enabled
    And every connection to DOME is reset
    When qma sends POST "/searches"
      """
      {"text": "x"}
      """
    Then the answer is 503 with problem domeUnavailable
    And DOME's connection was tried 2 times

  @D31 @BLG-trace-w3c
  Scenario: the traceparent is passed on to DOME
    Given discovery is enabled
    When qma sends POST "/searches"
      """
      {"text": "translation"}
      """
    Then the answer is 200
    And DOME got the same trace id in traceparent

  @D31 @D12 @BLG-trace-w3c
  Scenario: the traceparent is passed on to the Schema Manager
    Given no discovery configuration exists
    When fm sends PUT "/discoveryConfiguration"
      """
      {"environment": "sandbox"}
      """
    Then the answer is 201
    And the Schema Manager got the same trace id in traceparent

  @D27 @D40 @NFR-04 @negative
  Scenario: page times size above 10000 is a bad request
    Given discovery is enabled
    When the over-limit request "page times size over 10000" is sent
    Then the answer is 400 with problem badRequest
    And DOME got no call

  @D27 @NFR-04
  Scenario: page times size of 10000 is served
    Given discovery is enabled
    When qma sends POST "/searches"
      """
      {"page": 100, "size": 100}
      """
    Then the answer is 200

  @D10
  Scenario: properties holds the search schema fields only, as strings
    Given discovery is enabled
    And DOME holds these offerings
      """
      [{"id": "po-p", "name": "Props", "description": "Text", "category": [{"id": "cat-ai", "name": "AI"}],
        "version": "9.9", "lifecycleStatus": "Active", "secretNote": "no"}]
      """
    When qma sends POST "/searches"
      """
      {}
      """
    Then the answer is 200
    And the first result has exactly the properties {"name": "Props", "description": "Text", "category": "AI"}

  @D9 @negative
  Scenario Outline: DOME status <status> does not open the circuit
    Given discovery is enabled
    And DOME answers every search with status <status>
    When qma searches <times> times and every search answers 502
    And DOME answers again
    And qma sends POST "/searches"
      """
      {"text": "translation"}
      """
    Then the answer is 200

    Examples:
      | status | times |
      | 400    | 8     |
      | 408    | 4     |
      | 429    | 4     |
