Feature: Provider signing, storage and confirmation (SIMPL-19934, SIMPL-19938)

  @AC_SIMPL-19934_AC1 @AC_SIMPL-19938_AC1.2 @D18 @D40 @D10 @D13 @D66 @SEC-X02 @SIMPL-S02
  Scenario: The Provider signs automatically after a successful validation
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with an extra subject field
    Then the validation ends with result SUCCESS
    And the Provider signs and stores the usage contract
    And the Provider's credential holds exactly the six fields of its own record
    And the signed usage contract is sent to the connector
    And the usage contract reads establishmentStatus FINALIZING
    And the usage contract reads lifecycleStatus PENDING

  @AC_SIMPL-19934_AC1 @D40 @D6 @D57
  Scenario: The Consumer confirmation finalizes the Provider side
    Given a Provider-side usage contract in establishment status FINALIZING
    When the connector sets the establishment status to FINALIZED
    Then the status answer is FINALIZED
    And the usage contract reads establishmentStatus FINALIZED
    And the usage contract reads lifecycleStatus ACTIVE
    When the connector sets the establishment status to FINALIZED
    Then the status answer is FINALIZED

  @AC_SIMPL-19938_AC1.2 @D19 @D54 @D40
  Scenario Outline: The signed usage contract is retrievable as soon as it is signed
    Given a Provider-side usage contract in establishment status <status>
    When the connector reads the agreement file
    Then the file is the Provider's usage contract VC as application/json
    When the connector reads the agreement file accepting text/plain
    Then the file is the Provider's usage contract VC as text/plain

    Examples:
      | status     |
      | FINALIZING |
      | FINALIZED  |

  @AC_SIMPL-19938_AC1.2 @D19 @negative
  Scenario: There is no file before the Provider signed
    Given a Provider-side usage contract in establishment status CREATED
    When the connector reads the agreement file
    Then the answer is a 404 problem

  @AC_SIMPL-19938_AC1.2 @D19 @D26 @D50 @negative
  Scenario Outline: Access to the file needs the connector's key
    Given a Provider-side usage contract in establishment status FINALIZED
    When <caller> calls the operation agreement-file
    Then the answer is a <status> problem

    Examples:
      | caller    | status |
      | nobody    | 401    |
      | plain-key | 403    |

  @D22 @D55 @D57
  Scenario Outline: The agreement data carries the status, lifecycle status and UTC dates
    Given a Provider-side usage contract in establishment status <status>
    When the connector reads the agreement
    Then the agreement data shows status <status> and lifecycle status <lifecycle>

    Examples:
      | status     | lifecycle  |
      | CREATED    | PENDING    |
      | FINALIZING | PENDING    |
      | FINALIZED  | ACTIVE     |
      | TERMINATED | TERMINATED |

  @D27 @D36 @negative
  Scenario: Unknown and invalid agreement ids
    When the connector reads the agreement with id <unknown>
    Then the answer is a 404 problem
    When the connector reads the agreement with id not-a-uuid
    Then the answer is a 400 problem

  @D6 @D40
  Scenario Outline: The connector can terminate an unfinished establishment
    Given a Provider-side usage contract in establishment status <status>
    When the connector sets the establishment status to TERMINATED
    Then the status answer is TERMINATED
    And the usage contract reads establishmentStatus TERMINATED
    And the usage contract reads lifecycleStatus TERMINATED

    Examples:
      | status     |
      | CREATED    |
      | FINALIZING |

  @D6 @D40 @D41
  Scenario: The connector can terminate a Consumer-side usage contract that is finalizing
    Given a Consumer-side usage contract in establishment status FINALIZING
    When the connector sets the establishment status to TERMINATED
    Then the status answer is TERMINATED
    And the usage contract reads establishmentStatus TERMINATED

  @D6 @D40 @negative
  Scenario Outline: A status change that the state forbids gives 409
    Given a <side>-side usage contract in establishment status <status>
    When the connector sets the establishment status to <target>
    Then the answer is a 409 problem
    And the usage contract keeps establishmentStatus <status>

    Examples:
      | side     | status     | target     |
      | Provider | CREATED    | FINALIZED  |
      | Provider | TERMINATED | FINALIZED  |
      | Provider | FINALIZED  | TERMINATED |
      | Consumer | FINALIZING | FINALIZED  |

  @D36 @negative
  Scenario: A status outside the enum and an unknown agreement
    Given a Provider-side usage contract in establishment status CREATED
    When the connector sets the establishment status to CREATED
    Then the answer is a 400 problem
    When the connector sets the status of an unknown agreement
    Then the answer is a 404 problem

  @AC_SIMPL-19934_AC1 @D18 @D40 @D53 @negative
  Scenario Outline: Issue is refused when the record is not ready
    Given a Provider-side usage contract in establishment status <status>
    When the connector calls issue
    Then the answer is a 409 problem

    Examples:
      | status     |
      | CREATED    |
      | FINALIZING |
      | FINALIZED  |

  @D18 @D53 @negative
  Scenario: Issue for an unknown agreement or with an invalid body
    When the connector calls issue for an unknown agreement id
    Then the answer is a 404 problem
    Given a Provider-side usage contract in establishment status CREATED
    When the connector calls issue with an invalid body
    Then the answer is a 400 problem

  @AC_SIMPL-19934_AC1 @D18 @D40 @D53 @serial @slow
  Scenario Outline: Issue signs a record whose automatic signing failed
    Given a Provider-side usage contract whose automatic signing failed
    When the connector calls issue <mode>
    Then issue answers 201 with status FINALIZING
    And the Provider signs and stores the usage contract
    And the Provider's credential holds exactly the six fields of its own record
    And the signed usage contract is sent to the connector

    Examples:
      | mode           |
      | without a body |
      | with a body    |

  @AC_SIMPL-19934_AC2 @D18 @D33 @D27 @serial @slow @negative
  Scenario Outline: A signing service error answers 500 with an error reference
    Given a Provider-side usage contract whose automatic signing failed
    And the <stub> stub is in mode FAIL_500
    When the connector calls issue without a body
    Then the answer is a 500 problem
    And the usage contract keeps establishmentStatus FINALIZING
    And the usage contract has no providerSignatureDate
    When the connector sets the establishment status to FINALIZED
    Then the answer is a 409 problem

    Examples:
      | stub      |
      | vc-issuer |
      | signer    |

  @AC_SIMPL-19938_AC2.2 @AC_SIMPL-19938_AC3.2 @AC_SIMPL-19938_AC4.2 @D19 @serial @slow @negative
  Scenario Outline: A wallet failure names the storage problem
    Given a Provider-side usage contract whose automatic signing failed
    And the wallet stub is in mode <mode>
    When the connector calls issue without a body
    Then the problem detail says <message>
    And the usage contract keeps establishmentStatus FINALIZING
    And the usage contract has no providerSignatureDate
    When the connector reads the agreement file
    Then the answer is a 404 problem

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |

  @AC_SIMPL-19934_AC2 @D41 @D32 @D64 @serial @slow @negative
  Scenario: A failing automatic signing is tried four times
    Given the background calls to the wallet are healthy
    And a Provider-side usage contract in establishment status CREATED
    And the wallet stub is in mode UNAVAILABLE
    When the connector submits the signed credential with none
    Then the validation ends with result SUCCESS
    And the signing is tried exactly 4 times in the wallet
    And the usage contract keeps establishmentStatus FINALIZING
    And the usage contract has no providerSignatureDate

  @D41 @D6 @slow
  Scenario: An establishment that does not progress is terminated
    When usage contracts of every unfinished kind stay unchanged for the establishment timeout
    Then the unfinished ones are TERMINATED and the finalized one is not

  @D46 @D57 @D11
  Scenario Outline: Billing finds only active Provider-side usage contracts
    Given a usage contract on the Provider side in lifecycle state <state>
    When the existing usage contracts for billing are searched for this resource
    Then the billing search lists <count> usage contracts

    Examples:
      | state      | count |
      | ACTIVE     | 1     |
      | SUSPENDED  | 1     |
      | TERMINATED | 0     |
      | REVOKED    | 0     |

  @D46
  Scenario: Billing does not see Consumer-side or unfinished usage contracts
    Given a Consumer-side usage contract in establishment status FINALIZED
    When the existing usage contracts for billing are searched for this resource
    Then the billing search lists 0 usage contracts
    Given a Provider-side usage contract in establishment status FINALIZING
    When the existing usage contracts for billing are searched for this resource
    Then the billing search lists 0 usage contracts
    And the billing search over everything is sorted by agreement id and paged

  @D46 @D31 @negative @NFR-04 @Q3
  Scenario Outline: The billing search refuses bad input
    When the billing search is called with <kind>
    Then the answer is a 400 problem

    Examples:
      | kind                 |
      | size 0               |
      | size 101             |
      | page -1              |
      | an unknown field     |
      | an unknown parameter |

  @D46
  Scenario Outline: Billing filters are exact and combined with AND
    Given a usage contract on the Provider side in lifecycle state ACTIVE
    When the billing search filters on definition, Provider, Consumer and resource with <wrong> not matching
    Then the billing search lists <count> usage contracts

    Examples:
      | wrong                | count |
      | nothing              | 1     |
      | contractDefinitionId | 0     |
      | providerId           | 0     |
      | consumerId           | 0     |

  @D46 @D31
  Scenario: Billing pages the results
    Given three active usage contracts share one contract definition
    Then the billing search pages them in agreement id order

  @D6 @D40
  Scenario: The connector can terminate a Consumer-side offer that is CREATED
    Given a Consumer-side usage contract in establishment status CREATED
    When the connector sets the establishment status to TERMINATED
    Then the status answer is TERMINATED
    And the usage contract reads establishmentStatus TERMINATED

  @D6 @D40
  Scenario: Confirming a finalized Consumer-side usage contract changes nothing
    Given a Consumer-side usage contract in establishment status FINALIZED
    When the connector sets the establishment status to FINALIZED
    Then the status answer is FINALIZED
    And the usage contract keeps establishmentStatus FINALIZED
