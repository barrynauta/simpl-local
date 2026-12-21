Feature: Existence check (SIMPL-19824)

  @AC_SIMPL-19824_AC1 @D11 @D13
  Scenario: No active usage contract exists
    Given a new negotiation on the Provider side
    When the connector runs the existence check
    Then the response status is 200
    And the response field "activeContractFound" is "false"
    And the usage contract has establishmentStatus "INITIATED"
    And the usage contract has side "PROVIDER"
    And the usage contract has lifecycleStatus "PENDING"
    And the connector received a "EXISTENCE_CHECK_COMPLETED" notification
    And the notification payload field "activeContractFound" is "false"

  @AC_SIMPL-19824_AC1 @D11 @D6
  Scenario: A repeated existence check leaves the record as it is
    Given a Provider-side usage contract "created"
    When the connector runs the existence check
    Then the response status is 200
    And the usage contract has establishmentStatus "CREATED"

  @AC_SIMPL-19824_AC2 @D11 @D13
  Scenario Outline: An active usage contract exists
    Given a Provider-side usage contract "<state>"
    And a new negotiation on the Provider side for the same Consumer and resource
    When the connector runs the existence check
    Then the response status is 200
    And the response field "activeContractFound" is "true"
    And the response names the active usage contract
    And the usage contract has establishmentStatus "TERMINATED"
    And the usage contract has lifecycleStatus "TERMINATED"
    And the connector received a "EXISTENCE_CHECK_COMPLETED" notification
    And the notification payload field "activeContractFound" is "true"

    Examples:
      | state     |
      | active    |
      | suspended |

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: A usage contract that is not active does not count
    Given a Provider-side usage contract "<state>"
    And a new negotiation on the Provider side for the same Consumer and resource
    When the connector runs the existence check
    Then the response field "activeContractFound" is "false"

    Examples:
      | state   |
      | created |
      | revoked |

  @AC_SIMPL-19824_AC3 @D11 @D27 @negative
  Scenario Outline: A required field is missing
    Given a new negotiation on the Provider side
    When connector calls "existence check" with the body field "<field>" removed
    Then the response is the problem 400
    And the problem names the field "<field>"
    And no usage contract is stored for this negotiation

    Examples:
      | field      |
      | consumerId |
      | assetId    |

  @AC_SIMPL-19824_AC3 @D11 @D36 @D67 @negative
  Scenario Outline: A field is invalid or unknown
    Given a new negotiation on the Provider side
    When connector calls "existence check" with the body field "<field>" set to "<value>"
    Then the response is the problem 400
    And no usage contract is stored for this negotiation

    Examples:
      | field      | value          |
      | consumerId | not a valid id |
      | assetId    | bad id!        |
      | unexpected | x              |

  @AC_SIMPL-19824_AC3 @D61 @API-X03 @negative
  Scenario: The body is not valid JSON
    Given a new negotiation on the Provider side
    When connector calls "existence check" with an invalid JSON body
    Then the response is the problem 400
    And the problem mentions "body"
    And no usage contract is stored for this negotiation

  @AC_SIMPL-19824_AC4 @D26 @D27 @OWA-API2 @negative
  Scenario Outline: The API key is missing or invalid
    Given a new negotiation on the Provider side
    When <caller> calls "existence check"
    Then the response is the problem 401
    And no usage contract is stored for this negotiation

    Examples:
      | caller    |
      | no key    |
      | wrong key |

  @AC_SIMPL-19824_AC5 @D60 @negative
  Scenario Outline: A method the path does not allow
    Given a new negotiation on the Provider side
    When connector calls "existence check" with method <method>
    Then the response is the problem 405
    And the response has an Allow header
    And no usage contract is stored for this negotiation

    Examples:
      | method |
      | GET    |
      | PUT    |

  @AC_SIMPL-19824_AC6 @D27 @OWT-A02 @store-down @negative
  Scenario: The store is down
    Given the Contract Manager without its store
    And a new negotiation on the Provider side
    When connector calls "existence check"
    Then the response is the problem 500

  @AC_SIMPL-19824_AC1 @D32 @D59 @D64 @slow @serial
  Scenario: A failing connector notification is retried and undoes nothing
    Given a connector notification has just gone through
    And the connector stub answers in mode FAIL_500
    And a new negotiation on the Provider side
    When the connector runs the existence check
    Then the response status is 200
    And the usage contract has establishmentStatus "INITIATED"
    And the connector was tried 4 times for the "EXISTENCE_CHECK_COMPLETED" notification
    And the usage contract has side "PROVIDER"

  @AC_SIMPL-19824_AC1 @E7 @Q7
  Scenario: The correlation id and the trace context reach the connector
    Given a new negotiation on the Provider side
    When connector calls "existence check" with the correlation id "corr"
    Then the response echoes the correlation id
    And the outgoing calls to the connector carry the correlation id
