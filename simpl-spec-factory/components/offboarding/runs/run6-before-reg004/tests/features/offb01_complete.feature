Feature: OFFB-1 The Governance Authority off-boards a participant whose checks all pass

  Background:
    Given I am "operator1"

  @AC_OFFB-1_AC1 @OFFB-1 @D152 @OWA-API3
  Scenario: a participant whose checks pass is off-boarded and the attempt shows every count
    Given P is an ACTIVE provider and consumer whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P with the reason "Participant asked to leave, case GA-2026-114."
    Then the answer is 201
    And result is "COMPLETED"
    And participant.id is P
    And participant.status is "OFFBOARDED"
    And check "ACTIVE_CONTRACTS" is "PASSED"
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"
    And revokedCredentials is 3
    And failedRevocations is 0
    And disabledAccounts is 1
    And disabledUserIds are "U1"
    And failedAccounts is 0
    And notification is "QUEUED" or "SENT"
    And reason is "Participant asked to leave, case GA-2026-114."

  @AC_OFFB-1_AC2 @OFFB-1 @D103
  Scenario: the participant is Offboarded and every credential that was VALID or SUSPENDED is revoked, as the journal and the stub show
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And PATCH "REVOKED" was sent for 3 credentials of P
    And PUT status "OFFBOARDED" for P came after the last PATCH for P
    And the Identity Provider shows P with status "OFFBOARDED"
    And credential "a" of P shows the status "REVOKED"
    And credential "c2" of P shows the status "REVOKED"
    And credential "c3" of P shows the status "REVOKED"

  @AC_OFFB-1_AC3 @OFFB-1 @D130 @D149 @D150
  Scenario: the mark comes first, every suspension comes before the first revocation, the lists are read per status and each change carries its reason
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    When I off-board P
    Then the answer is 201
    And PUT status "OFFBOARDING" for P came before any PATCH for P
    And PATCH "SUSPENDED" was sent for 2 credentials of P
    And the first PATCH "REVOKED" for P came after every PATCH "SUSPENDED" for P
    And PUT status "OFFBOARDED" for P came after the last PATCH for P
    And the credentials of P were listed with status VALID and then with status SUSPENDED with pageSize 100
    And each PATCH for P carries the reason of its attempt

  @AC_OFFB-1_AC5 @OFFB-1
  Scenario: an expired and a revoked older credential are left alone
    Given P is an ACTIVE consumer whose checks pass
    And P holds one older credential with status EXPIRED and one with status REVOKED for agent "a"
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 1
    And PATCH "REVOKED" was sent only for the credentials "a" of P
    And credential "old1" of P shows the status "EXPIRED"
    And credential "old2" of P shows the status "REVOKED"

  @AC_OFFB-1_AC6 @OFFB-1 @A18
  Scenario: a participant that never held a credential is off-boarded without any revocation
    Given participant P is ACTIVE
    And P has no agent and no credential
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 0
    And no PATCH was sent for P
    And the Identity Provider shows P with status "OFFBOARDED"

  @AC_OFFB-1_AC7 @OFFB-1 @OWA-API10
  Scenario: the tokens of the calls to the neighbours are the ones the architecture fixes
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And the calls that list, suspend and revoke the credentials of P carry a token exchanged from the token of "operator1"
    And the Contract Manager of agent "a" of P was called with GET and no Authorization header
    And the account calls for P carry a service token with the scope "user:disable" and the header X-Simpl-Operator-Id of "operator1"
    And the read of the recorded user ids of P carries a service token with the scope "tier1Users:read"
    And the status changes of P carry a service token with the scope "participant:offboard" and not the token of "operator1"

  @AC_OFFB-1_AC8 @OFFB-1 @D137
  Scenario: the Location header is a path and a read of it gives the same attempt
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Location header is a path to the attempt in the body
    And I note the answer as "A1"
    When I read the Location of the last answer
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification
