Feature: REG-001 Timestamps: an answer carries the same instant a later read returns

  Regression scenarios: kept in every suite from now on. Source: Off-boarding run 5 suite (verbatim), see ../REGRESSIONS.md.
  Background:
    Given I am "operator1"

  # from run 5 offb11_attempt_record.feature
  @regression @REG-001 @AC_OFFB-11_AC12 @OFFB-11
  Scenario: a read gives the same values later, also after a later attempt
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then the answer is 201
    And I note the answer as "A1"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When I off-board P again
    Then the answer is 201
    When I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification

  # from run 5 offb26_forced_confirm.feature
  @regression @REG-001 @D156 @OFFB-26
  Scenario: the confirmation answer equals the attempt as read
    Given participant P is ACTIVE
    And Onboarding has recorded the Tier 1 users "U1" for P
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And I note the answer as "F"
    When I read the attempt "F" of P
    Then the answer is 200
    And the attempt read equals "F" in every member except notification

  # from run 5 offb09_interrupted.feature
  @regression @REG-001 @AC_OFFB-9_AC2 @AC_OFFB-9_AC7 @E124 @OFFB-9
  Scenario: the repeat after an interruption skips the checks, revokes what is left and completes
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
      | c3         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    And the Identity Provider answers 503 to the revocation of credential "c3" of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And I note the answer as "A1"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And "operator2" off-boards P
    Then the answer is 201
    And result is "COMPLETED"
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
