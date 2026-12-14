Feature: OFFB-1 The Governance Authority off-boards a participant whose checks all pass

  Background:
    Given I am "operator1"

  @AC_OFFB-1_AC1 @AC_OFFB-1_AC8 @D137 @D156 @D159 @OFFB-1
  Scenario: every check passes: 201 COMPLETED with exact counts, a Location and the same record on read
    Given P is an ACTIVE provider whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    When I off-board P with reason "Participant asked to leave, case GA-2026-114."
    Then the answer is 201
    And result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And participant.id is the id of P
    And check "ACTIVE_CONTRACTS" is "PASSED" without activeCount
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED" without activeCount
    And revokedCredentials is 3
    And failedRevocations is 0
    And disabledAccounts is 1
    And disabledUserIds is the users "U1" of P
    And failedAccounts is 0
    And notification is QUEUED or SENT
    And the reason is "Participant asked to leave, case GA-2026-114."
    And the timestamps have at most microsecond precision
    And the Location header is the path of the attempt of P
    And a GET on the Location answers 200 with the same id, participant, result, checks and revokedCredentials

  @AC_OFFB-1_AC2 @AC_OFFB-1_AC3 @D103 @D130 @D149 @OFFB-1
  Scenario: the order of the calls: mark, all suspensions, all revocations, OFFBOARDED last
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And PATCH "SUSPENDED" was sent only for the credentials "a, c2" of P
    And PATCH "REVOKED" was sent only for the credentials "a, c2, c3" of P
    And the status of P is set OFFBOARDING before any credential change, every suspension before the first revocation, and OFFBOARDED after every revocation and account update
    And the credential lists of P with status VALID and then SUSPENDED were read with pageSize 100
    And every PATCH for P carries the reason of the attempt for its status

  @AC_OFFB-1_AC5 @OFFB-1
  Scenario: EXPIRED and REVOKED credentials are left alone
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status  | agent |
      | a          | VALID   | a     |
      | old        | EXPIRED | a     |
      | gone       | REVOKED | a     |
    When I off-board P
    Then the answer is 201
    And revokedCredentials is 1
    And PATCH "REVOKED" was sent only for the credentials "a" of P
    And PATCH "SUSPENDED" was sent only for the credentials "a" of P

  @AC_OFFB-1_AC6 @D152 @OFFB-1
  Scenario: a participant that never held a credential is off-boarded with nothing to revoke
    Given P is an ACTIVE consumer with no agent and no credential
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 0
    And check "ACTIVE_CONTRACTS" is "NOT_APPLICABLE" without activeCount
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE" without activeCount
    And no PATCH was sent for P
    And participant.status is "OFFBOARDED"

  @AC_OFFB-1_AC7 @D103 @D105 @D150 @OFFB-1
  Scenario: every outgoing call carries the token its interface asks for
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And the credential calls for P carry an exchanged token with my subject and the Identity Provider as audience, never my own token
    And the calls to the agents of P carry no Authorization header
    And the account updates of P carry a service token with scope "user:disable" and my id in X-Simpl-Operator-Id
    And the read of the recorded users of P carries a service token with scope "tier1Users:read"
    And the status changes of P carry a service token with scope "participant:offboard"
    And the Catalogue call for P carries a service token with scope "resourceDescription:read"
    And the participant reads of P carry a service token with scope "participant:read"
