Feature: The Consumer accepts or rejects the usage contract offer
  UI backend PATCH /contractOffers/{id}/{ACCEPTED|REJECTED} calls the Contract Manager, which signs
  synchronously (D14): issue, sign, store in the wallet, call the connector. SIMPL-21928, SIMPL-32505, SIMPL-35660.

  @AC_SIMPL-32505_AC1 @AC_SIMPL-32505_AC2 @D14 @D8 @D54
  Scenario: The Consumer sees the actions that can be chosen on a pending offer
    Given a Consumer-side usage contract "A" in state "CREATED"
    Then the available actions of "A" for "writer" include "ACCEPT_OFFER,REJECT_OFFER"
    And the available actions of "A" for "reader" are empty

  @AC_SIMPL-32505_AC1 @AC_SIMPL-32505_AC2 @AC_SIMPL-21928_AC1 @AC_SIMPL-35660_AC1 @D14 @D8 @D54 @D55 @D5
  Scenario: Accepting an offer signs it and moves the Consumer side to FINALIZING
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response status is 200
    And the response body has exactly the fields "contractNegotiationId,status"
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "status" equals "ACCEPTED"
    And the usage contract "A" reads "offerStatus" as "ACCEPTED"
    And the usage contract "A" reads "processStatus" as "ACCEPTED"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the usage contract "A" reads "lifecycleStatus" as "PENDING"
    And the usage contract "A" has the field "consumerSignatureDate" as a UTC date-time
    And the UI backend offer "A" reads "status" as "ACCEPTED"

  @AC_SIMPL-21928_AC2 @AC_SIMPL-35660_AC1 @D14 @D13
  Scenario: Signing uses the VC Issuer, the Signer Service, the wallet and the connector
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response status is 200
    And the "vc-issuer" stub received at least 1 calls with the path ending "/credentials"
    And the "signer" stub received at least 1 calls with the path ending "/signatures"
    And the "wallet" stub received exactly 1 calls with the path ending "/credentials"
    And the connector stub received the "true" decision for "A"
    And the "true" decision call carries no body
    And the connector stub received the "true" decision for "A" exactly 1 times
    And the connector stub received no "false" decision for "A"

  @AC_SIMPL-35660_AC1 @D39 @D14 @D10
  Scenario: The signed usage contract offer is sent to the connector and is the stored one
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response status is 200
    And the connector stub received the notification "USAGE_CONTRACT_OFFER_SIGNED" for "A"
    And the credential sent to the connector for "A" is a JSON object with a proof
    And the wallet stub holds the credential sent to the connector

  @AC_SIMPL-32505_AC1 @D14 @D21
  Scenario: After accepting, the offer cannot be chosen again
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    Then the available actions of "A" for "writer" exclude "ACCEPT_OFFER,REJECT_OFFER"

  @AC_SIMPL-32505_AC3 @D14 @D21 @negative
  Scenario Outline: An offer that is not pending cannot be accepted
    Given a Consumer-side usage contract "A" in state "<state>"
    And the stub journals are cleared
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response is a problem with status 409 and type "conflict"
    And the available actions of "A" for "writer" exclude "ACCEPT_OFFER,REJECT_OFFER"
    And the connector stub received no "true" decision for "A"
    And the "wallet" stub received no calls

    Examples:
      | state                |
      | FINALIZING           |
      | ACTIVE/NONE          |
      | SUSPENDED/NONE       |
      | REVOKED/NONE         |
      | TERMINATED/NONE      |
      | TERMINATED           |

  @AC_SIMPL-32505_AC3 @D14 @negative
  Scenario: An offer that is already accepted cannot be rejected
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    When "writer" sets the offer "A" to "REJECTED" at the UI backend
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "offerStatus" as "ACCEPTED"
    And the connector stub received no "false" decision for "A"

  @AC_SIMPL-32505_AC3 @D14 @D42 @negative
  Scenario: A second accept does not sign again
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And the stub journals are cleared
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response is a problem with status 409 and type "conflict"
    And the "wallet" stub received no calls

  @AC_SIMPL-35660_AC3 @D14 @D8 @D13
  Scenario: The Consumer rejects the offer
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "writer" sets the offer "A" to "REJECTED" at the UI backend
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "status" equals "REJECTED"
    And the usage contract "A" reads "offerStatus" as "REJECTED"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the usage contract "A" reads "lifecycleStatus" as "TERMINATED"
    And the usage contract "A" reads "processStatus" as "NONE"
    And the UI backend offer "A" reads "status" as "REJECTED"
    And the connector stub received the "false" decision for "A"
    And the connector stub received no "true" decision for "A"
    And the "signer" stub received no calls
    And the "wallet" stub received no calls
    And the available actions of "A" for "writer" exclude "ACCEPT_OFFER,REJECT_OFFER"

  @AC_SIMPL-35660_AC3 @D14 @D21
  Scenario: A rejected offer is listed as terminated
    Given a Consumer-side usage contract "A" in state "TERMINATED"
    When "writer" lists usage contracts with the query "contractNegotiationId={A.neg}"
    Then the list item "A" has "lifecycleStatus" equal to "TERMINATED"
    And the list item "A" has "processStatus" equal to "NONE"
    And the list item "A" has "offerStatus" equal to "REJECTED"

  @AC_SIMPL-35660_AC2 @AC_SIMPL-21928_AC3 @D14 @D26 @OWASP-02 @negative
  Scenario Outline: A decision without the right is refused and nothing is signed
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "<caller>" sets the offer "A" to "<op>" at the UI backend
    Then the response is a problem with status <code> and type "<ptype>"
    And the usage contract "A" reads "offerStatus" as "CREATED"
    And the UI backend offer "A" reads "status" as "CREATED"
    And the connector stub received no "true" decision for "A"
    And the connector stub received no "false" decision for "A"
    And the "wallet" stub received no calls

    Examples:
      | caller             | op       | code | ptype        |
      | noAuth             | ACCEPTED | 401  | unauthorized |
      | tamperedToken      | ACCEPTED | 401  | unauthorized |
      | foreignIssuerToken | REJECTED | 401  | unauthorized |
      | reader             | ACCEPTED | 403  | forbidden    |
      | reader             | REJECTED | 403  | forbidden    |
      | norole             | ACCEPTED | 403  | forbidden    |

  @AC_SIMPL-35660_AC2 @D14 @D50 @negative
  Scenario Outline: The Contract Manager accepts a decision only from the UI backend key
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "<caller>" sets the offer "A" to "accept" at the Contract Manager
    Then the response is a problem with status <code> and type "<ptype>"
    And the usage contract "A" reads "offerStatus" as "CREATED"
    And the connector stub received no "true" decision for "A"

    Examples:
      | caller    | code | ptype        |
      | noAuth    | 401  | unauthorized |
      | wrongKey  | 401  | unauthorized |
      | connector | 403  | forbidden    |
      | plain     | 403  | forbidden    |

  @D14 @D8 @D36
  Scenario: The Contract Manager signs on a call of the UI backend key
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "uiBackend" sets the offer "A" to "accept" at the Contract Manager
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "status" equals "INITIATED"
    And the usage contract "A" reads "offerStatus" as "ACCEPTED"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"

  @D14 @D8 @negative
  Scenario: The Contract Manager refuses a decision on a Provider-side record
    Given a Provider-side usage contract "A" in state "CREATED"
    When "uiBackend" sets the offer "A" to "accept" at the Contract Manager
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"

  @D14 @D8 @D28 @negative
  Scenario Outline: An unknown decision name is refused and nothing changes
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "<caller>" sets the offer "A" to "<op>" at the <where>
    Then the response status is one of "400,404,405"
    And the usage contract "A" reads "offerStatus" as "CREATED"

    Examples:
      | caller    | op       | where              |
      | writer    | accept   | UI backend         |
      | writer    | APPROVED | UI backend         |
      | writer    | DELETE   | UI backend         |
      | uiBackend | ACCEPTED | Contract Manager   |
      | uiBackend | approve  | Contract Manager   |

  @D14 @D26 @negative
  Scenario: An unknown offer answers 404 at the UI backend
    Given an unused "CONSUMER" usage contract "A"
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response is a problem with status 404 and type "notFound"

  @D14 @D42 @D33 @negative
  Scenario: A decision on an offer of a terminated establishment is refused
    Given a Consumer-side usage contract "A" in state "TERMINATED"
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response is a problem with status 409 and type "conflict"
    And the UI backend offer "A" reads "status" as "REJECTED"
