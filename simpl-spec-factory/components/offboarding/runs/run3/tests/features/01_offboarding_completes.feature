Feature: Off-board a participant whose checks all pass (OFFB-1)
  A GA operator off-boards an ACTIVE participant: Offboarding mark, suspension, revocation, accounts, OFFBOARDED.

  @AC_OFFB-1_AC1 @D103 @D119 @C30
  Scenario: A participant whose applicable checks pass is off-boarded
    Given I am "operator1"
    And participant "P" exists with status "ACTIVE"
    And participant "P" has roles "PROVIDER,CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And agent "A1" reports 0 agreements and 0 negotiations
    And the Catalogue reports 0 active resource descriptions for "P"
    And participant "P" holds credentials "VALID,VALID,SUSPENDED"
    And Onboarding has recorded 1 Tier 1 accounts for "P"
    When I off-board "P" with the reason "Participant asked to leave, case GA-2026-114."
    Then the answer status is 201
    And the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt has "participant.id" = "{P}"
    And the attempt check "ACTIVE_CONTRACTS" is "PASSED"
    And the attempt check "ACTIVE_CONTRACTS" has no activeCount
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" has no activeCount
    And the attempt counts are 3 revoked, 0 failed revocations, 1 disabled accounts and 0 failed accounts
    And the attempt lists the disabled accounts 1 of "P"
    And the attempt notification is "QUEUED" or "SENT"
    And the attempt reason is "Participant asked to leave, case GA-2026-114."
    And the attempt was requested by "operator1"

  @AC_OFFB-1_AC2 @D103 @E113 @E116
  Scenario: After a completed off-boarding the participant is OFFBOARDED and its credentials are REVOKED
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" holds credentials "SUSPENDED,VALID"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And the Identity Provider shows "P" with status "OFFBOARDED"
    And the Identity Provider shows credential 2 of "P" with status "REVOKED"
    And the Identity Provider shows credential 3 of "P" with status "REVOKED"
    And the Identity Provider shows credential 1 of "P" with status "REVOKED"

  @AC_OFFB-1_AC3 @D103 @AD-23
  Scenario: Mark, suspension, revocation and OFFBOARDED come in the decided order
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And agent "A1" reports 0 agreements and 0 negotiations
    And participant "P" holds credentials "VALID,VALID,SUSPENDED"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And the status changes and credential changes of "P" are in order
      | step                   |
      | PUT OFFBOARDING        |
      | PATCH SUSPENDED x2     |
      | PATCH REVOKED x3       |
      | PUT OFFBOARDED         |
    And the credential lists of "P" were read for the statuses "VALID,SUSPENDED" with pageSize 100
    And the VALID list of "P" was read before the SUSPENDED list
    And every credential change of "P" carries the reason of the attempt

  @AC_OFFB-1_AC5 @D103 @D116
  Scenario: Only VALID and SUSPENDED credentials are revoked
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" holds credentials "EXPIRED,REVOKED"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And credential 2 of "P" was not changed
    And credential 3 of "P" was not changed
    And the attempt counts are 1 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts

  @AC_OFFB-1_AC6 @AC_OFFB-5_AC6 @AC_OFFB-6_AC7 @D103
  Scenario: A participant that never held a credential is off-boarded without any revocation
    Given participant "P" exists with status "ACTIVE"
    When I off-board "P"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt has "revokedCredentials" = 0
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_APPLICABLE"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
    And the credential lists of "P" were read for the statuses "VALID,SUSPENDED,REVOKED,EXPIRED"
    And the Catalogue was called 0 times for "P"
    And the Identity Provider shows "P" with status "OFFBOARDED"

  @AC_OFFB-1_AC7 @AC_OFFB-5_AC8 @D103 @A12 @A27 @OWASP-02
  Scenario: Each neighbour call carries the token the decisions name
    Given I am "operator1"
    And participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 1 Tier 1 accounts for "P"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And the credential calls of "P" carry a token exchanged from "operator1"
    And agent "A1" was called without an Authorization header
    And account 1 of "P" was read and updated once with enabled false by "operator1"
    And Onboarding was asked for the accounts of "P" with a service token with the scope "tier1Users:read"
    And the status calls of "P" carry a service token with the scope "participant:offboard" and not the token of "operator1"
    And the read of "P" carries a service token with the scope "participant:read"

  @AC_OFFB-1_AC8 @AC_OFFB-8_AC6
  Scenario: The Location header leads to the recorded attempt
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the answer status is 201
    And the Location header points to the attempt
    When I read the attempt at the Location header
    Then the answer is the same attempt as the one answered before
