Feature: OFFB-1 Governance Authority off-boards a participant whose checks all pass
  The GA operator off-boards an Active participant whose applicable checks pass. The Offboarding service marks it
  Offboarding, suspends and revokes its Valid and Suspended credentials, disables its recorded Tier 1 accounts, sets
  it Offboarded and answers 201 COMPLETED. The neighbours are stubs; their state is checked through the calls the
  service sent (D103). OFFB-1/AC4 (the gateway's OCSP refusal) is retired by D102.

  Background:
    Given I am "operator1"
    And the circuit breaker for "agent-a.example" is closed

  @AC_OFFB-1_AC1 @D103 @E101 @E102 @E103 @D104 @D105
  Scenario: A provider and consumer whose checks pass is offboarded with result COMPLETED
    Given participant P is an ACTIVE provider and consumer whose checks pass
    And participant P has applicantEmail "legal-{RID}@acme.example"
    And participant P holds credentials
      | status    | count |
      | VALID     | 2     |
      | SUSPENDED | 1     |
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    When I invoke offboardParticipant for P with reason "Participant asked to leave, case GA-2026-114."
    Then I receive a 201 answer with an Offboarding body
    And the attempt result is COMPLETED
    And participant.id is P
    And participant.status is OFFBOARDED
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount
    And the answer member "revokedCredentials" is 3
    And the answer member "failedRevocations" is 0
    And the answer member "disabledAccounts" is 1
    And the answer member "disabledUserIds" is ["U1"]
    And the answer member "failedAccounts" is 0
    And the answer member "notification" is "QUEUED"
    And reason is "Participant asked to leave, case GA-2026-114."

  @AC_OFFB-1_AC2 @D103 @E102
  Scenario: After a COMPLETED attempt the participant was set to OFFBOARDED and every Valid or Suspended credential revoked
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds credentials
      | status    | count |
      | VALID     | 2     |
      | SUSPENDED | 1     |
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the Identity Provider received the status change OFFBOARDED for P
    And only the VALID and SUSPENDED credentials of P were revoked

  @AC_OFFB-1_AC3 @D103 @E102 @E103
  Scenario: The order of the changes: Offboarding mark, suspension, revocation, then Offboarded, with the decided reasons
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds credentials
      | status    | count |
      | VALID     | 2     |
      | SUSPENDED | 1     |
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the status change OFFBOARDING for P came before the first change of a credential
    And every VALID credential of P was set to SUSPENDED before the first revocation
    And 2 credentials of P were set to SUSPENDED
    And 3 credentials of P were set to REVOKED
    And the status change OFFBOARDED for P came after every revocation and every account update
    And the credentials of P were listed with status VALID and then SUSPENDED, pageSize 100
    And each change of a credential of P carries the reason of the attempt

  @AC_OFFB-1_AC5 @D103 @E102
  Scenario: Expired and revoked credentials are left as they are
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds credentials
      | status  | count |
      | VALID   | 1     |
      | EXPIRED | 1     |
      | REVOKED | 1     |
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And credential 1 of P was set to REVOKED
    And credential 2 of P was not set to REVOKED
    And credential 3 of P was not set to REVOKED
    And credential 2 of P was not set to SUSPENDED
    And credential 3 of P was not set to SUSPENDED
    And the answer member "revokedCredentials" is 1

  @AC_OFFB-1_AC6 @D103 @E102
  Scenario: A participant that never held a credential is offboarded without revocations
    Given participant P exists with status ACTIVE
    And participant P holds no credential in any status
    When I invoke offboardParticipant for P
    Then I receive a 201 answer with an Offboarding body
    And the attempt result is COMPLETED
    And the answer member "revokedCredentials" is 0
    And no credential of P was changed
    And participant.status is OFFBOARDED
    And the Identity Provider received the status change OFFBOARDED for P

  @AC_OFFB-1_AC7 @D103 @E101 @E102 @E103
  Scenario: Each outbound call carries the token the decisions give it
    Given I am "operator1"
    And participant P is an ACTIVE provider and consumer whose checks pass
    And participant P holds 1 VALID credentials
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the calls that list, suspend and revoke the credentials of P carry a token exchanged from the token of "operator1"
    And the calls to "agent-a.example" carry no Authorization header
    And the account update calls for P carry a service token with scope "user:disable"
    And the Tier 1 account read calls for P carry a service token with scope "tier1Users:read"
    And the status change calls for P carry a service token with scope "participant:offboard"

  @AC_OFFB-1_AC8 @D103
  Scenario: The Location header points at the recorded attempt, which reads back the same
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Location header is /v1/participants/{participantId}/offboardings/{offboardingId} for P and the id in the body
    When I remember the last attempt as "A"
    And I read the Location header of the last answer and GET it
    Then the answer equals attempt "A" in id, participant, result, checks and revokedCredentials
