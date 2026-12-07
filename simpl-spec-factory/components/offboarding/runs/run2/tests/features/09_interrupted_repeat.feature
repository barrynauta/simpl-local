Feature: An interrupted off-boarding can be repeated until the participant is OFFBOARDED (OFFB-9)

  @AC_OFFB-9_AC1 @D103 @E113
  Scenario: One revocation fails, the others are still tried, accounts and OFFBOARDED are skipped
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P holds 3 VALID credentials
    And Onboarding has recorded 1 Tier 1 user ids
    And the Identity Provider answers 503 to the revocation of credential 2
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the recorded attempt has participant status OFFBOARDING
    And a revocation was sent for each of 1, 2, 3
    And the attempt has field revokedCredentials equal to 2
    And the attempt has field failedRevocations equal to 1
    And the attempt has field disabledAccounts equal to 0
    And the attempt has field disabledUserIds equal to []
    And the attempt has field failedAccounts equal to 0
    And the attempt has field notification equal to "NOT_APPLICABLE"
    And no call went to Onboarding
    And no call went to Users and Roles at all
    And the status changes of P were, in order: OFFBOARDING
    And the Identity Provider stub shows P as OFFBOARDING
    And the Identity Provider stub shows credential 2 as SUSPENDED
    And no EmailNotification for P is published

  @AC_OFFB-9_AC8 @AC_OFFB-9_AC2 @D103
  Scenario: Every revocation fails, the credentials stay suspended, and the repeat finishes without checks
    Given participant P is ACTIVE with roles PROVIDER and CONSUMER
    And P has an agent whose latest credential is VALID
    And P holds 2 VALID credentials
    And the Identity Provider answers 503 to the revocation of credential 1
    And the Identity Provider answers 503 to the revocation of credential 2
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the attempt has field revokedCredentials equal to 0
    And the attempt has field failedRevocations equal to 2
    And the recorded attempt has participant status OFFBOARDING
    And the Identity Provider stub shows credential 1 as SUSPENDED and credential 2 as SUSPENDED
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED
    And the recorded attempt has participant status OFFBOARDED
    And the attempt has an empty checks list
    And the attempt has field revokedCredentials equal to 2
    And the attempt has field failedRevocations equal to 0
    And no agent of P was called
    And the Catalogue was not called
    And exactly 2 revocations were sent

  @AC_OFFB-9_AC4 @AC_OFFB-9_AC3 @D103
  Scenario: OFFBOARDED refused after every revocation succeeded gives INTERRUPTED, and the repeat only sets OFFBOARDED
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 to the status change to OFFBOARDED
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the recorded attempt has participant status OFFBOARDING
    And the attempt is recorded and can be read with the same result
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has field revokedCredentials equal to 0
    And no revocation was sent
    And the Identity Provider stub shows P as OFFBOARDED

  @AC_OFFB-9_AC5 @D103
  Scenario: A 409 on OFFBOARDED gives INTERRUPTED and a repeat can still complete
    Given a consumer participant P that can be off-boarded
    And the Identity Provider refuses the status change to OFFBOARDED with 409 invalidState
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the recorded attempt has participant status OFFBOARDING
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED

  @AC_OFFB-9_AC6 @D103
  Scenario: A credential found REVOKED just before its revocation is skipped and not counted
    Given a consumer participant P that can be off-boarded
    And P holds 1 VALID credentials
    And credential 2 is read as REVOKED just before its revocation
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has field revokedCredentials equal to 1
    And the attempt has field failedRevocations equal to 0
    And no revocation was sent for credential 2

  @AC_OFFB-9_AC7 @D103
  Scenario: A repeat by another operator is a new attempt and the old record stays
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 to the revocation of credential 1
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the attempt was requested by operator1
    And the attempt has field failedRevocations equal to 1
    And the attempt is remembered as the first attempt
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator2 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt was requested by operator2
    And the attempt differs from the first attempt
    And the first attempt read again has its original values

  @AC_OFFB-9_AC9 @D103
  Scenario: A credential still VALID after a failed suspension is suspended, read, then revoked
    Given a consumer participant P that can be off-boarded
    And P holds 1 VALID credentials
    And the Identity Provider answers 503 to the suspension of credential 1
    And the Identity Provider answers 503 to the revocation of credential 1
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the Identity Provider stub shows credential 1 as VALID
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED
    And credential 1 was suspended, then read, then revoked
    And the attempt has field revokedCredentials equal to 1

  @AC_OFFB-9_AC10 @slow @D103
  Scenario: 150 VALID credentials are read in two pages, suspended and revoked
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P holds 150 VALID credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the credential lists were read page by page until a short page: VALID pages 0,1
    And the attempt has field revokedCredentials equal to 150
    And exactly 150 suspensions were sent
    And exactly 150 revocations were sent
    And the credential lists were read for VALID and then SUSPENDED with pageSize 100

  @AC_OFFB-9_AC11 @slow @fault @D118
  Scenario: A crash after OFFBOARDED is closed by the recovery job as COMPLETED, with one e-mail
    Given a consumer participant P that can be off-boarded
    And the Identity Provider holds the status change to OFFBOARDED for 25 seconds
    When operator1 off-boards P and the backend is killed 8 seconds later and started again
    Then the attempt id is taken from the reasons of the revocations
    And the Identity Provider stub shows P as OFFBOARDED
    And the attempt can be read within 240 seconds with result COMPLETED, recovered true and counts 0
    And exactly one EmailNotification for P is published within 40 seconds

  @AC_OFFB-9_AC11 @slow @fault @D118
  Scenario: A crash while P is OFFBOARDING is closed by the recovery job as INTERRUPTED, without e-mail
    Given a consumer participant P that can be off-boarded
    And the Identity Provider does not answer the revocation of credential 1
    When operator1 off-boards P and the backend is killed 8 seconds later and started again
    Then the attempt id is taken from the reasons of the revocations
    And the attempt can be read within 240 seconds with result INTERRUPTED, recovered true and counts 0
    And no EmailNotification for P is published

  @AC_OFFB-9_AC12 @D103
  Scenario: P in OFFBOARDING without a recorded passed attempt gets the checks again
    Given participant P is OFFBOARDING with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P holds 1 VALID credentials
    And agent 1 reports 1 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 1
    And the Identity Provider stub received no credential change
    And the Identity Provider stub shows P as OFFBOARDING

  @AC_OFFB-9_AC13 @D103
  Scenario Outline: Refused revocations give INTERRUPTED
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers <code> to the revocation of credential 1
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the recorded attempt has participant status OFFBOARDING
    And the attempt has field failedRevocations equal to 1

    Examples:
      | code |
      | 401  |
      | 403  |

  @AC_OFFB-9_AC13 @negative @D103
  Scenario Outline: A refusal on the read of P before the mark gives 503 and nothing changes
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers <code> to the read of P
    When operator1 off-boards P
    Then the answer is a problem of type dependencyUnavailable with status 503
    And the Identity Provider stub received no credential change
    And the Identity Provider stub received no status change for P

    Examples:
      | code |
      | 401  |
      | 403  |
