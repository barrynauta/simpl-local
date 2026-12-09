@OFFB-10
Feature: OFFB-10 The recorded Tier 1 accounts of the participant are disabled

  Background:
    Given I am "operator1"

  @AC_OFFB-10_AC1 @D105
  Scenario: the recorded accounts are disabled with the service token; an unrecorded account of the same organisation stays enabled
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And Users and Roles also holds the enabled account "U3" with organisation "ACME Corp" that Onboarding did not record for P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And the Onboarding read for P carries a service token with scope "tier1Users:read"
    And getUserById was called for the Tier 1 user "U1" of P
    And getUserById was called for the Tier 1 user "U2" of P
    And updateUserById was called for the Tier 1 users "U1, U2" of P
    And the update of the Tier 1 user "U1" of P is the user as read with enabled false
    And the Users and Roles calls for P carry the service token with scope "user:disable" and my user id in X-Simpl-Operator-Id
    And the Tier 1 user "U1" of P is disabled at Users and Roles
    And the Tier 1 user "U2" of P is disabled at Users and Roles
    And the Tier 1 user "U3" of P is enabled at Users and Roles
    And the counts are revokedCredentials 1, failedRevocations 0, disabledAccounts 2 and failedAccounts 0
    And disabledUserIds holds the Tier 1 users "U1, U2" of P

  @AC_OFFB-10_AC2
  Scenario: every account is disabled before P is set to OFFBOARDED
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    When I off-board P
    Then the answer is 201
    And every account update for P came before PUT status OFFBOARDED

  @AC_OFFB-10_AC3 @AC_OFFB-10_AC4
  Scenario: one failed account update interrupts the attempt and a repeat disables the rest
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And updateUserById fails with 503 for the Tier 1 user "U2" of P
    When I off-board P
    Then the answer is 201
    And updateUserById was called for the Tier 1 users "U1, U2" of P
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the counts are revokedCredentials 1, failedRevocations 0, disabledAccounts 1 and failedAccounts 1
    And disabledUserIds holds the Tier 1 users "U1" of P
    And PUT status "OFFBOARDED" was not sent for P
    And no EmailNotification for P is published within 5 seconds
    Given Users and Roles now accepts the update of "U2" of P
    When I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And disabledUserIds holds the Tier 1 users "U2" of P
    And participant.status is "OFFBOARDED"
    And the Tier 1 user "U2" of P is disabled at Users and Roles

  @AC_OFFB-10_AC5 @D133
  Scenario: Onboarding cannot give the recorded ids: INTERRUPTED and no account update
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    And Onboarding answers 503 to the read of the recorded user ids of P
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And no updateUserById call was made for P
    And the counts are revokedCredentials 1, failedRevocations 0, disabledAccounts 0 and failedAccounts 0

  @AC_OFFB-10_AC6
  Scenario: no recorded account: no Users and Roles call and the attempt completes
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded no Tier 1 user for P
    When I off-board P
    Then the answer is 201
    And no Users and Roles call was made for P
    And result is "COMPLETED"
    And disabledUserIds is empty
    And the counts are revokedCredentials 1, failedRevocations 0, disabledAccounts 0 and failedAccounts 0

  @AC_OFFB-10_AC7
  Scenario: accounts are never matched by organisation name
    Given P is an ACTIVE consumer whose checks pass
    And Users and Roles also holds the enabled account "U3" with organisation "ACME Corp" that Onboarding did not record for P
    And Users and Roles also holds the enabled account "U4" with organisation "acme corp" that Onboarding did not record for P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And no searchUsers call was made
    And the Tier 1 user "U3" of P is enabled at Users and Roles
    And the Tier 1 user "U4" of P is enabled at Users and Roles

  @AC_OFFB-10_AC8
  Scenario: an already disabled account is read, not updated and not listed
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And the Tier 1 user "U2" of P is already disabled
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And getUserById was called for the Tier 1 user "U2" of P
    And updateUserById was not called for the Tier 1 user "U2" of P
    And disabledUserIds holds the Tier 1 users "U1" of P
    And the Tier 1 user "U2" of P is disabled at Users and Roles

  @AC_OFFB-10_AC9
  Scenario: the accounts are disabled, not deleted
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the answer is 201
    And no DELETE was sent to Users and Roles for P
    And the Tier 1 user "U1" of P is disabled at Users and Roles

  @AC_OFFB-10_AC10
  Scenario: a recorded id that Users and Roles no longer knows counts as done
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U5" for P
    And Users and Roles no longer knows the Tier 1 user "U5" of P
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And disabledUserIds holds the Tier 1 users "U1" of P
    And the counts are revokedCredentials 1, failedRevocations 0, disabledAccounts 1 and failedAccounts 0

  @AC_OFFB-10_AC11
  Scenario: the account keeps its roles, names and e-mail
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the answer is 201
    And the Tier 1 user "U1" of P still has the roles R1 and R2 and the same names and e-mail
    And the Tier 1 user "U1" of P is disabled at Users and Roles
