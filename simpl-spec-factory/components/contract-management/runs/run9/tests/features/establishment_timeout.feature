Feature: Establishment that does not progress (D41)

  @D41 @D13 @E9 @slow
  Scenario Outline: An establishment that does not progress is terminated
    Given a <side>-side usage contract "<state>"
    When I wait until the establishment timeout has passed
    Then the usage contract has establishmentStatus "TERMINATED"
    And the usage contract has lifecycleStatus "TERMINATED"
    And the connector received a "NEGOTIATION_TERMINATED" notification
    And the notification payload field "rejectionReason" is "ESTABLISHMENT_TIMEOUT"

    Examples:
      | side     | state                 |
      | Provider | initiated             |
      | Provider | created               |
      | Provider | awaiting confirmation |
      | Consumer | accepted              |

  @D41 @slow
  Scenario: A finalised usage contract is not timed out
    Given a Provider-side usage contract "active"
    When I wait until the establishment timeout has passed
    Then the usage contract has lifecycleStatus "ACTIVE"
