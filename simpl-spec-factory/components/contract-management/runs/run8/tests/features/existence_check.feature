Feature: Existence check of an active usage contract (SIMPL-19824)

  @AC_SIMPL-19824_AC1 @D11 @D13 @D2
  Scenario: No active usage contract exists
    Given a new negotiation on the Provider side
    When the connector runs the existence check
    Then the existence check reports no active usage contract
    And the usage contract reads establishmentStatus INITIATED
    And the usage contract reads side PROVIDER
    And the usage contract has lifecycle status PENDING and process status NONE
    And the connector is told that no active usage contract was found

  @AC_SIMPL-19824_AC2 @D11 @D13 @D6
  Scenario: A finalized usage contract exists for the Consumer and resource
    Given another Provider-side usage contract in establishment status FINALIZED
    And a second negotiation for the same Consumer and resource on the Provider side
    When the connector runs the existence check
    Then the existence check reports active usage contract found
    And the existence check names the active usage contract
    And the usage contract reads establishmentStatus TERMINATED
    And the usage contract reads lifecycleStatus TERMINATED
    And the connector is told that active usage contract was found

  @AC_SIMPL-19824_AC2 @D11
  Scenario: A suspended usage contract still counts as active
    Given another usage contract on the Provider side in lifecycle state SUSPENDED
    And a second negotiation for the same Consumer and resource on the Provider side
    When the connector runs the existence check
    Then the existence check reports active usage contract found

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: An ended usage contract does not count as active
    Given another usage contract on the Provider side in lifecycle state <state>
    And a second negotiation for the same Consumer and resource on the Provider side
    When the connector runs the existence check
    Then the existence check reports no active usage contract

    Examples:
      | state      |
      | TERMINATED |
      | REVOKED    |

  @AC_SIMPL-19824_AC1 @D11
  Scenario: A repeated check leaves an existing record as it is
    Given a Provider-side usage contract in establishment status CREATED
    When the connector runs the existence check
    Then the existence check reports no active usage contract
    And the usage contract keeps establishmentStatus CREATED

  @AC_SIMPL-19824_AC1 @D11
  Scenario: The optional providerId filter is accepted
    Given a new negotiation on the Provider side
    When the connector runs the existence check with the optional filter providerId
    Then the existence check reports no active usage contract

  @AC_SIMPL-19824_AC1 @D67 @D11
  Scenario Outline: Participant ids with dots and up to 256 characters are accepted
    Given a new negotiation on the Provider side
    When the connector runs the existence check with consumerId set to <value>
    Then the existence check reports no active usage contract

    Examples:
      | value                  |
      | <dotted participant>   |
      | <256 char participant> |

  @AC_SIMPL-19824_AC3 @D11 @D27 @D36 @D67 @negative @BLG-err-problem
  Scenario Outline: Missing or invalid parameters are refused and nothing is stored
    Given a new negotiation on the Provider side
    When the connector runs the existence check with <field> set to <value>
    Then the answer is a 400 problem
    And the problem names the field <field>
    And no usage contract is listed for this negotiation

    Examples:
      | field      | value                  |
      | consumerId | <missing>              |
      | assetId    | <missing>              |
      | consumerId | has space              |
      | consumerId | <257 char participant> |
      | assetId    | bad/slash              |
      | assetId    | <129 chars>            |
      | surprise   | x                      |

  @AC_SIMPL-19824_AC3 @D36 @D2 @negative
  Scenario Outline: An invalid negotiation id in the path is refused
    Given a new negotiation on the Provider side
    When the connector runs the existence check on the negotiation id <cnid>
    Then the answer is a 400 problem

    Examples:
      | cnid        |
      | bad_id      |
      | bad.id      |
      | <129 chars> |

  @AC_SIMPL-19824_AC4 @D26 @D27 @negative @OWA-API2
  Scenario Outline: No or a wrong API key gives 401
    When <caller> calls the operation search
    Then the answer is a 401 problem

    Examples:
      | caller    |
      | nobody    |
      | wrong-key |

  @AC_SIMPL-19824_AC5 @D27 @D60 @negative
  Scenario: A method that is not allowed gives 405
    When connector-key sends GET to the path of search
    Then the answer is a 405 problem
    And the response has the Allow header

  @AC_SIMPL-19824_AC6 @D27 @store-down @negative @BLG-err-sanit
  Scenario: A backend without its store answers 500 to the existence check
    When the operation search is called on the Contract Manager without its store
    Then the answer is a 500 problem

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: An active contract of another Consumer or another resource does not count
    Given another Provider-side usage contract in establishment status FINALIZED
    And a new negotiation on the Provider side for <what>
    When the connector runs the existence check
    Then the existence check reports no active usage contract

    Examples:
      | what                                   |
      | another Consumer and the same resource |
      | the same Consumer and another resource |

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: An unfinished usage contract does not count as active
    Given another Provider-side usage contract in establishment status <status>
    And a second negotiation for the same Consumer and resource on the Provider side
    When the connector runs the existence check
    Then the existence check reports no active usage contract

    Examples:
      | status     |
      | CREATED    |
      | FINALIZING |

  @AC_SIMPL-19824_AC1 @D11
  Scenario: A finalized usage contract does not count against its own negotiation
    Given another Provider-side usage contract in establishment status FINALIZED
    When the connector runs the existence check on the first usage contract's own negotiation
    Then the existence check reports no active usage contract
    And the usage contract keeps establishmentStatus FINALIZED

  @AC_SIMPL-19824_AC2 @D11
  Scenario: The three optional filters that match the active contract find it
    Given another Provider-side usage contract in establishment status FINALIZED
    And a second negotiation for the same Consumer and resource on the Provider side
    When the connector runs the existence check with all three filters of the active usage contract
    Then the existence check reports active usage contract found

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: A filter that does not match the active contract excludes it
    Given another Provider-side usage contract in establishment status FINALIZED
    And a second negotiation for the same Consumer and resource on the Provider side
    When the connector runs the existence check filtered on another <field>
    Then the existence check reports no active usage contract

    Examples:
      | field                |
      | providerId           |
      | contractDefinitionId |

  @D36 @D2 @negative
  Scenario Outline: The negotiation id pattern holds on the other paths too
    When the operation <operation> is called with the negotiation id <cnid>
    Then the answer is a 400 problem

    Examples:
      | operation | cnid |
      | offer-receipt | bad_id |
      | offer-receipt | <129 chars> |
      | ui-create | bad_id |
      | ui-create | <129 chars> |
      | ui-get | bad_id |
      | ui-get | <129 chars> |
      | ui-decide | bad_id |
      | ui-decide | <129 chars> |
      | verification | bad_id |
      | verification | <129 chars> |
      | lifecycle-message | bad_id |
      | lifecycle-message | <129 chars> |
      | details | bad_id |
      | details | <129 chars> |
      | action | bad_id |
      | action | <129 chars> |
