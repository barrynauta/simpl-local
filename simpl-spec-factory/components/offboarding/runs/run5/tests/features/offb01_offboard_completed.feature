@OFFB-1
Feature: OFFB-1 The Governance Authority off-boards a participant whose checks all pass

  Background:
    Given I am "operator1"

  @AC_OFFB-1_AC1 @D149 @D152 @API-36
  Scenario: an ACTIVE provider and consumer whose checks pass is offboarded with result COMPLETED
    Given participant P is ACTIVE
    And P has participantRoles "PROVIDER, CONSUMER"
    And P has the agent "a" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    And P holds the credentials
      | credential | status    | agent |
      | c1         | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    And the Catalogue reports 0 active resource descriptions for P
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P with reason "Participant asked to leave, case GA-2026-114."
    Then the answer is 201
    And the answer matches the Offboarding schema
    And result is "COMPLETED"
    And participant.id is the id of P
    And participant.status is "OFFBOARDED"
    And the check "ACTIVE_CONTRACTS" has outcome "PASSED" without activeCount
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "PASSED" without activeCount
    And the counts are revokedCredentials 3, failedRevocations 0, disabledAccounts 1 and failedAccounts 0
    And disabledUserIds holds the Tier 1 users "U1" of P
    And notification is one of "QUEUED, SENT"
    And reason is "Participant asked to leave, case GA-2026-114."

  @AC_OFFB-1_AC2 @E113 @E116 @E124
  Scenario: after a COMPLETED attempt the Identity Provider shows the participant OFFBOARDED and its credentials REVOKED
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | VALID     | a     |
      | c3         | SUSPENDED | a     |
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    When P is read at the Identity Provider
    Then the read answers 200 with status "OFFBOARDED"
    And every credential of P that was VALID or SUSPENDED shows REVOKED at the Identity Provider

  @AC_OFFB-1_AC3 @D130 @D149 @D103 @E102
  Scenario: the mark, the suspensions, the revocations and the final status come in the specified order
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
    And PUT status OFFBOARDING for P came before any credential change
    And PATCH "SUSPENDED" was sent only for the credentials "a, c2" of P
    And every PATCH SUSPENDED for P came before the first PATCH REVOKED
    And a PATCH "REVOKED" was sent for the credentials "a, c2, c3" of P
    And PUT status OFFBOARDED for P came after every revocation and every account update
    And the VALID list of P was read before the SUSPENDED list
    And every credential list of P was read with pageSize 100
    And each PATCH for P carries the reason of its attempt

  @AC_OFFB-1_AC5
  Scenario: only VALID and SUSPENDED credentials are revoked; EXPIRED and REVOKED ones keep their status
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status  | agent |
      | a          | VALID   | a     |
      | old1       | EXPIRED | a     |
      | old2       | REVOKED | a     |
    When I off-board P
    Then the answer is 201
    And PATCH "REVOKED" was sent only for the credentials "a" of P
    And the credentials "old1, old2" of P keep their status
    And revokedCredentials is 1

  @AC_OFFB-1_AC6
  Scenario: a participant that never held a credential is offboarded without any revocation
    Given participant P is ACTIVE
    And P has no agent and no credential
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And revokedCredentials is 0
    And no PATCH "REVOKED" was sent for P
    And participant.status is "OFFBOARDED"
    And the Identity Provider shows P with status "OFFBOARDED"

  @AC_OFFB-1_AC7 @D150 @E101 @API-44
  Scenario: each neighbour call carries the token the specs give it
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And the credential calls for P carry a token exchanged from mine
    And the calls to the Contract Managers of P carry no Authorization header
    And the Users and Roles calls for P carry the service token with scope "user:disable" and my user id in X-Simpl-Operator-Id
    And the Onboarding read for P carries a service token with scope "tier1Users:read"
    And the status changes for P carry a service token with scope "participant:offboard"

  @AC_OFFB-1_AC8 @D137
  Scenario: the Location header is the path of the attempt and reading it gives the same attempt
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Location header is the path of the attempt
    When I read the attempt from the Location header
    Then the answer is 200
    And the attempt read has the same id, participant, result, checks and revokedCredentials
