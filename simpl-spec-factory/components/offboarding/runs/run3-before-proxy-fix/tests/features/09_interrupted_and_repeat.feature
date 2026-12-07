Feature: An interrupted off-boarding can be repeated until the participant is OFFBOARDED (OFFB-9)

  @AC_OFFB-9_AC1 @D103 @E116
  Scenario: A failed revocation does not stop the others and the attempt ends INTERRUPTED
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" holds credentials "VALID,VALID"
    And Onboarding has recorded 1 Tier 1 accounts for "P"
    And the Identity Provider answers 503 to the revocation of credential 2 of "P"
    When I off-board "P"
    Then the answer status is 201
    And the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    And the attempt counts are 2 revoked, 1 failed revocations, 0 disabled accounts and 0 failed accounts
    And the attempt lists no disabled account
    And the attempt notification is "NOT_APPLICABLE"
    And credential 1 of "P" was revoked 1 times
    And credential 2 of "P" was tried for revocation at least 1 times
    And credential 3 of "P" was revoked 1 times
    And Onboarding was called 0 times for "P"
    And Users and Roles received no call for the accounts of "P"
    And the Identity Provider received the status "OFFBOARDED" for "P" 0 times
    And the Identity Provider shows "P" with status "OFFBOARDING"
    And the Identity Provider shows credential 2 of "P" with status "SUSPENDED"

  @AC_OFFB-9_AC2 @AC_OFFB-9_AC8 @D103
  Scenario: Both suspended, revocations refused: INTERRUPTED; the repeat revokes what is left without any check
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" holds credentials "VALID"
    And the Identity Provider answers 503 to every revocation of "P"
    When I off-board "P"
    Then the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    And the attempt counts are 0 revoked, 2 failed revocations, 0 disabled accounts and 0 failed accounts
    And the Identity Provider shows credential 1 of "P" with status "SUSPENDED"
    And the Identity Provider shows credential 2 of "P" with status "SUSPENDED"
    Given the Identity Provider no longer fails the credential calls of "P"
    When I off-board "P" again
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt has no checks
    And the attempt counts are 2 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts
    And agent "A1" was called 0 times
    And the Catalogue was called 0 times for "P"

  @AC_OFFB-9_AC3 @AC_OFFB-10_AC3 @AC_OFFB-10_AC4 @D103
  Scenario: An account that could not be disabled interrupts the attempt, the repeat disables it and completes
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 2 Tier 1 accounts for "P"
    And Users and Roles answers 503 to the update of Tier 1 account 2 of "P"
    When I off-board "P"
    Then the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    And the attempt counts are 1 revoked, 0 failed revocations, 1 disabled accounts and 1 failed accounts
    And the attempt lists the disabled accounts 1 of "P"
    And account 1 of "P" was updated 1 times
    And account 2 of "P" was tried for update at least 1 times
    And the Identity Provider received the status "OFFBOARDED" for "P" 0 times
    And the attempt notification is "NOT_APPLICABLE"
    And no e-mail notice for "P" is published
    Given Users and Roles no longer fails the account updates of "P"
    When I off-board "P" again
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt lists the disabled accounts 2 of "P"
    And the attempt has no checks
    And the attempt counts are 0 revoked, 0 failed revocations, 1 disabled accounts and 0 failed accounts
    And credential 1 of "P" was not changed
    And account 1 of "P" was updated 0 times

  @AC_OFFB-9_AC4 @D103
  Scenario: A refusal of OFFBOARDED gives INTERRUPTED and a recorded attempt, not 500
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 when "P" is set to OFFBOARDED
    When I off-board "P"
    Then the answer status is 201
    And the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    When I read the attempt at the Location header
    Then the answer is the same attempt as the one answered before

  @AC_OFFB-9_AC5 @D103
  Scenario: OFFBOARDED refused with 409 although every revocation succeeded: INTERRUPTED, and a repeat can complete
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 409 when "P" is set to OFFBOARDED
    When I off-board "P"
    Then the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    Given the Identity Provider answers the status calls of "P" normally again
    When I off-board "P" again
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"

  @AC_OFFB-9_AC6 @A25 @E116
  Scenario: A credential found REVOKED just before its revocation is skipped and not counted
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" holds credentials "VALID"
    And credential 2 of "P" was revoked by someone else after it was listed
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And the attempt counts are 1 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts
    And credential 2 of "P" was revoked 0 times
    And the credential of "P" read just before each revocation

  @AC_OFFB-9_AC7 @D103
  Scenario: A repeat by another operator is a new attempt and the first one stays as it was
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 to every revocation of "P"
    When I off-board "P"
    Then the attempt has result "INTERRUPTED"
    And I note the first attempt
    Given the Identity Provider no longer fails the credential calls of "P"
    And I am "operator2"
    When I off-board "P" again
    Then the attempt has result "COMPLETED"
    And the attempt was requested by "operator2"
    And the attempt is not the first attempt
    When I read the first attempt of "P"
    Then the stored attempt is as it was answered

  @AC_OFFB-9_AC9 @A25 @AD-23
  Scenario: A credential still VALID after a failed suspension is suspended before it is revoked on the repeat
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And agent "A1" reports 0 agreements and 0 negotiations
    And participant "P" holds credentials "VALID"
    And the Identity Provider answers 503 to the suspension of credential 1 of "P"
    And the Identity Provider answers 503 to the revocation of credential 1 of "P"
    When I off-board "P"
    Then the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    Given the Identity Provider no longer fails the credential calls of "P"
    When I off-board "P" again
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt counts are 1 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts
    And the status changes and credential changes of "P" are in order
      | step            |
      | PATCH SUSPENDED |
      | PATCH REVOKED   |
      | PUT OFFBOARDED  |
    And the credential of "P" read just before each revocation

  @AC_OFFB-9_AC10 @slow @Q103
  Scenario: 150 VALID credentials are read in pages of 100, suspended and revoked
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And agent "A1" reports 0 agreements and 0 negotiations
    And participant "P" holds 150 VALID credentials
    When I off-board "P"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt has "revokedCredentials" = 150
    And the VALID list of "P" was read in 2 pages
    And the VALID list of "P" was read before the SUSPENDED list

  @AC_OFFB-9_AC11 @slow @fault @D125 @Q107
  Scenario: A crash after OFFBOARDED was set is closed by the recovery job as COMPLETED, recovered, with one e-mail
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider applies OFFBOARDED of "P" but answers only after 40000 milliseconds
    When I start the off-boarding of "P" in the background
    And the backend is killed 6 seconds after the call started
    And the backend is started again
    Then the lock of "P" has expired and the recovery job has run
    And exactly one e-mail notice for "P" is published within 90 seconds
    And the attempt of "P" is found from its e-mail notice
    When I read the attempt of "P"
    Then the stored attempt has result "COMPLETED"
    And the attempt has "recovered" = true
    And the attempt counts are 0 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts

  @AC_OFFB-9_AC12 @D103
  Scenario: A participant in OFFBOARDING with no recorded passed attempt gets the checks again
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider now shows "P" with status "OFFBOARDING"
    And agent "A1" reports 1 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt shows result "STOPPED" and participant status "OFFBOARDING"
    And the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And no write call reached any neighbour for "P"

  @AC_OFFB-9_AC13 @negative
  Scenario Outline: A refused revocation call (401 or 403) interrupts the attempt
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers <code> to every revocation of "P"
    When I off-board "P"
    Then the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    And the attempt has "failedRevocations" = 1

    Examples:
      | code |
      | 401  |
      | 403  |

  @AC_OFFB-9_AC13 @negative
  Scenario Outline: A refusal on the read of the participant gives 503 and nothing changes
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers <code> to the read of "P"
    When I off-board "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    And no write call reached any neighbour for "P"

    Examples:
      | code |
      | 401  |
      | 403  |
