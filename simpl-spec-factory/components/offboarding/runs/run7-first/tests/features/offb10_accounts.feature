Feature: OFFB-10 The recorded Tier 1 accounts are disabled

  Background:
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass

  @AC_OFFB-10_AC1 @AC_OFFB-10_AC9 @AC_OFFB-10_AC11 @D105
  Scenario: exactly the recorded accounts are read and written back disabled
    Given Onboarding has recorded the Tier 1 users "U1, U2" for P
    And Users and Roles also holds the enabled account "U3" with organisation "ACME Corp" that Onboarding did not record for P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And disabledAccounts is 2
    And disabledUserIds is "U1, U2" of P
    And failedAccounts is 0
    And the read of the Tier 1 users of P carries a service token with scope "tier1Users:read"
    And the Tier 1 accounts "U1, U2" of P were read and written back with enabled false
    And the account calls of P carry a service token with scope "user:disable" and the operator id of "operator1"
    And no update was sent for the Tier 1 account "U3" of P
    And no user search and no delete was sent to Users and Roles

  @AC_OFFB-10_AC2
  Scenario: every account is disabled before OFFBOARDED is set
    Given Onboarding has recorded the Tier 1 users "U1, U2" for P
    When I off-board P
    Then result is "COMPLETED"
    And the calls for P came in the order mark, suspensions, revocations, accounts, offboarded

  @AC_OFFB-10_AC3 @AC_OFFB-10_AC4 @AC_OFFB-12_AC3
  Scenario: one account cannot be disabled: INTERRUPTED, and the repeat disables only that one
    Given Onboarding has recorded the Tier 1 users "U1, U2" for P
    And Users and Roles answers 503 to the update of the Tier 1 account "U2" of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And disabledAccounts is 1
    And disabledUserIds is "U1" of P
    And failedAccounts is 1
    And an update was sent for the Tier 1 accounts "U1, U2" of P
    And the update of the Tier 1 account "U2" of P was tried 3 times
    And PUT status OFFBOARDED was not sent for P
    And no EmailNotification for P is published within 5 seconds
    Given Users and Roles now accepts every update for P
    When I off-board P again
    Then result is "COMPLETED"
    And disabledUserIds is "U2" of P
    And participant.status is "OFFBOARDED"

  @AC_OFFB-10_AC5 @D105 @D133 @negative
  Scenario Outline: the recorded ids cannot be read (<code>): INTERRUPTED, no account touched
    Given Onboarding has recorded the Tier 1 users "U1" for P
    And Onboarding answers <code> to the read of the Tier 1 users of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And disabledAccounts is 0
    And no update was sent for the Tier 1 account "U1" of P
    And the Onboarding read of the Tier 1 users of P was tried <tries> times

    Examples:
      | code | tries |
      | 503  | 3     |
      | 404  | 1     |

  @AC_OFFB-10_AC6 @D105
  Scenario: no recorded account: Users and Roles is not called and the attempt completes
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And disabledAccounts is 0
    And disabledUserIds is empty
    And Users and Roles was not called for P

  @AC_OFFB-10_AC7
  Scenario: accounts are never matched by organisation name
    Given P has the organization "ACME Corp"
    And Users and Roles also holds the enabled account "U3" with organisation "ACME Corp" that Onboarding did not record for P
    And Users and Roles also holds the enabled account "U4" with organisation "acme corp" that Onboarding did not record for P
    When I off-board P
    Then result is "COMPLETED"
    And no update was sent for the Tier 1 accounts "U3, U4" of P
    And no user search and no delete was sent to Users and Roles

  @AC_OFFB-10_AC8
  Scenario: an account already disabled is read, not written and not listed
    Given Onboarding has recorded the Tier 1 users "U1, U2" for P
    And the Tier 1 account "U2" of P is already disabled
    When I off-board P
    Then result is "COMPLETED"
    And disabledUserIds is "U1" of P
    And disabledAccounts is 1
    And failedAccounts is 0
    And the Tier 1 account "U2" of P was read
    And no update was sent for the Tier 1 account "U2" of P

  @AC_OFFB-10_AC10
  Scenario: an id Users and Roles no longer knows counts as done
    Given Onboarding has recorded the Tier 1 users "U1, U5" for P
    And Users and Roles no longer knows the Tier 1 account "U5" of P
    When I off-board P
    Then result is "COMPLETED"
    And disabledUserIds is "U1" of P
    And failedAccounts is 0
    And disabledAccounts is 1
