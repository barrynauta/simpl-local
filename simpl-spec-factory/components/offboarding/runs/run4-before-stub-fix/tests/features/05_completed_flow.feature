Feature: Off-boarding a participant whose checks pass (OFFB-1, OFFB-10/AC2)

  @AC_OFFB-1_AC1 @AC_OFFB-1_AC2 @AC_OFFB-10_AC1 @AC_OFFB-11_AC1
  Scenario: Provider and consumer with three credentials and one Tier 1 account are off-boarded
    Given a participant P that passes every check
    And P holds the credentials "VALID,VALID,SUSPENDED"
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    And I am authenticated as "operator1"
    When I off-board P with reason "Participant asked to leave, case GA-2026-114."
    Then the response status is 201
    And the attempt has result COMPLETED
    And the attempt participant is P with status OFFBOARDED
    And the attempt check ACTIVE_CONTRACTS has outcome PASSED
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the attempt member "revokedCredentials" is 3
    And the attempt member "failedRevocations" is 0
    And the attempt member "disabledAccounts" is 1
    And the attempt member "failedAccounts" is 0
    And the attempt disabled the Tier 1 users "1" of P
    And the attempt member "notification" is one of "QUEUED,SENT"
    And the attempt reason is "Participant asked to leave, case GA-2026-114."
    And the attempt was requested by "operator1"
    And the participant P has status OFFBOARDED in the Identity Provider
    And every credential of P that was VALID or SUSPENDED is REVOKED in the Identity Provider
    And Tier 1 user 1 of P is disabled in Users and Roles

  @AC_OFFB-1_AC3 @D130 @D133
  Scenario: Order of the calls to the Identity Provider
    Given a consumer P that passes its check
    And P holds the credentials "VALID,VALID,SUSPENDED"
    When I off-board P
    Then the attempt has result COMPLETED
    And the status OFFBOARDING of P is set before any credential change
    And every suspension of P comes before the first revocation
    And the status OFFBOARDED of P is set after every revocation
    And the Identity Provider received suspensions of 2 distinct credentials of P
    And the Identity Provider received revocations of 3 distinct credentials of P
    And the credential lists of P were read for VALID and then SUSPENDED with page size 100
    And every credential change of P carries a reason naming the attempt
    And the Identity Provider calls about P contain, in this order
      | call                |
      | put_status:OFFBOARDING |
      | patch:SUSPENDED     |
      | patch:REVOKED       |
      | put_status:OFFBOARDED  |

  @AC_OFFB-1_AC5
  Scenario: Only VALID and SUSPENDED credentials are revoked
    Given a consumer P that passes its check
    And P holds the credentials "VALID,EXPIRED,REVOKED"
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt member "revokedCredentials" is 1
    And the Identity Provider received revocations of 1 distinct credentials of P
    And the Identity Provider received no revocation or suspension of an expired or revoked credential of P

  @AC_OFFB-1_AC6 @A18
  Scenario: A participant that never held a credential is off-boarded without a revocation
    Given a participant P with roles "CONSUMER"
    And P has never held a credential
    When I off-board P
    Then the response status is 201
    And the attempt has result COMPLETED
    And the attempt member "revokedCredentials" is 0
    And the Identity Provider received revocations of 0 distinct credentials of P
    And the participant P has status OFFBOARDED in the Identity Provider

  @AC_OFFB-1_AC7 @A12 @A27 @AD-11 @AD-21
  Scenario: Every neighbour call carries the token its decision names
    Given a consumer P that passes its check
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    And I am authenticated as "operator1"
    When I off-board P
    Then the attempt has result COMPLETED
    And the credential calls about P carry a token exchanged for "operator1" with audience "identity-provider"
    And the status changes of P carry a service token with scope "participant:offboard" and not the operator token
    And the call to agent "a" of P asks for the path "/contract/v1/activeContractSummary" and carries no Authorization header
    And the updates of Tier 1 users of P carry the operator id of "operator1" in the header X-Simpl-Operator-Id and a service token with scope "user:disable"
    And Onboarding was read for P with a service token with scope "tier1Users:read"

  @AC_OFFB-1_AC7 @AC_OFFB-3_AC1 @AD-11
  Scenario: An operator without role T1UAR_M can off-board
    Given a consumer P that passes its check
    And I am authenticated as "operator2"
    When I off-board P
    Then the response status is 201
    And the attempt has result COMPLETED
    And the attempt was requested by "operator2"

  @AC_OFFB-9_AC10 @M3 @slow
  Scenario: 150 VALID credentials are read in pages of 100, suspended and revoked
    Given a consumer P that passes its check
    And P holds 150 VALID credentials
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt member "revokedCredentials" is 150
    And the Identity Provider received suspensions of 150 distinct credentials of P
    And the Identity Provider received revocations of 150 distinct credentials of P
    And the credential list of P for VALID was read 2 times
    And every suspension of P comes before the first revocation
