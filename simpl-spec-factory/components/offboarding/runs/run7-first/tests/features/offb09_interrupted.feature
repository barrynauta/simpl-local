Feature: OFFB-9 An interrupted off-boarding can be repeated until the participant is OFFBOARDED

  Background:
    Given I am "operator1"

  @AC_OFFB-9_AC1 @AC_OFFB-12_AC3 @D130
  Scenario: one revocation fails: every credential is tried, the rest is skipped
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
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 2
    And failedRevocations is 1
    And disabledAccounts is 0
    And disabledUserIds is empty
    And failedAccounts is 0
    And notification is "NOT_APPLICABLE"
    And PATCH "REVOKED" was sent only for the credentials "a, c2, c3" of P
    And Onboarding was not called for P
    And Users and Roles was not called for P
    And PUT status OFFBOARDED was not sent for P
    And the Identity Provider shows P with status OFFBOARDING
    And the credential "c2" of P is SUSPENDED

  @AC_OFFB-9_AC2 @AC_OFFB-26_AC6 @E124
  Scenario: the repeat does not run the checks and revokes only what is left
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    And the Identity Provider answers 503 to the revocation of credential "c3" of P
    When I off-board P
    Then result is "INTERRUPTED"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And checks is empty
    And revokedCredentials is 2
    And failedRevocations is 0
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And PATCH "REVOKED" was sent only for the credentials "c2, c3" of P

  @AC_OFFB-9_AC3 @D149
  Scenario: nothing left to revoke: the repeat only sets OFFBOARDED
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status  | agent |
      | a          | VALID   | a     |
      | old        | EXPIRED | a     |
    And the Identity Provider answers 503 when P is set to OFFBOARDED
    When I off-board P
    Then result is "INTERRUPTED"
    Given the Identity Provider now accepts every status change of P
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 0
    And no revocation was sent for P
    And PUT status OFFBOARDED was sent for P

  @AC_OFFB-9_AC4 @D133
  Scenario Outline: setting OFFBOARDED answers <code>: INTERRUPTED and recorded, not an error answer
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <code> when P is set to OFFBOARDED
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And PUT status OFFBOARDED was tried <tries> times for P
    When I read the attempt of the last off-boarding of P
    Then the answer is 200
    And result is "INTERRUPTED"

    Examples:
      | code | tries |
      | 503  | 3     |
      | 500  | 1     |

  @AC_OFFB-9_AC5
  Scenario: the Identity Provider refuses OFFBOARDED with 409: INTERRUPTED, and a repeat completes
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 409 when P is set to OFFBOARDED
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    Given the Identity Provider now accepts every status change of P
    When I off-board P again
    Then result is "COMPLETED"

  @AC_OFFB-9_AC6 @E116
  Scenario: a credential found REVOKED just before its revocation is skipped and not counted
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And credential "c2" of P is found REVOKED when it is read just before its revocation
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 1
    And failedRevocations is 0
    And PATCH "REVOKED" was sent only for the credentials "a" of P

  @D136 @AC_OFFB-9_AC1
  Scenario: the read before a revocation keeps failing: that credential counts as failed and is not revoked
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And reading credential "c2" of P before its revocation answers 503 on every try
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And revokedCredentials is 1
    And failedRevocations is 1
    And PATCH "REVOKED" was sent only for the credentials "a" of P

  @AC_OFFB-9_AC7 @AC_OFFB-11_AC12
  Scenario: the repeat by another operator is a new attempt; the first one does not change
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the revocation of credential "a" of P
    When I off-board P
    Then result is "INTERRUPTED"
    And I note the answer as "A1"
    Given the Identity Provider now accepts every revocation of P
    When "operator2" off-boards P
    Then result is "COMPLETED"
    And requestedBy is the subject of "operator2"
    And the attempt has a new id other than "A1"
    When I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification

  @AC_OFFB-9_AC8 @D130
  Scenario: every revocation fails: both credentials stay SUSPENDED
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
    And the credentials "a, c2" of P are SUSPENDED

  @D133 @AC_OFFB-9_AC1
  Scenario Outline: a revocation answering <code> is tried <tries> times
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <code> to the revocation of credential "a" of P
    When I off-board P
    Then result is "INTERRUPTED"
    And the revocation of credential "a" of P was sent <tries> times

    Examples:
      | code | tries |
      | 503  | 3     |
      | 504  | 3     |
      | 500  | 1     |

  @AC_OFFB-9_AC9
  Scenario: a credential left VALID by a failed suspension is suspended before it is revoked in the repeat
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to the suspension of credential "c2" of P
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    When I off-board P
    Then result is "INTERRUPTED"
    And the credential "c2" of P is VALID
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 1
    And credential "c2" of P was suspended before it was revoked

  @AC_OFFB-9_AC10 @D149 @Q103 @slow
  Scenario: 150 credentials are read in pages of 100 and all revoked
    Given P is an ACTIVE consumer whose checks pass
    And P holds 150 VALID credentials
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 150
    And after the mark the VALID list of P was read 2 times and the SUSPENDED list 2 times
    And the Identity Provider got 150 PATCH "SUSPENDED" calls for different credentials of P
    And the Identity Provider got 150 PATCH "REVOKED" calls for different credentials of P

  @AC_OFFB-9_AC11 @Q107 @E123 @docker @slow
  Scenario: the service stops after OFFBOARDED: the recovery job records COMPLETED and releases one e-mail
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 9 seconds
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    And I wait 30 seconds
    Then the recovered attempt of P reads back with result "COMPLETED", recovered true and counts 0
    And exactly one EmailNotification for P is published

  @AC_OFFB-9_AC12
  Scenario: OFFBOARDING set another way, without recorded passed checks: the checks run
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And the Identity Provider now shows P with status OFFBOARDING
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And participant.status is "OFFBOARDING"
    And no call that changes anything was sent for P

  @AC_OFFB-9_AC13 @negative
  Scenario Outline: the revocations are refused with <code> after the mark: INTERRUPTED
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers <code> to every revocation of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And failedRevocations is 2

    Examples:
      | code |
      | 401  |
      | 403  |
