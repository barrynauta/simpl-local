Feature: The Consumer side receives the usage contract offer

  @AC_SIMPL-21924_AC2 @D12 @D1 @D5 @D48
  Scenario: The Consumer side holds a pending usage contract once the offer arrives
    Given a new negotiation on the Consumer side
    When the connector delivers the usage contract offer to the Consumer side
    Then the delivery is acknowledged as initiated
    And the usage contract reads side CONSUMER
    And the usage contract reads establishmentStatus CREATED
    And the usage contract reads offerStatus CREATED
    And the usage contract has lifecycle status PENDING and process status NONE
    And the cm-writer reads the offer on the UI backend with status CREATED
    And the offer list shows the offer with status CREATED

  @D12 @D31 @negative
  Scenario: A second delivery for the same negotiation gives 409
    Given a Consumer-side usage contract in establishment status CREATED
    When the connector delivers the usage contract offer to the Consumer side
    Then the answer is a 409 problem

  @D12 @D17 @D30 @D36 @negative
  Scenario Outline: An offer with a bad hash or forbidden content is refused and stored nowhere
    Given a new negotiation on the Consumer side
    When the connector delivers the usage contract offer with <field> set to <value>
    Then the answer is a 400 problem
    And no usage contract is listed for this negotiation
    And the UI backend has no offer for this negotiation

    Examples:
      | field         | value                           |
      | hash          | <wrong hash>                    |
      | hash          | <md5 hash>                      |
      | humanReadable | <p>x</p><script>x</script>      |
      | humanReadable | <p onmouseover="x()">x</p>      |
      | humanReadable | <over 1 MiB>                    |
      | surprise      | x                               |
      | status        | REJECTED                        |
      | status        | APPROVED                        |

  @D56 @D57 @D12 @E9
  Scenario: The UI backend stores a presentation and answers the offer URL
    Given a new negotiation on the Consumer side
    When the Contract Manager's key creates the offer presentation on the UI backend
    Then the presentation is created with the front end offer URL
    And the cm-writer reads the offer on the UI backend with status CREATED

  @D12 @D31 @negative
  Scenario: A second presentation for the same negotiation gives 409
    Given a Consumer-side usage contract in establishment status CREATED
    When the Contract Manager's key creates the offer presentation on the UI backend
    Then the answer is a 409 problem

  @D30 @D36 @negative
  Scenario Outline: The UI backend refuses a bad presentation and stores nothing
    Given a new negotiation on the Consumer side
    When the offer presentation is created with <field> set to <value>
    Then the answer is a 400 problem
    And the UI backend has no offer for this negotiation

    Examples:
      | field         | value                      |
      | hash          | <wrong hash>               |
      | hash          | <md5 hash>                 |
      | hash          | <missing>                  |
      | humanReadable | <p>x</p><script>x</script> |
      | surprise      | x                          |
      | status        | REJECTED                   |
      | status        | APPROVED                   |
