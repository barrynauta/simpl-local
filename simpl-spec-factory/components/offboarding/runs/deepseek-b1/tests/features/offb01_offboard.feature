Feature: OFFB-1 A GA operator off-boards a participant whose checks all pass

  Background:
    Given I am "operator1"

  @AC_OFFB-1_AC1 @D102 @D130
  Scenario: a provider and consumer that passes both checks is off-boarded in one call
    Given P is an ACTIVE provider whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P with reason "Participant asked to leave, case GA-2026-114."
    Then the answer is 201
    And result is "COMPLETED"
    And participant.id is the id of P
    And participant.status is "OFFBOARDED"
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount
    And revokedCredentials is 3
    And failedRevocations is 0
    And disabledAccounts is 1
    And disabledUserIds is "U1" of P
    And failedAccounts is 0
    And notification is QUEUED or SENT
    And reason is "Participant asked to leave, case GA-2026-114."
    And requestedBy is the subject of "operator1"

  @AC_OFFB-1_AC2 @D103 @E113 @E116
  Scenario: after a completed off-boarding the participant is OFFBOARDED and every credential REVOKED
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | SUSPENDED | a     |
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And the Identity Provider shows P with status OFFBOARDED
    And the credentials "a, c2" of P are REVOKED
    And PATCH "REVOKED" was sent only for the credentials "a, c2" of P

  @AC_OFFB-1_AC3 @D130 @D149
  Scenario: mark, then every suspension, then the revocations, then OFFBOARDED
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And PATCH "SUSPENDED" was sent only for the credentials "a, c2" of P
    And PATCH "REVOKED" was sent only for the credentials "a, c2, c3" of P
    And the calls for P came in the order mark, suspensions, revocations, accounts, offboarded
    And the credential lists of P were read for VALID and SUSPENDED with pageSize 100 after the mark
    And every credential change of P carries the reason of the attempt

  @AC_OFFB-1_AC5
  Scenario: expired and revoked credentials are left as they are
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
    And the credential "old" of P stays EXPIRED
    And the credential "gone" of P stays REVOKED

  @AC_OFFB-1_AC6 @D152
  Scenario: a participant that never held a credential is off-boarded without a revocation
    Given P is an ACTIVE participant without any agent or credential
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 0
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE and no activeCount
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE and no activeCount
    And no revocation was sent for P
    And the Identity Provider shows P with status OFFBOARDED

  @AC_OFFB-1_AC7 @D150 @E101 @OWASP-02
  Scenario: every neighbour gets the token the design names, never the operator's own
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And the credential calls for P carry a token exchanged from the one of "operator1"
    And the call to the Contract Manager of P carries no Authorization header and no participant id
    And the account calls of P carry a service token with scope "user:disable" and the operator id of "operator1"
    And the read of the Tier 1 users of P carries a service token with scope "tier1Users:read"
    And the status changes of P carry a service token with scope "participant:offboard", not the one of "operator1"
    And the reads of participant P carry a service token with scope "participant:read"

  @AC_OFFB-1_AC8 @D137
  Scenario: the Location header leads to the recorded attempt
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Location header is the path of the attempt of P
    And I note the answer as "A1"
    When I read the Location of the answer
    Then the answer is 200
    And the attempt read holds the same id, participant, result, checks and revokedCredentials as "A1"
