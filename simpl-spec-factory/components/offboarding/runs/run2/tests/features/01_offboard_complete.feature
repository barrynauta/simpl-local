Feature: Off-board a participant whose checks all pass (OFFB-1)
  A GA operator with role IATTR_M off-boards an ACTIVE participant. The service marks it OFFBOARDING,
  suspends and revokes its credentials, disables its Tier 1 accounts, sets OFFBOARDED and answers 201.

  @AC_OFFB-1_AC1 @AC_OFFB-1_AC8 @D103 @D114 @D115 @E113 @OWASP-02
  Scenario: A provider and consumer with all checks passing is off-boarded
    Given a provider and consumer participant P that can be off-boarded
    And P holds 1 VALID credentials
    And P holds 1 SUSPENDED credentials
    And Onboarding has recorded 1 Tier 1 user ids
    When operator1 off-boards P with the reason "Participant asked to leave, case GA-2026-114."
    Then the answer is a recorded attempt with result COMPLETED
    And the recorded attempt has participant status OFFBOARDED
    And the check ACTIVE_CONTRACTS has outcome PASSED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the attempt has field revokedCredentials equal to 3
    And the attempt has field failedRevocations equal to 0
    And the attempt has field disabledAccounts equal to 1
    And the attempt has field disabledUserIds equal to ["{U1}"]
    And the attempt has field failedAccounts equal to 0
    And the attempt has notification QUEUED or SENT
    And the attempt reason is "Participant asked to leave, case GA-2026-114."
    And the Location header points to the recorded attempt

  @AC_OFFB-1_AC8 @D103
  Scenario: The Location header leads to the same attempt
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    When operator1 reads the attempt through the Location header
    Then reading the Location header answers 200 with the same id, participant, result, checks and revokedCredentials

  @AC_OFFB-1_AC2 @D103 @E113
  Scenario: After a completed attempt the participant is OFFBOARDED and every credential was revoked
    Given a consumer participant P that can be off-boarded
    And P holds 1 VALID credentials
    And P holds 1 SUSPENDED credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the Identity Provider stub shows P as OFFBOARDED
    And every credential that was VALID or SUSPENDED is shown as REVOKED by the stub

  @AC_OFFB-1_AC3 @D103
  Scenario: The order of the changes is mark, suspend, revoke, disable accounts, OFFBOARDED
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P holds 2 VALID credentials
    And P holds 1 SUSPENDED credentials
    And Onboarding has recorded 1 Tier 1 user ids
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the status changes of P were, in order: OFFBOARDING, OFFBOARDED
    And the first status change of P came before every credential change and the last after all of them
    And every VALID credential was suspended before the first revocation
    And exactly 2 suspensions were sent
    And exactly 3 revocations were sent
    And the credential lists were read for VALID and then SUSPENDED with pageSize 100
    And each suspension and revocation carries the reason with the attempt id
    And the start of the attempt was written before the first status change

  @AC_OFFB-1_AC5 @D103
  Scenario: Only the VALID credential is revoked, EXPIRED and REVOKED ones are left alone
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P holds 1 VALID credentials
    And P holds 1 EXPIRED credentials
    And P holds 1 REVOKED credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has field revokedCredentials equal to 1
    And exactly 1 revocations were sent
    And the credentials with status EXPIRED or REVOKED keep their status

  @AC_OFFB-1_AC6 @AC_OFFB-5_AC6 @D103
  Scenario: A participant that never held a credential is off-boarded with both checks NOT_APPLICABLE
    Given participant P is ACTIVE with roles PROVIDER and CONSUMER
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the recorded attempt has participant status OFFBOARDED
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the attempt has field revokedCredentials equal to 0
    And no revocation was sent

  @AC_OFFB-1_AC7 @D103 @E101 @OWASP-08
  Scenario: Each outgoing call carries the token its purpose needs
    Given a consumer participant P that can be off-boarded
    And P holds 2 VALID credentials
    And Onboarding has recorded 1 Tier 1 user ids
    When usermgr1 off-boards P
    Then the answer is a problem of type accessDenied with status 403
    When operator3 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the credential calls carry a token exchanged from the token of operator3
    And the agent calls carry no Authorization header
    And the account calls carry the own token with scope user:disable and the user id of operator3 in X-Simpl-Operator-Id
    And the read of the recorded Tier 1 user ids carries a service token with scope tier1Users:read
    And the status changes carry a service token with scope participant:offboard and not the token of operator3
    And the read of P carries a service token with scope participant:read
