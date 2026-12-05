@ui
Feature: OFFB-20 and OFFB-27 Participant list status and the forced off-boarding dialogs
  Browser steps are added in step 60.

  @AC_OFFB-20_AC3 @E109
  Scenario: An OFFBOARDED participant stays in the list without a filter
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status OFFBOARDED and isAuthority false
    When in the UI I open the participant list
    Then in the UI P is shown with status "Offboarded"

  @AC_OFFB-20_AC1 @D111 @E109
  Scenario Outline: The list shows a status column for every participant
    Given in the UI I am logged in as "<user>"
    And the Identity Provider lists participants with status ACTIVE, OFFBOARDING and OFFBOARDED
    When in the UI I open the participant list
    Then in the UI every row shows its status as Active, Offboarding or Offboarded

    Examples:
      | user      |
      | operator1 |
      | notary1   |

  @AC_OFFB-20_AC2 @E109
  Scenario Outline: The detail page shows the status
    Given in the UI I am logged in as "<user>"
    And the Identity Provider lists participant P with status OFFBOARDED and isAuthority false
    When in the UI I open the detail page of P
    Then in the UI P is shown with status "Offboarded"

    Examples:
      | user      |
      | operator1 |
      | notary1   |

  @AC_OFFB-20_AC4 @E109
  Scenario: Filtering on Offboarded shows only offboarded participants
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participants with status ACTIVE, OFFBOARDING and OFFBOARDED
    When in the UI I open the participant list
    And in the UI I filter the list on "Offboarded"
    Then in the UI only participants with status "Offboarded" are shown

  @AC_OFFB-20_AC5 @E109
  Scenario: OFFBOARDING is not shown as final; IATTR_M sees the repeat action, NOTARY does not
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status OFFBOARDING and isAuthority false
    When in the UI I open the participant list
    Then in the UI the row of P offers the repeat off-boarding action and not the Off-board action
    And in the UI the status of P is not shown as final
    Given in the UI I am logged in as "notary1"
    When in the UI I open the participant list
    Then in the UI P is shown with status "Offboarding"
    And in the UI the status of P is not shown as final
    And in the UI the row of P offers neither the repeat off-boarding action nor the Off-board action

  @AC_OFFB-20_AC6 @E109
  Scenario: Clearing the filter shows every status again
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participants with status ACTIVE, OFFBOARDING and OFFBOARDED
    When in the UI I open the participant list
    And in the UI I filter the list on "Offboarded"
    And in the UI I clear the filter
    Then in the UI participants of every status are shown

  @AC_OFFB-20_AC7 @E109
  Scenario: Filtering on Active and Offboarding together
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participants with status ACTIVE, OFFBOARDING and OFFBOARDED
    When in the UI I open the participant list
    And in the UI I filter the list on "Active, Offboarding"
    Then in the UI only participants with status "Active, Offboarding" are shown

  @AC_OFFB-20_AC8 @E109 @D111
  Scenario: For OFFBOARDING, Revoke is available and the other credential actions are disabled with a reason
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status OFFBOARDING and isAuthority false
    When in the UI I open the participant list
    Then in the UI the row of P offers Revoke and shows the Suspend and Re-activate control disabled with the reason "not finished"
    And in the UI the reason "not finished" can be read on hover and on keyboard focus
    When in the UI I open the detail page of P
    Then in the UI the detail page offers Revoke and shows Suspend, Re-activate and Renew disabled with the reason "not finished"

  @AC_OFFB-20_AC9 @E109 @D111
  Scenario: For OFFBOARDED, every credential action is disabled with a reason
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status OFFBOARDED and isAuthority false
    When in the UI I open the participant list
    Then in the UI the row of P shows Revoke and the Suspend and Re-activate control disabled with the reason "offboarded"
    And in the UI the reason "offboarded" can be read on hover and on keyboard focus
    When in the UI I open the detail page of P
    Then in the UI the detail page shows Revoke, Suspend, Re-activate and Renew disabled with the reason "offboarded"

  @AC_OFFB-20_AC10 @E109
  Scenario Outline: The filter and page survive a visit to the detail page, a dialog and a reload
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participants with status ACTIVE, OFFBOARDING and OFFBOARDED
    When in the UI I open the participant list filtered on "Offboarding, Offboarded" at page 2
    And in the UI I <action>
    Then in the UI the list is read again with the statuses "OFFBOARDING, OFFBOARDED" on page 2
    When in the UI I filter the list on "Active"
    Then in the UI the list shows its first page

    Examples:
      | action                              |
      | open a detail page and go back      |
      | open a dialog from the list and close it |
      | reload the page                     |

  @AC_OFFB-20_AC11 @E109 @negative
  Scenario: An unknown status in the page address is dropped with a note
    Given in the UI I am logged in as "operator1"
    When in the UI I open the participant list from the address with "statuses=SUSPENDED"
    Then in the UI the list is read with the known statuses only
    And in the UI I see a note that a status in the page address was not known

  @AC_OFFB-27_AC1 @E109
  Scenario Outline: A STOPPED result with NOT_POSSIBLE and no FAILED check offers Request forced off-boarding
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "STOPPED" and outcomes "<outcomes>"
    When in the UI I give a valid reason and confirm
    Then in the UI the action Request forced off-boarding is <offered> next to Close

    Examples:
      | outcomes                     | offered     |
      | NOT_POSSIBLE, NOT_APPLICABLE | offered     |
      | FAILED, NOT_POSSIBLE         | not offered |

  @AC_OFFB-27_AC2 @E109
  Scenario: The request dialog shows the checks, the four-eyes rule and a mandatory reason; Send request calls once
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI I choose Request forced off-boarding for P
    Then in the UI the request dialog shows the checks that could not be performed and the reason rule
    And in the UI Send request stays disabled until the reason is valid
    When in the UI I give a valid reason and send the request
    Then in the UI one createForcedOffboardingRequest for P was sent
    And in the UI I see that the request waits for a second operator, until its expiry

  @AC_OFFB-27_AC2 @E109
  Scenario: Cancel in the request dialog closes it without a call
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI I choose Request forced off-boarding for P
    And in the UI I cancel the dialog
    Then in the UI no call to the Offboarding service has been made

  @AC_OFFB-27_AC3 @E109
  Scenario: A PENDING request shows on the detail page; Review forced off-boarding replaces Off-board
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    When in the UI I open the detail page of P
    Then in the UI the status field shows that a forced off-boarding waits for confirmation
    And in the UI the detail page offers Review forced off-boarding and not the Off-board action
    When in the UI I open the participant list
    Then in the UI the row of P shows no marker for the pending forced request

  @AC_OFFB-27_AC4 @E109
  Scenario: The second operator reviews and confirms
    Given in the UI I am logged in as "operator2"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    When in the UI I choose Review forced off-boarding for P
    Then in the UI the review dialog shows the requester, the time, the reason, the expiry and the checks
    When in the UI I confirm the forced off-boarding
    Then in the UI one confirmForcedOffboardingRequest for P was sent
    And in the UI I see that the off-boarding of P is running until the answer arrives

  @AC_OFFB-27_AC4 @E109
  Scenario Outline: In the review dialog, Cancel request and Close behave as named
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    When in the UI I choose Review forced off-boarding for P
    And in the UI I choose "<button>" in the review dialog
    Then in the UI the calls sent are "<calls>"

    Examples:
      | button         | calls                                    |
      | Cancel request | one cancelForcedOffboardingRequest for P |
      | Close          | none                                     |

  @AC_OFFB-27_AC5 @E109
  Scenario: The requester's review dialog has no confirm button
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    When in the UI I choose Review forced off-boarding for P
    Then in the UI the review dialog says that another operator must confirm and has no confirm button
    And in the UI I can cancel my request or close the dialog

  @AC_OFFB-27_AC6 @E109
  Scenario: A FORCED result shows the forced text, the reason, requester, confirmer, checks, counts and e-mail state
    Given in the UI I am logged in as "operator2"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    And the confirmation for P answers 201 with result "FORCED"
    When in the UI I choose Review forced off-boarding for P
    And in the UI I confirm the forced off-boarding
    Then in the UI I see the forced result with reason, requester, confirmer, checks, counts and e-mail state
    And in the UI P is shown with status "Offboarded"

  @AC_OFFB-27_AC7 @E109 @negative
  Scenario Outline: 409 answers to a confirmation or cancellation show their text and are not resent
    Given in the UI I am logged in as "operator2"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    And the confirmation for P answers problem 409 "<type>"
    When in the UI I choose Review forced off-boarding for P
    And in the UI I confirm the forced off-boarding
    Then in the UI I see the error text for "<type>"
    And in the UI P is shown with its status as read again from the Identity Provider
    And in the UI the call was not sent again

    Examples:
      | type          |
      | sameOperator  |
      | invalidState  |
      | resourceInUse |

  @AC_OFFB-27_AC7 @E109 @negative
  Scenario: A 409 answer to a cancellation shows its text and is not resent
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    And the cancellation for P answers problem 409 "invalidState"
    When in the UI I choose Review forced off-boarding for P
    And in the UI I choose "Cancel request" in the review dialog
    Then in the UI I see the error text for "invalidState"
    And in the UI the call was not sent again
