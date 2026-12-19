Feature: A failing dependency gives 500 and leaves the record unchanged
  Decisions D19, D27, D32, D33, D42, D43. Every dependency failure is 500. A failed accept leaves the offer
  pending so the user can retry. These scenarios change shared stub modes and run one at a time.

  @D19 @D32 @D27 @serial @slow @breaker @negative
  Scenario: A wallet that does not answer in time gives 500 with the unavailable message at the Contract Manager
    Given a Consumer-side usage contract "A" in state "CREATED"
    And the "wallet" stub answers in mode "TIMEOUT"
    When "uiBackend" sets the offer "A" to "accept" at the Contract Manager
    Then the response is a problem with status 500 and type "internalServerError"
    And the response field "detail" contains "Secure storage location unavailable"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"

  @AC_SIMPL-32505_AC4 @AC_SIMPL-21928_AC4 @D19 @D27 @D14 @D59 @serial @breaker @slow @negative
  Scenario Outline: A wallet failure during accept gives 500 with the message of D19 at the Contract Manager and the offer stays pending
    Given a Consumer-side usage contract "A" in state "CREATED"
    And the "wallet" stub answers in mode "<mode>"
    When "uiBackend" sets the offer "A" to "accept" at the Contract Manager
    Then the response is a problem with status 500 and type "internalServerError"
    And the response field "detail" contains "<message>"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"
    And the usage contract "A" reads "offerStatus" as "CREATED"
    And the UI backend offer "A" reads "status" as "CREATED"
    And the connector stub received no "true" decision for "A"
    When the "wallet" stub is set back to mode "OK"
    # D59: the rows before this one are wallet failures the breaker counts; wait out its open time (E5: 30 s)
    And I wait 31 seconds
    And "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response status is 200
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"

    Examples:
      | mode        | message                              |
      | FAIL_500    | Secure storage location is corrupted |
      | CORRUPTED   | Secure storage location is corrupted |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |

  @D14 @D27 @D33 @serial @breaker @negative
  Scenario Outline: A failing issuer, signer or connector during accept gives 500 at the UI backend and nothing is committed
    Given a Consumer-side usage contract "A" in state "CREATED"
    And the "<stub>" stub answers in mode "FAIL_500"
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response is a problem with status 500 and type "internalServerError"
    And the problem detail reveals no internals
    And the usage contract "A" reads "establishmentStatus" as "CREATED"
    And the UI backend offer "A" reads "status" as "CREATED"
    When the "<stub>" stub is set back to mode "OK"
    And "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response status is 200

    Examples:
      | stub      |
      | vc-issuer |
      | signer    |
      | connector |

  @D42 @D14 @serial @slow @breaker @negative
  Scenario: A second accept while the first is still running is refused with 409
    Given a Consumer-side usage contract "A" in state "CREATED"
    And the "signer" stub answers in mode "TIMEOUT"
    And a decision "accept" is started on "A" in the background
    When I wait 2 seconds
    And "uiBackend" sets the offer "A" to "accept" at the Contract Manager
    Then the response is a problem with status 409 and type "conflict"
    And the background decision ended with status 500
    When the "signer" stub is set back to mode "OK"
    And "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response status is 200

  @AC_SIMPL-19927_AC2 @AC_SIMPL-19927_AC3 @AC_SIMPL-19927_AC4 @D19 @D16 @serial @breaker @negative
  Scenario: A wallet failure while the Consumer validates leaves FINALIZING, notifies and can be repeated
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "V" for "A"
    And the "wallet" stub answers in mode "UNAVAILABLE"
    When "connector" submits the credential "V" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "FAILED"
    And the usage contract "A" reads "validation.rejectionReason" as "TECHNICAL_VALIDATION_ERROR"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the connector stub received the notification "VALIDATION_FAILED" for "A"
    When the "wallet" stub is set back to mode "OK"
    And "connector" submits the credential "V" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"

  @AC_SIMPL-31053_AC6 @AC_SIMPL-31076_AC8 @AC_SIMPL-31115_AC6 @AC_SIMPL-31116_AC6 @AC_SIMPL-31117_AC5 @AC_SIMPL-31118_AC6 @D7 @D22 @D32 @serial @breaker @negative
  Scenario Outline: A failing counter-party gives 500 and the contract does not change
    Given a "<side>" usage contract "A" in the state "<from>"
    And the "counterparty" stub answers in mode "FAIL_500"
    When "writer" performs the action "<action>" with the reason "<reason>" on "A"
    Then the response is a problem with status 500 and type "internalServerError"
    And the usage contract "A" is unchanged in the state "<from>"

    Examples:
      | side     | from                             | action               | reason |
      | PROVIDER | ACTIVE/NONE                      | REQUEST_REVOCATION   | Because the test says so |
      | PROVIDER | ACTIVE/NONE                      | SUSPEND              | Because the test says so |
      | PROVIDER | ACTIVE/NONE                      | TERMINATE            | Because the test says so |
      | CONSUMER | ACTIVE/NONE                      | REQUEST_REVOCATION   | Because the test says so |
      | CONSUMER | SUSPENDED/NONE                   | REQUEST_REACTIVATION | Because the test says so |
      | PROVIDER | ACTIVE/REVOCATION_PENDING        | REJECT_REVOCATION    | Because the test says so |
      | PROVIDER | ACTIVE/REVOCATION_PENDING        | ACCEPT_REVOCATION    | <none> |
      | PROVIDER | SUSPENDED/REACTIVATION_PENDING   | REACTIVATE           | <none> |

  @D43 @D32 @serial @breaker @negative
  Scenario: A repeat after a failure reuses the same message id
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    And the "counterparty" stub answers in mode "FAIL_500"
    When "writer" performs the action "SUSPEND" with the reason "First try" on "A"
    Then the response status is 500
    When the "counterparty" stub is set back to mode "OK"
    And "writer" performs the action "SUSPEND" with the reason "First try" on "A"
    Then the response status is 200
    And every lifecycle message for "A" has the same message id

  @D32 @D27 @serial @slow @breaker @negative
  Scenario: A counter-party that does not answer in time gives 500 within the read timeout
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    And the "counterparty" stub answers in mode "TIMEOUT"
    When "writer" performs the action "SUSPEND" with the reason "Slow peer" on "A"
    Then the response is a problem with status 500 and type "internalServerError"
    And the response took less than 9 seconds
    And the usage contract "A" is unchanged in the state "ACTIVE/NONE"

  @D13 @D32 @D33 @serial @slow @breaker
  Scenario: The connector notification is retried when the connector fails
    Given an unused "PROVIDER" usage contract "A"
    And the "connector" stub answers in mode "FAIL_500"
    When the connector runs the existence check for "A"
    Then the response status is 200
    And the connector stub received at least 2 attempts of the notification "EXISTENCE_CHECK_COMPLETED" for "A"
    And the usage contract "A" reads "establishmentStatus" as "INITIATED"

  @AC_SIMPL-21966_AC3 @D20 @D16 @D33 @serial @negative
  Scenario: A participant directory that fails on a rejected validation gives no email and the rejection stands
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "INVALID" for the credential "v1"
    And the "participants" stub answers in mode "FAIL_500"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "REJECTED"
    And no email notification for "A" is published
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
