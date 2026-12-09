Feature: OFFB-9 An interrupted off-boarding can be repeated until the participant is OFFBOARDED

  Background:
    Given I am "operator1"

  @AC_OFFB-9_AC1 @OFFB-9 @negative @D130
  Scenario: one revocation fails: all three are tried and the attempt is INTERRUPTED
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | c1         | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
    And Onboarding has recorded the Tier 1 user "U1" for P
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    When I off-board P
    Then the answer is 201
    And PATCH "REVOKED" was sent for the credential "c1" of P
    And PATCH "REVOKED" was sent for the credential "c2" of P
    And PATCH "REVOKED" was sent for the credential "c3" of P
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 2
    And failedRevocations is 1
    And disabledAccounts is 0
    And disabledUserIds is empty
    And failedAccounts is 0
    And no call was made to Onboarding for P
    And no PUT was sent for the account "U1" of P
    And no PUT status "OFFBOARDED" was sent for P
    And notification is "NOT_APPLICABLE"
    And the Identity Provider shows P with status "OFFBOARDING"
    And credential "c2" of P shows the status "SUSPENDED"

  @AC_OFFB-9_AC2 @OFFB-9
  Scenario: repeating after an interruption revokes only the credentials still open and runs no check
    Given participant P has the status "OFFBOARDING" after an interrupted attempt whose checks passed
    And P holds the credentials
      | credential | status    | agent |
      | c1         | REVOKED   | a     |
      | c2         | SUSPENDED | a     |
      | c3         | SUSPENDED | a     |
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And PATCH "REVOKED" was sent only for the credentials "c2, c3" of P
    And result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And checks is empty
    And revokedCredentials is 2
    And failedRevocations is 0

  @AC_OFFB-9_AC3 @OFFB-9
  Scenario: nothing is left to revoke: P is set to OFFBOARDED and the result is COMPLETED
    Given participant P has the status "OFFBOARDING" after an interrupted attempt whose checks passed
    And P holds the credentials
      | credential | status  | agent |
      | c1         | REVOKED | a     |
      | c2         | EXPIRED | a     |
    When I off-board P
    Then no PATCH was sent for P
    And the Identity Provider received PUT status "OFFBOARDED" for P
    And result is "COMPLETED"
    And revokedCredentials is 0

  @AC_OFFB-9_AC4 @OFFB-9 @negative
  Scenario: the Identity Provider refuses OFFBOARDED with 503: INTERRUPTED, not a 500
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the status change of P to OFFBOARDED
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And I read the attempt of the last answer
    And the answer is 200

  @AC_OFFB-9_AC5 @OFFB-9 @negative
  Scenario: the Identity Provider refuses OFFBOARDED with 409 invalidState: INTERRUPTED and a repeat can complete
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 409 to the status change of P to OFFBOARDED
    When I off-board P
    Then result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    Given the Identity Provider now accepts the status change of P to OFFBOARDED
    When I off-board P again
    Then result is "COMPLETED"

  @AC_OFFB-9_AC6 @OFFB-9
  Scenario: a credential revoked by someone else after it was listed is not revoked again and is not counted
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | c1         | VALID  | a     |
      | c2         | VALID  | a     |
    And credential "c2" of P is revoked by someone else after it was listed
    When I off-board P
    Then the credential of P was read just before its revocation
    And no PATCH "REVOKED" was sent for the credential "c2" of P
    And revokedCredentials is 1
    And failedRevocations is 0
    And result is "COMPLETED"

  @AC_OFFB-9_AC7 @OFFB-9
  Scenario: another operator repeats: a new attempt with its own id, and the first attempt is unchanged
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to every revocation of P
    When I off-board P
    And I note the answer as "A1"
    Then result is "INTERRUPTED"
    Given the Identity Provider now accepts every revocation of P
    When "operator2" off-boards P
    Then result is "COMPLETED"
    And the attempt has a new id other than "A1"
    And requestedBy is the subject of "operator2"
    When I read the attempt "A1" of P
    Then result is "INTERRUPTED"
    And requestedBy is the subject of "operator1"

  @AC_OFFB-9_AC8 @OFFB-9 @negative
  Scenario: both revocations fail: both credentials stay SUSPENDED
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | c1         | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to every revocation of P
    When I off-board P
    Then result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 0
    And failedRevocations is 2
    And credential "c1" of P shows the status "SUSPENDED"
    And credential "c2" of P shows the status "SUSPENDED"

  @AC_OFFB-9_AC9 @OFFB-9
  Scenario: a credential still VALID in an OFFBOARDING participant is suspended before it is revoked
    Given participant P has the status "OFFBOARDING" after an interrupted attempt whose checks passed
    And P holds the credentials
      | credential | status | agent |
      | c1         | VALID  | a     |
    When I off-board P
    Then PATCH "SUSPENDED" for the credential "c1" of P came before its PATCH "REVOKED"
    And the credential of P was read just before its revocation
    And result is "COMPLETED"
    And revokedCredentials is 1

  @AC_OFFB-9_AC10 @OFFB-9 @Q103 @D149 @slow
  Scenario: 150 credentials are read in pages of 100 and all are suspended and revoked
    # run 6 fix: AC10 starts from "P passes its checks"; without an agent the contract check cannot pass (OFFB-17)
    Given P is an ACTIVE consumer whose checks pass
    And P holds 150 VALID credentials
    When I off-board P
    Then the credentials of P were listed with status VALID and then with status SUSPENDED with pageSize 100
    And the VALID list of P was read 2 times and the SUSPENDED list 2 times
    And PATCH "SUSPENDED" was sent for 150 credentials of P
    And PATCH "REVOKED" was sent for 150 credentials of P
    And revokedCredentials is 150
    And result is "COMPLETED"

  @AC_OFFB-9_AC11 @OFFB-9 @D125 @E122 @slow @docker
  Scenario: after a crash with P already OFFBOARDED the recovery job writes COMPLETED, recovered true
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 60 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    Then the attempt of P has an end entry within 90 seconds
    And an attempt record of P with result "COMPLETED" and recovered true is logged
    And exactly one EmailNotification for P is published within 60 seconds

  @AC_OFFB-9_AC12 @OFFB-9 @negative @D148
  Scenario: P is OFFBOARDING but no attempt passed its checks: the checks run and fail and nothing is touched
    Given participant P has the status "OFFBOARDING"
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1
    And result is "STOPPED"
    And no PATCH was sent for P
    And no Users and Roles call was made for P
    And the Identity Provider shows P with status "OFFBOARDING"

  @AC_OFFB-9_AC13 @OFFB-9 @negative
  Scenario Outline: a refusal of the revocation calls leaves the attempt INTERRUPTED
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

  @AC_OFFB-9_AC13 @OFFB-9 @negative
  Scenario Outline: a refusal on the read of P before the mark answers 503 and changes nothing
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <code> to the read of P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no PUT status was sent for P
    And no PATCH was sent for P

    Examples:
      | code |
      | 401  |
      | 403  |

  @D136 @OFFB-9 @negative @D133
  Scenario: the read of a credential before its revocation keeps failing: it is not revoked, the attempt is INTERRUPTED and a repeat completes
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | c1         | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to every read of the credential "c2" of P
    When I off-board P
    Then the answer is 201
    And PATCH "REVOKED" was sent for the credential "c1" of P
    And no PATCH "REVOKED" was sent for the credential "c2" of P
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 1
    And failedRevocations is 1
    Given the Identity Provider now answers the reads of the credential "c2" of P
    When I off-board P again
    Then result is "COMPLETED"
    And revokedCredentials is 1
