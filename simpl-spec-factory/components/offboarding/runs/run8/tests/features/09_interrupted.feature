Feature: OFFB-9 An interrupted off-boarding can be repeated

  Background:
    Given I am "operator1"

  @AC_OFFB-9_AC1 @D133 @OFFB-9
  Scenario: one revocation fails: INTERRUPTED with exact counts, accounts and OFFBOARDED skipped
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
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
    And Onboarding was not asked for P
    And no Users and Roles call was made for P
    And the status of P was never set to "OFFBOARDED"

  @AC_OFFB-9_AC3 @OFFB-9
  Scenario: a repeat with nothing left to revoke only finishes
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to setting P to OFFBOARDED
    When I off-board P
    Then result is "INTERRUPTED"
    Given the Identity Provider accepts setting P to OFFBOARDED again
    When I look only at the calls from now on
    And I off-board P
    Then result is "COMPLETED"
    And revokedCredentials is 0
    And checks is empty
    And no PATCH was sent for P

  @AC_OFFB-9_AC4 @D133 @OFFB-9
  Scenario: OFFBOARDED refused with 503: INTERRUPTED, recorded, never 500
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to setting P to OFFBOARDED
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And a GET on the Location answers 200 with the same id, participant, result, checks and revokedCredentials

  @AC_OFFB-9_AC5 @OFFB-9
  Scenario: the Identity Provider refuses OFFBOARDED with 409: INTERRUPTED, a repeat completes
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 409 to setting P to OFFBOARDED
    When I off-board P
    Then result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    Given the Identity Provider accepts setting P to OFFBOARDED again
    When I off-board P
    Then result is "COMPLETED"

  @AC_OFFB-9_AC6 @E116 @D136 @OFFB-9
  Scenario: a credential found REVOKED just before its revocation is skipped and not counted
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider reads credential "c2" of P as "REVOKED" before its revocation
    When I off-board P
    Then result is "COMPLETED"
    And revokedCredentials is 1
    And failedRevocations is 0
    And PATCH "REVOKED" was sent only for the credentials "a" of P

  @D136 @negative @OFFB-9
  Scenario: a failed read of a credential before its revocation counts as failed
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to the read of credential "c2" of P
    When I off-board P
    Then result is "INTERRUPTED"
    And revokedCredentials is 1
    And failedRevocations is 1
    And PATCH "REVOKED" was sent only for the credentials "a" of P

  @AC_OFFB-9_AC7 @AC_OFFB-9_AC2 @OFFB-9
  Scenario: the repeat by another operator skips the checks and is a new attempt
    Given P is an ACTIVE provider whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    And the Identity Provider answers 503 to the revocation of credential "c3" of P
    When I off-board P
    Then result is "INTERRUPTED"
    And I note the answer as "A1"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And "operator2" off-boards P
    Then result is "COMPLETED"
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

  @AC_OFFB-9_AC8 @D130 @OFFB-9
  Scenario: suspended but never revoked: P cannot use its credentials while it waits
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "a" of P
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    When I off-board P
    Then result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 0
    And failedRevocations is 2
    And PATCH "SUSPENDED" was sent only for the credentials "a, c2" of P

  @AC_OFFB-9_AC9 @OFFB-9
  Scenario: a repeat suspends a credential that stayed VALID before revoking it
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the suspension of credential "a" of P
    And the Identity Provider answers 503 to the revocation of credential "a" of P
    When I off-board P
    Then result is "INTERRUPTED"
    Given the Identity Provider now accepts every revocation of P
    And the Identity Provider now accepts every suspension of P
    When I look only at the calls from now on
    And I off-board P
    Then result is "COMPLETED"
    And revokedCredentials is 1
    And PATCH "SUSPENDED" was sent only for the credentials "a" of P
    And every PATCH "SUSPENDED" for P came before every PATCH "REVOKED"

  @AC_OFFB-9_AC10 @D149 @slow @OFFB-9
  Scenario: 150 VALID credentials are read in pages of 100 and all revoked
    Given P is an ACTIVE consumer whose checks pass
    And P holds 149 more VALID credentials
    When I off-board P
    Then result is "COMPLETED"
    And revokedCredentials is 150
    And the VALID and the SUSPENDED list of P were each read in 2 pages of 100
    And 150 credentials of P got PATCH "SUSPENDED" and PATCH "REVOKED"

  @AC_OFFB-9_AC11 @Q107 @E123 @docker @slow @OFFB-9
  Scenario: stopped after OFFBOARDED and before the end entry: the recovery job records COMPLETED
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 30 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    Then an attempt record of P with result "COMPLETED" and recovered true is logged within 90 seconds
    And the recovered record of P has the counts 0
    And exactly one EmailNotification for P is published

  @AC_OFFB-9_AC12 @OFFB-9
  Scenario: OFFBOARDING set another way: the checks run and a failed check stops
    Given P is an ACTIVE consumer whose checks pass
    And P has status "OFFBOARDING" at the Identity Provider
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1
    And participant.status is "OFFBOARDING"
    And no write call was made for P

  @AC_OFFB-9_AC13 @negative @OFFB-9
  Scenario Outline: the revocations are refused after the mark: INTERRUPTED
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <status> to the revocation of credential "a" of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And failedRevocations is 1

    Examples:
      | status |
      | 401    |
      | 403    |

  @AC_OFFB-9_AC13 @negative @OFFB-9
  Scenario Outline: the same refusal on the read of P before the mark gives 503
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <status> to the read of P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no write call was made for P

    Examples:
      | status |
      | 401    |
      | 403    |

  @D133 @OFFB-9
  Scenario: a neighbour write that fails once with 503 is retried and the attempt completes
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 once to setting P to OFFBOARDED
    When I off-board P
    Then result is "COMPLETED"

  @D133 @OFFB-9
  Scenario Outline: each retried neighbour call that fails once with 503 still completes
    Given P is an ACTIVE consumer whose checks pass
    And the neighbour answers 503 once to <call> of P
    When I off-board P
    Then result is "COMPLETED"
    And <call> of P was sent at least twice

    Examples:
      | call                      |
      | the credential suspension |
      | the credential revocation |
      | the account update        |
      | the Onboarding read       |
      | the participant read      |
      | the credential list       |
      | the credential read       |
