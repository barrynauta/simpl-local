Feature: UI of the participant list, the detail page and the off-boarding dialogs
  # Gherkin only. Step 60 adds the browser steps (every UI step starts with "in the UI").

  @ui @AC_OFFB-18_AC1 @OFFB-18 @D111 @E109
  Scenario: the list offers Off-board for an Active participant
    Given in the UI I am logged in as "operator1" and an ACTIVE participant P with isAuthority false exists
    When in the UI I view the participant list
    Then in the UI the row of P shows the Off-board action next to Revoke and Suspend
    And in the UI the list has the columns Organisation, Participant id, Created on, Status and Actions

  @ui @AC_OFFB-18_AC2 @OFFB-18 @D111
  Scenario: the detail page offers Off-board
    Given in the UI I am logged in as "operator1" and an ACTIVE participant P with isAuthority false exists
    When in the UI I open the detail page of P
    Then in the UI the page shows the Off-board action next to Revoke and Suspend

  @ui @AC_OFFB-18_AC3 @AC_OFFB-18_AC4 @AC_OFFB-18_AC5 @OFFB-18
  Scenario: the confirmation dialog, cancel and confirm
    Given in the UI I am logged in as "operator1" and view an ACTIVE participant P whose checks pass
    When in the UI I choose Off-board for P
    Then in the UI the confirmation dialog for P is shown and the Offboarding service got no call
    When in the UI I cancel the dialog
    Then in the UI the Offboarding service got no call and P is shown with status "Active"
    When in the UI I choose Off-board for P and confirm with reason "Participant asked to leave the data space, case GA-2026-114."
    Then in the UI one off-boarding call for P with that reason is sent and the result is shown

  @ui @AC_OFFB-18_AC6 @AC_OFFB-20_AC5 @OFFB-18 @D116
  Scenario Outline: the Off-board action is not offered
    Given in the UI I am logged in as "<user>" and participant P is <participant>
    When in the UI I view the list and the detail page of P
    Then in the UI no Off-board action is offered for P

    Examples:
      | user      | participant                  |
      | operator1 | OFFBOARDED                   |
      | operator1 | the governance authority     |
      | operator1 | without a member isAuthority |
      | notary1   | ACTIVE                       |

  @ui @AC_OFFB-20_AC5 @OFFB-20 @D111
  Scenario: a NOTARY sees no credential actions
    Given in the UI I am logged in as "notary1" and an ACTIVE participant P with isAuthority false exists
    When in the UI I view the list and the detail page of P
    Then in the UI no Revoke, Suspend, Re-activate or Renew action is offered for P

  @ui @AC_OFFB-18_AC7 @AC_OFFB-20_AC5 @OFFB-18
  Scenario: an Offboarding participant offers the repeat
    Given in the UI I am logged in as "operator1" and participant P is OFFBOARDING
    When in the UI I view the participant list
    Then in the UI the row of P shows status "Offboarding" with "Repeat off-boarding" and no Off-board action
    When in the UI "notary1" views the participant list
    Then in the UI the row of P shows status "Offboarding" without the repeat action

  @ui @AC_OFFB-18_AC8 @AC_OFFB-18_AC10 @AC_OFFB-18_AC11 @OFFB-18 @D129
  Scenario: while the off-boarding runs
    Given in the UI I am logged in as "operator1" and confirm the off-boarding of a P whose answer takes some seconds
    Then in the UI the running state is shown with focus on the dialog
    And in the UI Tab and Shift+Tab keep the focus inside the open dialog
    And in the UI Escape, a click outside, an in-app link and Back leave the dialog open, the link and Back asking first
    And in the UI a reload asks the browser to confirm
    And in the UI after the result the focus is on its heading, and after Close on P's organisation link or the list heading

  @ui @AC_OFFB-18_AC9 @OFFB-18
  Scenario: the reason rules in the confirmation dialog
    Given in the UI I am logged in as "operator1" with the confirmation dialog of P open
    When in the UI the reason is empty, shorter than 20 characters or only spaces
    Then in the UI the confirm button is disabled, no call is made and leaving the field shows the linked error text
    And in the UI the repeat confirmation shows an empty reason field

  @ui @AC_OFFB-19_AC1 @AC_OFFB-19_AC12 @OFFB-19
  Scenario: the completed result
    Given in the UI I confirm the off-boarding of P and the answer is COMPLETED with notification NO_ADDRESS
    Then in the UI the completed text, the revoked and disabled counts and the inform-another-way text are shown
    And in the UI P is shown with status "Offboarded"

  @ui @AC_OFFB-19_AC2 @AC_OFFB-19_AC3 @AC_OFFB-19_AC4 @AC_OFFB-19_AC7 @AC_OFFB-19_AC18 @OFFB-19
  Scenario Outline: the stopped result
    Given in the UI I confirm the off-boarding of P and the answer is STOPPED with <checks>
    Then in the UI the stopped text and each check with its outcome are shown
    And in the UI the what-next text is <text>
    And in the UI P is shown with status "Active"

    Examples:
      | checks                                      | text                         |
      | contracts FAILED 2                          | inform the participant       |
      | contracts FAILED 2 and descriptions FAILED 1 | inform the participant      |
      | contracts NOT_POSSIBLE, not applicable rest | wait and try again           |
      | contracts FAILED 2 and descriptions NOT_POSSIBLE | both texts              |

  @ui @AC_OFFB-19_AC5 @AC_OFFB-19_AC6 @OFFB-19
  Scenario: the interrupted result and the repeat
    Given in the UI I confirm the off-boarding of P and the answer is INTERRUPTED
    Then in the UI the interrupted text, status "Offboarding" and the repeat action are shown
    When in the UI I choose Repeat off-boarding
    Then in the UI the repeat confirmation is shown and no call is made before I confirm
    When in the UI I confirm the repeat
    Then in the UI the result of the new attempt is shown

  @ui @AC_OFFB-19_AC8 @AC_OFFB-19_AC9 @AC_OFFB-19_AC10 @AC_OFFB-19_AC16 @OFFB-19 @E113 @negative
  Scenario Outline: error answers
    Given in the UI I confirm the off-boarding of P and the answer is <answer>
    Then in the UI the error text "<key>" is shown
    And in the UI P is shown with its status as read again and no call is repeated by itself

    Examples:
      | answer                                    | key                                  |
      | 409 invalidState, P then reads OFFBOARDED  | offb.error.invalidState.offboarded   |
      | 409 invalidState, P then reads isAuthority | offb.error.invalidState.authority    |
      | 409 invalidState, P then reads ACTIVE      | offb.error.invalidState              |
      | 409 resourceInUse                          | offb.error.resourceInUse             |
      | 403 accessDenied                           | offb.error.accessDenied              |
      | 500 internalError                          | offb.error.internalError             |
      | 503 dependencyUnavailable                  | offb.error.dependencyUnavailable     |

  @ui @AC_OFFB-19_AC10 @OFFB-19 @E113 @negative
  Scenario Outline: participant not found: the error, and P leaves the list
    Given in the UI I started the off-boarding of P from the <page> and the answer is 404 resourceNotFound
    Then in the UI the error text "offb.error.resourceNotFound" is shown without a status line and no call is repeated by itself
    When in the UI I close the dialog
    Then in the UI the participant list is shown, P is not in it and the focus is on the list heading

    Examples:
      | page             |
      | participant list |
      | detail page of P |

  @ui @AC_OFFB-19_AC10 @AC_OFFB-19_AC17 @OFFB-19 @E113 @negative
  Scenario: an error with P read again as Offboarding offers the repeat
    Given in the UI I confirm the off-boarding of P and the answer is 503 dependencyUnavailable, P reads OFFBOARDING
    Then in the UI the error text "offb.error.dependencyUnavailable" is shown
    And in the UI P is shown with status "Offboarding" and "Repeat off-boarding" is offered
    When in the UI I choose Repeat off-boarding
    Then in the UI the repeat confirmation is shown and no call is made before I confirm

  @ui @AC_OFFB-19_AC11 @OFFB-19
  Scenario: the list shows the current status after an attempt
    Given in the UI an off-boarding of P has ended
    When in the UI I return to the participant list
    Then in the UI P is shown with the status read from the Identity Provider

  @ui @AC_OFFB-19_AC13 @AC_OFFB-19_AC14 @AC_OFFB-19_AC15 @OFFB-19 @D116 @D129 @negative
  Scenario Outline: ended session, unknown answers and no answer
    Given in the UI I confirm the off-boarding of P and <answer>
    Then in the UI the error text "<key>" is shown and no call is repeated by itself
    And in the UI P is shown with its status as read again from the Identity Provider

    Examples:
      | answer                                  | key                                  |
      | the answer is 400 invalidInput          | offb.error.invalidInput              |
      | the answer is 406 notAcceptable         | offb.error.notAcceptable             |
      | the answer is 400 with another type     | offb.error.unknown                   |
      | the answer is 418 without a problem body | offb.error.unknown                  |
      | no answer arrives within 75 seconds     | offb.error.noAnswer                  |

  @ui @AC_OFFB-19_AC13 @OFFB-19 @D129 @negative
  Scenario: the session has ended
    Given in the UI I confirm the off-boarding of P and the answer is 401 authenticationRequired
    Then in the UI the error text "offb.error.authenticationRequired" is shown without a status line and no call is repeated by itself
    When in the UI I close the dialog
    Then in the UI the Keycloak login page is shown

  @ui @AC_OFFB-20_AC1 @AC_OFFB-20_AC2 @AC_OFFB-20_AC3 @OFFB-20
  Scenario Outline: the status is shown to every reader
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI "<user>" views the list and a detail page
    Then in the UI every participant shows its status, the Offboarded ones included

    Examples:
      | user      |
      | operator1 |
      | notary1   |

  @ui @AC_OFFB-20_AC4 @AC_OFFB-20_AC6 @AC_OFFB-20_AC7 @OFFB-20
  Scenario: filtering on status
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I filter on status "Offboarded"
    Then in the UI only Offboarded participants are shown
    When in the UI I filter on "Active" and "Offboarding" together
    Then in the UI no Offboarded participant is shown
    And in the UI participants with status "Active" and with status "Offboarding" are shown
    When in the UI I clear the filter
    Then in the UI participants of every status are shown again

  @ui @AC_OFFB-20_AC8 @AC_OFFB-20_AC9 @OFFB-20 @D129
  Scenario Outline: the credential actions follow the status
    Given in the UI I am logged in as "operator1" and participant P is <status>
    When in the UI I view P in the list and on the detail page
    Then in the UI <actions>
    And in the UI each disabled action shows its reason on hover and on keyboard focus

    Examples:
      | status      | actions                                                  |
      | OFFBOARDING | Revoke is enabled and Suspend, Re-activate and Renew are disabled |
      | OFFBOARDED  | Revoke, Suspend, Re-activate and Renew are disabled      |

  @ui @AC_OFFB-20_AC10 @AC_OFFB-20_AC11 @OFFB-20 @D129
  Scenario: the filter and page live in the page address
    Given in the UI the list filtered on Offboarding and Offboarded shows its second page
    When in the UI I open a detail page and go back, or close the dialog, or reload
    Then in the UI the same filter and page are read again and the pager shows "Page 2 of" the number of pages
    When in the UI I change the filter
    Then in the UI the first page is shown
    When in the UI I open the list with statuses=SUSPENDED in the address
    Then in the UI the unknown status is dropped and a note says so

  @ui @AC_OFFB-27_AC1 @AC_OFFB-27_AC2 @OFFB-27
  Scenario: requesting a forced off-boarding from a stopped result
    Given in the UI I confirm the off-boarding of P and the answer is STOPPED with contracts NOT_POSSIBLE and no check FAILED
    Then in the UI "Request forced off-boarding" is offered, and not when a check FAILED
    When in the UI I open the request dialog
    Then in the UI the dialog names the checks, the second operator rule and the reason rule, and Send stays disabled until the reason is valid
    When in the UI I send the request
    Then in the UI one createForcedOffboardingRequest call is sent and the waiting-until text is shown

  @ui @AC_OFFB-27_AC3 @AC_OFFB-27_AC4 @AC_OFFB-27_AC6 @OFFB-27 @D129
  Scenario: a second operator reviews and confirms
    Given in the UI a forced request of P asked by "operator1" is pending and I am "operator2"
    When in the UI I open the detail page of P
    Then in the UI the status field says a forced off-boarding waits and Review replaces Off-board
    When in the UI I open the review dialog
    Then in the UI it shows requester, time, reason, expiry and the checks that could not be performed
    When in the UI I confirm the forced off-boarding
    Then in the UI one confirmation call is sent and the forced result with both operators is shown
    And in the UI the forced result shows the reason, each check with its outcome, the revoked credential and disabled account counts and the e-mail state
    And in the UI P is shown with status "Offboarded"

  @ui @AC_OFFB-27_AC4 @OFFB-27 @D129
  Scenario Outline: the second operator cancels or closes the review
    Given in the UI a forced request of P asked by "operator1" is pending and I am "operator2"
    When in the UI I open the review dialog
    And in the UI I choose "<action>"
    Then in the UI <calls>

    Examples:
      | action         | calls                                                  |
      | Cancel request | exactly one cancellation call is sent                  |
      | Close          | no confirmation and no cancellation call is sent       |

  @ui @AC_OFFB-27_AC5 @OFFB-27
  Scenario: the requester cannot confirm
    Given in the UI a forced request of P asked by "operator1" is pending and I am "operator1"
    When in the UI I open the review dialog
    Then in the UI it says another operator must confirm, has no confirm button, and allows cancel and close

  @ui @AC_OFFB-27_AC7 @OFFB-27 @negative
  Scenario Outline: conflicts on confirm or cancel
    Given in the UI I <action> a forced request of P and the answer is 409 <type>
    Then in the UI the error text "<key>" is shown
    And in the UI P is shown with its status as read again and no call is repeated by itself

    Examples:
      | action  | type          | key                                      |
      | confirm | sameOperator  | offb.error.sameOperator                  |
      | confirm | invalidState  | offb.error.invalidState.forcedNotPending |
      | cancel  | invalidState  | offb.error.invalidState.forcedNotPending |
      | confirm | resourceInUse | offb.error.resourceInUse.forced          |

  # one axe check per main page; SC1 is regression_003 (added by step 60)
  @ui @a11y @NFR-10 @D129 @E109
  Scenario: the participant detail SC2 has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1" and an ACTIVE participant P with isAuthority false exists
    When in the UI I open the detail page of P
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  @ui @a11y @NFR-10 @D129
  Scenario: the confirmation dialog D1 has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1" with the confirmation dialog of P open
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation
