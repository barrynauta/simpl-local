Feature: OFFB-10 The recorded Tier 1 accounts are disabled

  Background:
    Given I am "operator1"

  @AC_OFFB-10_AC1 @AC_OFFB-10_AC2 @AC_OFFB-10_AC9 @AC_OFFB-10_AC11 @D105 @OFFB-10
  Scenario: exactly the recorded accounts are read, written back with enabled false, before OFFBOARDED
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And user "U1" of P has the roles "R1, R2"
    When I off-board P
    Then result is "COMPLETED"
    And disabledAccounts is 2
    And disabledUserIds is the users "U1, U2" of P
    And failedAccounts is 0
    And the users "U1, U2" of P were each read and then written back unchanged except enabled false
    And every account update of P came before the status OFFBOARDED
    And no DELETE was sent for P

  @AC_OFFB-10_AC3 @AC_OFFB-10_AC4 @OFFB-10
  Scenario: one account update fails: INTERRUPTED, and the repeat disables the rest
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And the update of user "U2" of P fails with 503
    When I off-board P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And disabledAccounts is 1
    And disabledUserIds is the users "U1" of P
    And failedAccounts is 1
    And user "U1" of P got an update
    And user "U2" of P got an update
    And the status of P was never set to "OFFBOARDED"
    And no EmailNotification for P is published within 3 seconds
    Given the update of user "U2" of P works again
    When I off-board P
    Then result is "COMPLETED"
    And disabledUserIds is the users "U2" of P
    And participant.status is "OFFBOARDED"

  @AC_OFFB-10_AC5 @D105 @negative @OFFB-10
  Scenario Outline: Onboarding cannot be read: INTERRUPTED and no account update
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding answers <answer> for P
    When I off-board P
    Then result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And disabledAccounts is 0
    And no Users and Roles call was made for P
    And the status of P was never set to "OFFBOARDED"

    Examples:
      | answer              |
      | 503                 |
      | 404                 |
      | 200 without userIds |

  @AC_OFFB-10_AC6 @D105 @OFFB-10
  Scenario: no recorded account: no call to Users and Roles
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded no Tier 1 user for P
    When I off-board P
    Then result is "COMPLETED"
    And disabledAccounts is 0
    And disabledUserIds is empty
    And no Users and Roles call was made for P

  @AC_OFFB-10_AC7 @OFFB-10
  Scenario: accounts are never matched by organisation name
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then result is "COMPLETED"
    And no searchUsers call was made in this scenario

  @AC_OFFB-10_AC8 @OFFB-10
  Scenario: an already disabled account gets no update and is not listed
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And user "U2" of P is already disabled
    When I off-board P
    Then result is "COMPLETED"
    And disabledUserIds is the users "U1" of P
    And user "U2" of P got no update

  @AC_OFFB-10_AC10 @OFFB-10
  Scenario: an account that Users and Roles no longer knows counts as done
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U5" for P
    And user "U5" of P is unknown to Users and Roles
    When I off-board P
    Then result is "COMPLETED"
    And disabledUserIds is the users "U1" of P
    And failedAccounts is 0
