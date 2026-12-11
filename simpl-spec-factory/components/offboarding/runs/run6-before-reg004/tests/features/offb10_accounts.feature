Feature: OFFB-10 The Tier 1 accounts of the participant on the governance authority agent are disabled

  Background:
    Given I am "operator1"

  @AC_OFFB-10_AC1 @OFFB-10 @AD-21 @A27
  Scenario: the recorded accounts are disabled, an unrecorded account with the same organisation is not
    Given P is an ACTIVE consumer whose checks pass
    And P has the organization "ACME Corp"
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And Users and Roles also holds an enabled account "U3" with the organisation of P that Onboarding did not record
    When I off-board P
    Then the read of the recorded user ids of P carries a service token with the scope "tier1Users:read"
    And the user "U1" of P was read and then written back with enabled false and every other member as read
    And the user "U2" of P was read and then written back with enabled false and every other member as read
    And the account calls for P carry a service token with the scope "user:disable" and the header X-Simpl-Operator-Id of "operator1"
    And the account "U1" of P is now disabled in Users and Roles
    And the account "U2" of P is now disabled in Users and Roles
    And the account "U3" of P is now enabled in Users and Roles
    And result is "COMPLETED"
    And disabledAccounts is 2
    And disabledUserIds are "U1, U2"
    And failedAccounts is 0

  @AC_OFFB-10_AC2 @OFFB-10 @D130
  Scenario: every recorded account is disabled before P is set to OFFBOARDED
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    When I off-board P
    Then every PUT to Users and Roles for P came before PUT status "OFFBOARDED" for P

  @AC_OFFB-10_AC3 @OFFB-10 @negative
  Scenario: one account fails: both are tried, the attempt is INTERRUPTED and no e-mail is written
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And updateUserById fails with 503 for user "U2" of P
    When I off-board P
    Then a PUT was sent for the account "U1" of P
    And a PUT was sent for the account "U2" of P
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And disabledAccounts is 1
    And disabledUserIds are "U1"
    And failedAccounts is 1
    And no PUT status "OFFBOARDED" was sent for P
    And no EmailNotification for P is published within 15 seconds

  @AC_OFFB-10_AC4 @OFFB-10
  Scenario: the repeat disables the account that failed and completes
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And updateUserById fails with 503 for user "U2" of P
    When I off-board P
    Then result is "INTERRUPTED"
    Given updateUserById now works for user "U2" of P
    When I off-board P again
    Then the account "U2" of P is now disabled in Users and Roles
    And result is "COMPLETED"
    And disabledUserIds are "U2"
    And participant.status is "OFFBOARDED"

  @AC_OFFB-10_AC5 @OFFB-10 @negative
  Scenario: Onboarding answers 503 to the read of the recorded ids: INTERRUPTED, no account touched
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding answers 503 to the read of the recorded user ids of P
    When I off-board P
    Then result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And no Users and Roles call was made for P
    And disabledAccounts is 0

  @AC_OFFB-10_AC6 @OFFB-10
  Scenario: no recorded user id: Users and Roles is not called and the attempt completes
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded no Tier 1 user id for P
    When I off-board P
    Then no Users and Roles call was made for P
    And result is "COMPLETED"
    And disabledAccounts is 0
    And disabledUserIds is empty

  @AC_OFFB-10_AC7 @OFFB-10 @negative @AD-21
  Scenario: accounts are never matched by organisation name, also in another letter case
    Given P is an ACTIVE consumer whose checks pass
    And P has the organization "ACME Corp"
    And Users and Roles also holds an enabled account "U3" with the organisation of P that Onboarding did not record
    And Users and Roles also holds an enabled account "U4" with the organisation of P in other letter case that Onboarding did not record
    When I off-board P
    Then result is "COMPLETED"
    And the account "U3" of P is now enabled in Users and Roles
    And the account "U4" of P is now enabled in Users and Roles
    And no searchUsers call was made for the organisation of P

  @AC_OFFB-10_AC8 @OFFB-10
  Scenario: an account that is already disabled is read, not written, and not listed
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    And the account "U1" of P is already disabled
    When I off-board P
    Then the account "U1" of P was read
    And no PUT was sent for the account "U1" of P
    And the account "U1" of P is now disabled in Users and Roles
    And disabledUserIds is empty
    And result is "COMPLETED"

  @AC_OFFB-10_AC9 @OFFB-10 @OB-R15
  Scenario: after completion the accounts still exist, disabled
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    When I off-board P
    Then result is "COMPLETED"
    And the account "U1" of P is now disabled in Users and Roles
    And the account "U2" of P is now disabled in Users and Roles

  @AC_OFFB-10_AC10 @OFFB-10 @negative
  Scenario: a recorded user that Users and Roles no longer knows counts as done
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U5" for P
    And Users and Roles does not know the recorded user "U5" of P
    When I off-board P
    Then result is "COMPLETED"
    And disabledUserIds is empty
    And failedAccounts is 0

  @AC_OFFB-10_AC11 @OFFB-10
  Scenario: disabling keeps the roles and the personal data of the account
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the user "U1" of P was read and then written back with enabled false and every other member as read
    And the account "U1" of P is now disabled in Users and Roles
