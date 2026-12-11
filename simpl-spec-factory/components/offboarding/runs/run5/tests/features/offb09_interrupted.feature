@OFFB-9
Feature: OFFB-9 A failed change step interrupts the attempt and a repeat finishes it

  Background:
    Given I am "operator1"

  @AC_OFFB-9_AC1 @D130 @E116
  Scenario: one failed revocation: every credential is tried, the attempt is INTERRUPTED and P stays OFFBOARDING
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
    And Onboarding has recorded the Tier 1 users "U1" for P
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    When I off-board P
    Then the answer is 201
    And a PATCH "REVOKED" was sent for the credentials "a, c2, c3" of P
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the counts are revokedCredentials 2, failedRevocations 1, disabledAccounts 0 and failedAccounts 0
    And disabledUserIds is empty
    And Onboarding was not called for P
    And no updateUserById call was made for P
    And PUT status "OFFBOARDED" was not sent for P
    And notification is "NOT_APPLICABLE"
    And the Tier 1 user "U1" of P is enabled at Users and Roles
    And the Identity Provider shows P with status "OFFBOARDING"
    And the Identity Provider shows the credential "c2" of P with status "SUSPENDED"

  @AC_OFFB-9_AC2 @AC_OFFB-9_AC7 @E124
  Scenario: the repeat after an interruption skips the checks, revokes what is left and completes
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    And the Identity Provider answers 503 to the revocation of credential "c3" of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And I note the answer as "A1"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And "operator2" off-boards P
    Then the answer is 201
    And result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And checks is empty
    And revokedCredentials is 2
    And failedRevocations is 0
    And requestedBy is the subject of "operator2"
    And the attempt has a new id other than "A1"
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And PATCH "REVOKED" was sent only for the credentials "c2, c3" of P
    When I read the attempt "A1" of P
    Then the answer is 200
    And result is "INTERRUPTED"
    And the attempt read equals "A1" in every member except notification

  @AC_OFFB-9_AC3
  Scenario: an OFFBOARDING participant whose credentials are all REVOKED or EXPIRED completes without a revocation
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to PUT status OFFBOARDED for P
    And P has an earlier attempt that ended INTERRUPTED
    Given the Identity Provider now accepts PUT status OFFBOARDED for P
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 0
    And no PATCH "REVOKED" was sent for P
    And PUT status "OFFBOARDED" was sent for P

  @AC_OFFB-9_AC4 @D133
  Scenario: the final status change fails: INTERRUPTED and recorded, not a 500
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to PUT status OFFBOARDED for P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    When I read the last attempt of P
    Then the answer is 200
    And result is "INTERRUPTED"

  @AC_OFFB-9_AC5
  Scenario: the Identity Provider refuses OFFBOARDED with 409: INTERRUPTED, and a repeat completes
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 409 to PUT status OFFBOARDED for P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    Given the Identity Provider now accepts PUT status OFFBOARDED for P
    When I off-board P again
    Then the answer is 201
    And result is "COMPLETED"

  @AC_OFFB-9_AC6
  Scenario: a credential found REVOKED just before its revocation is skipped and not counted
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And credential "c2" of P is found REVOKED just before its revocation
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And no PATCH "REVOKED" was sent for the credential "c2" of P
    And revokedCredentials is 1
    And failedRevocations is 0

  @D136 @negative
  Scenario: a failed read of a credential before its revocation counts as a failed revocation
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the read of credential "c2" of P before its revocation fails
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And no PATCH "REVOKED" was sent for the credential "c2" of P
    And revokedCredentials is 1
    And failedRevocations is 1

  @AC_OFFB-9_AC8 @D130
  Scenario: every revocation fails: both credentials are SUSPENDED while P waits for the repeat
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to every revocation of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 0
    And failedRevocations is 2
    And the Identity Provider shows the credential "a" of P with status "SUSPENDED"
    And the Identity Provider shows the credential "c2" of P with status "SUSPENDED"

  @AC_OFFB-9_AC9
  Scenario: a credential still VALID after a failed suspension is suspended, read and revoked in the repeat
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to the suspension of credential "c2" of P
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    And P has an earlier attempt that ended INTERRUPTED
    Given the Identity Provider now handles credential "c2" of P normally
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 1
    And credential "c2" of P was suspended, read and then revoked, in that order

  @AC_OFFB-9_AC10 @D149 @Q103 @slow
  Scenario: 150 VALID credentials are read in pages of 100, suspended and revoked
    Given P is an ACTIVE consumer whose checks pass
    And P holds 150 VALID credentials
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 150
    And the credential list of P was read with status "VALID" 2 times
    And every credential list of P was read with pageSize 100
    And the VALID list of P was read before the SUSPENDED list
    And 150 PATCH SUSPENDED calls were sent for P
    And 150 PATCH REVOKED calls were sent for P

  @AC_OFFB-9_AC11 @Q107 @E123 @slow
  Scenario: the service stops after OFFBOARDED and before the end entry: the recovery job records COMPLETED and releases the e-mail
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers PUT status OFFBOARDED for P after 6 seconds
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And I wait 2 seconds
    And the lock-test backend is killed
    And I wait 5 seconds
    And the lock-test backend is started again and answers
    Then exactly one EmailNotification for P is published within 60 seconds
    When I read the attempt named in the EmailNotification for P
    Then the answer is 200
    And result is "COMPLETED"
    And the member "recovered" is true
    And the counts are revokedCredentials 0, failedRevocations 0, disabledAccounts 0 and failedAccounts 0

  @AC_OFFB-9_AC11 @Q107 @E123 @slow
  Scenario: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the Identity Provider has received PUT status OFFBOARDING for P
    And I wait 3 seconds
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    And I wait 30 seconds
    Then an attempt record of P with result "INTERRUPTED" and recovered true is logged
    And no EmailNotification for P is published within 5 seconds

  @AC_OFFB-9_AC12
  Scenario: an OFFBOARDING participant without a passed attempt runs the checks and stops
    Given participant P is OFFBOARDING
    And P has the agent "a" whose latest credential is VALID
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 1
    And result is "STOPPED"
    And no credential of P was touched
    And no Users and Roles call was made for P
    And the Identity Provider shows P with status "OFFBOARDING"

  @AC_OFFB-9_AC13 @negative
  Scenario Outline: revocations refused with 401 or 403 interrupt the attempt and are counted
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <code> to every revocation of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And failedRevocations is 1

    Examples:
      | code |
      | 401  |
      | 403  |

  @AC_OFFB-9_AC13 @negative
  Scenario Outline: the same refusal on the read of P gives 503 and nothing changes
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <code> to the read of P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no state-changing call was made for P

    Examples:
      | code |
      | 401  |
      | 403  |
