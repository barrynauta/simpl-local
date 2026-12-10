@ui @D102 @D129
Feature: OFFB-20 The participant list shows the status of each participant

  @AC_OFFB-20_AC1 @AC_OFFB-20_AC3 @D111
  Scenario Outline: <user> sees the status of every participant, also the offboarded ones
    Given in the UI I am logged in as "<user>"
    And in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I open the participant list
    Then in the UI every row shows its status Active, Offboarding or Offboarded

    Examples:
      | user      |
      | operator1 |
      | notary1   |

  @AC_OFFB-20_AC2
  Scenario Outline: <user> sees the status on the detail page
    Given in the UI I am logged in as "<user>"
    And in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I open the detail page of an Offboarding participant
    Then in the UI the page shows the status Offboarding

    Examples:
      | user      |
      | operator1 |
      | notary1   |

  @AC_OFFB-20_AC4 @AC_OFFB-20_AC6 @AC_OFFB-20_AC7
  Scenario: filtering on status and clearing the filter
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I filter the list on "Offboarded"
    Then in the UI only participants with status "Offboarded" are shown
    When in the UI I clear the filter
    Then in the UI participants of every status are shown
    When in the UI I filter the list on "Active, Offboarding"
    Then in the UI only participants with status "Active, Offboarding" are shown

  @AC_OFFB-20_AC5
  Scenario: Offboarding comes with the repeat action for IATTR_M only
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the OFFBOARDING participant P
    When in the UI I open the participant list
    Then in the UI the row of P offers repeat off-boarding and not Off-board
    Given in the UI I am logged in as "notary1"
    When in the UI I open the participant list
    Then in the UI the row of P shows status Offboarding without the repeat action

  @AC_OFFB-20_AC8
  Scenario: credential actions of an Offboarding participant
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the OFFBOARDING participant P
    When in the UI I open the participant list
    Then in the UI the row of P has Revoke enabled and Suspend and the padlock disabled
    And in the UI the disabled actions show the unfinished off-boarding reason on hover and on keyboard focus
    When in the UI I open the detail page of P from the list
    Then in the UI the page has Revoke enabled and Suspend, Re-activate and Renew disabled
    And in the UI the disabled actions show the unfinished off-boarding reason on hover and on keyboard focus

  @AC_OFFB-20_AC9
  Scenario: credential actions of an Offboarded participant
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the OFFBOARDED participant P
    When in the UI I open the participant list
    Then in the UI the row of P has Revoke, Suspend and the padlock disabled
    And in the UI the disabled actions show the offboarded reason on hover and on keyboard focus
    When in the UI I open the detail page of P from the list
    Then in the UI the page has Revoke, Suspend, Re-activate and Renew disabled
    And in the UI the disabled actions show the offboarded reason on hover and on keyboard focus

  @AC_OFFB-20_AC10
  Scenario: filter and page are kept in the page address
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds 25 Offboarding and Offboarded participants
    When in the UI I filter the list on "Offboarding, Offboarded"
    And in the UI I go to the next page
    Then in the UI the pager shows "Page 2 of 3" with Previous and Next
    When in the UI I open a participant's detail page and go back
    Then in the UI the filtered second page is read again and shown
    When in the UI I reload the page
    Then in the UI the filtered second page is read again and shown
    When in the UI I open the off-boarding dialog of an Offboarding participant on this page and close it
    # Cancel closes D1 without any call (SCREENS D1.1, OFFB-18 AC5): the filtered second page stays, nothing is read
    Then in the UI the pager shows "Page 2 of 3" with Previous and Next
    When in the UI I change the filter to "Offboarded"
    Then in the UI the list shows its first page

  @AC_OFFB-20_AC11 @negative
  Scenario: an unknown status in the page address is dropped with a note
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I open the participant list with "statuses=SUSPENDED&statuses=OFFBOARDED" in the address
    Then in the UI the list is read with the status OFFBOARDED only
    And in the UI a note says that an unknown status was ignored
