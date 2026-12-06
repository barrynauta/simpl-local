Feature: User interface scenarios (OFFB-18, OFFB-19, OFFB-20, OFFB-27)
  Browser scenarios (Playwright). The steps start with [ui]; features/steps/ui_steps.py runs them. Run with ./run.sh ui.

  @ui @AC_OFFB-18_AC1 @D111 @E109
  Scenario: OFFB-18 AC1: I see the Off-board action for it next to Revoke and Suspend
    Given [ui] I am logged in as operator1 and view the participant list
    When [ui] a participant is ACTIVE and not the authority
    Then [ui] I see the Off-board action for it next to Revoke and Suspend

  @ui @AC_OFFB-18_AC2 @D111
  Scenario: OFFB-18 AC2: I see the Off-board action next to Revoke and Suspend
    Given [ui] I am logged in as operator1
    When [ui] I open the detail page of an ACTIVE participant
    Then [ui] I see the Off-board action next to Revoke and Suspend

  @ui @AC_OFFB-18_AC3 @E109
  Scenario: OFFB-18 AC3: I see the confirmation dialog and no call to the Offboarding service has been ma
    Given [ui] I am logged in as operator1 and view an ACTIVE participant P
    When [ui] I choose the Off-board action
    Then [ui] I see the confirmation dialog and no call to the Offboarding service has been made

  @ui @AC_OFFB-18_AC4 @E109
  Scenario: OFFB-18 AC4: the UI sends one POST to the offboardings of P with that reason and shows the re
    Given [ui] the confirmation dialog for P is shown
    When [ui] I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm
    Then [ui] the UI sends one POST to the offboardings of P with that reason and shows the result

  @ui @AC_OFFB-18_AC5 @E109
  Scenario: OFFB-18 AC5: no call is made and P keeps its status
    Given [ui] the confirmation dialog for P is shown
    When [ui] I cancel it
    Then [ui] no call is made and P keeps its status

  @ui @AC_OFFB-18_AC6 @E109 @D116
  Scenario: OFFB-18 AC6: the Off-board action is not offered
    Given [ui] I view the list or the detail page
    When [ui] the participant is OFFBOARDED, is the authority, has no isAuthority, or I have no IATTR_M
    Then [ui] the Off-board action is not offered

  @ui @AC_OFFB-18_AC7 @E109
  Scenario: OFFB-18 AC7: the repeat off-boarding action is offered instead of Off-board
    Given [ui] I am logged in as operator1
    When [ui] I view a participant with status OFFBOARDING
    Then [ui] the repeat off-boarding action is offered instead of Off-board

  @ui @AC_OFFB-18_AC8 @E109
  Scenario: OFFB-18 AC8: I see that the off-boarding is running for at most 75 seconds
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer has not arrived yet
    Then [ui] I see that the off-boarding is running for at most 75 seconds

  @ui @AC_OFFB-18_AC9 @D116 @E109
  Scenario: OFFB-18 AC9: the confirm button is disabled, no call is made and the field error is linked fo
    Given [ui] a confirmation dialog is shown
    When [ui] the reason is empty, shorter than 20 characters or only spaces
    Then [ui] the confirm button is disabled, no call is made and the field error is linked for screen readers

  @ui @AC_OFFB-18_AC10 @E109
  Scenario: OFFB-18 AC10: the dialog stays open, leaving asks first, and reload asks first
    Given [ui] the off-boarding of P is running
    When [ui] I press Escape, click outside, follow a link or use Back
    Then [ui] the dialog stays open, leaving asks first, and reload asks first

  @ui @AC_OFFB-18_AC11 @D116 @E109
  Scenario: OFFB-18 AC11: focus is on the dialog, then on its heading, then on the organisation link or li
    Given [ui] I use only the keyboard to confirm the off-boarding of P
    When [ui] the dialog moves to running, then result, then closed
    Then [ui] focus is on the dialog, then on its heading, then on the organisation link or list heading

  @ui @AC_OFFB-19_AC1 @E109
  Scenario: OFFB-19 AC1: I see the completed text and P with status Offboarded
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 201 COMPLETED
    Then [ui] I see the completed text and P with status Offboarded

  @ui @AC_OFFB-19_AC2 @E109
  Scenario: OFFB-19 AC2: I see the stopped text, the failed check with 2 active items and P with status A
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 201 STOPPED with ACTIVE_CONTRACTS FAILED and activeCount 2
    Then [ui] I see the stopped text, the failed check with 2 active items and P with status Active

  @ui @AC_OFFB-19_AC3 @E109
  Scenario: OFFB-19 AC3: I see that the check could not be performed, distinct from a failed check
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 201 STOPPED with a NOT_POSSIBLE check
    Then [ui] I see that the check could not be performed, distinct from a failed check

  @ui @AC_OFFB-19_AC4 @E109
  Scenario: OFFB-19 AC4: I see both failed checks with their counts
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 201 STOPPED with both checks FAILED
    Then [ui] I see both failed checks with their counts

  @ui @AC_OFFB-19_AC5 @E109 @slow
  Scenario: OFFB-19 AC5: I see the interrupted text, P with status Offboarding and the repeat action
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 201 INTERRUPTED
    Then [ui] I see the interrupted text, P with status Offboarding and the repeat action

  @ui @AC_OFFB-19_AC6 @E109
  Scenario: OFFB-19 AC6: I see the confirmation first, then the result of the new attempt
    Given [ui] P is shown as Offboarding with the repeat action
    When [ui] I choose repeat off-boarding
    Then [ui] I see the confirmation first, then the result of the new attempt

  @ui @AC_OFFB-19_AC7 @E109
  Scenario: OFFB-19 AC7: that check is not shown as failed or as not possible
    Given [ui] the answer has a NOT_APPLICABLE check
    When [ui] I see the result
    Then [ui] that check is not shown as failed or as not possible

  @ui @AC_OFFB-19_AC8 @E109
  Scenario: OFFB-19 AC8: I see that the off-boarding is not allowed and P with its status read again
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 409 invalidState
    Then [ui] I see that the off-boarding is not allowed and P with its status read again

  @ui @AC_OFFB-19_AC9 @E109
  Scenario: OFFB-19 AC9: I see that another off-boarding is running and the UI does not call again
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 409 resourceInUse
    Then [ui] I see that another off-boarding is running and the UI does not call again

  @ui @AC_OFFB-19_AC10 @E109
  Scenario: OFFB-19 AC10: I see the matching error text and the status read again
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 403, 404, 500 or 503
    Then [ui] I see the matching error text and the status read again

  @ui @AC_OFFB-19_AC11 @E109
  Scenario: OFFB-19 AC11: P is shown with the status read from the Identity Provider
    Given [ui] an attempt for P has ended
    When [ui] I return to the list
    Then [ui] P is shown with the status read from the Identity Provider

  @ui @AC_OFFB-19_AC12 @E109
  Scenario: OFFB-19 AC12: I see that no e-mail was sent and the counts of revoked credentials and disabled
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is COMPLETED with notification NO_ADDRESS
    Then [ui] I see that no e-mail was sent and the counts of revoked credentials and disabled accounts

  @ui @AC_OFFB-19_AC13 @E109
  Scenario: OFFB-19 AC13: I see that my session has ended and closing leads to the login
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 401
    Then [ui] I see that my session has ended and closing leads to the login

  @ui @AC_OFFB-19_AC14 @D116 @E109
  Scenario: OFFB-19 AC14: I see the invalid-input text only for invalidInput, the unexpected-answer text o
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 400, 406 or unknown
    Then [ui] I see the invalid-input text only for invalidInput, the unexpected-answer text otherwise

  @ui @AC_OFFB-19_AC15 @E109 @slow
  Scenario: OFFB-19 AC15: I see that no answer was received and the status read again
    Given [ui] I confirmed the off-boarding of P
    When [ui] no answer arrives within 75 seconds
    Then [ui] I see that no answer was received and the status read again

  @ui @AC_OFFB-19_AC16 @E109
  Scenario: OFFB-19 AC16: the text depends on what is read again, never on the problem detail
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 409 invalidState
    Then [ui] the text depends on what is read again, never on the problem detail

  @ui @AC_OFFB-19_AC17 @E109
  Scenario: OFFB-19 AC17: the error state offers the repeat off-boarding
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is an error and P reads OFFBOARDING
    Then [ui] the error state offers the repeat off-boarding

  @ui @AC_OFFB-19_AC18 @E109
  Scenario: OFFB-19 AC18: I see the texts that match the outcomes
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is 201 STOPPED with FAILED and NOT_POSSIBLE checks
    Then [ui] I see the texts that match the outcomes

  @ui @AC_OFFB-20_AC1 @D111 @D116
  Scenario: OFFB-20 AC1: I see a status column for every participant
    Given [ui] I am logged in with a role that may read the list
    When [ui] I view the participant list
    Then [ui] I see a status column for every participant

  @ui @AC_OFFB-20_AC2 @D116
  Scenario: OFFB-20 AC2: I see its status
    Given [ui] I am logged in with a role that may read the list
    When [ui] I open a detail page
    Then [ui] I see its status

  @ui @AC_OFFB-20_AC3 @D111
  Scenario: OFFB-20 AC3: P is listed with status Offboarded
    Given [ui] P is OFFBOARDED
    When [ui] I view the list without a filter
    Then [ui] P is listed with status Offboarded

  @ui @AC_OFFB-20_AC4 @E109
  Scenario: OFFB-20 AC4: only Offboarded participants are shown
    Given [ui] the list holds all three statuses
    When [ui] I filter on Offboarded
    Then [ui] only Offboarded participants are shown

  @ui @AC_OFFB-20_AC5 @D116
  Scenario: OFFB-20 AC5: both see Offboarding, only operator1 sees the repeat action
    Given [ui] P has status OFFBOARDING
    When [ui] I view the list as operator1 and as notary1
    Then [ui] both see Offboarding, only operator1 sees the repeat action

  @ui @AC_OFFB-20_AC6 @E109
  Scenario: OFFB-20 AC6: participants of every status are shown
    Given [ui] the list is filtered on Offboarded
    When [ui] I clear the filter
    Then [ui] participants of every status are shown

  @ui @AC_OFFB-20_AC7 @E109
  Scenario: OFFB-20 AC7: both are shown and no Offboarded one
    Given [ui] the list holds all three statuses
    When [ui] I filter on Active and Offboarding
    Then [ui] both are shown and no Offboarded one

  @ui @AC_OFFB-20_AC8 @D116
  Scenario: OFFB-20 AC8: Revoke is available and Suspend, Re-activate and Renew are disabled with a reaso
    Given [ui] P has status OFFBOARDING
    When [ui] I view it as operator1
    Then [ui] Revoke is available and Suspend, Re-activate and Renew are disabled with a reason

  @ui @AC_OFFB-20_AC9 @D116
  Scenario: OFFB-20 AC9: Revoke, Suspend, Re-activate and Renew are disabled with a reason
    Given [ui] P has status OFFBOARDED
    When [ui] I view it as operator1
    Then [ui] Revoke, Suspend, Re-activate and Renew are disabled with a reason

  @ui @AC_OFFB-20_AC10 @D116 @E109
  Scenario: OFFB-20 AC10: the same filter and page are shown from the page address with the pager
    Given [ui] the list is filtered on Offboarding and Offboarded on page 2
    When [ui] I open a detail page and go back, or reload
    Then [ui] the same filter and page are shown from the page address with the pager

  @ui @AC_OFFB-20_AC11 @D116
  Scenario: OFFB-20 AC11: the unknown status is dropped and a note says so
    Given [ui] I open the list with an unknown status in the page address
    When [ui] the list loads
    Then [ui] the unknown status is dropped and a note says so

  @ui @AC_OFFB-27_AC1 @E109
  Scenario: OFFB-27 AC1: the action Request forced off-boarding is offered, and not when a check FAILED
    Given [ui] I confirmed the off-boarding of P
    When [ui] the answer is STOPPED with a NOT_POSSIBLE check and no FAILED check
    Then [ui] the action Request forced off-boarding is offered, and not when a check FAILED

  @ui @AC_OFFB-27_AC2 @E109
  Scenario: OFFB-27 AC2: it shows the checks, the second-operator rule and a reason field of 20 to 2000 c
    Given [ui] I chose Request forced off-boarding for P
    When [ui] the request dialog opens
    Then [ui] it shows the checks, the second-operator rule and a reason field of 20 to 2000 characters, and Send request calls once

  @ui @AC_OFFB-27_AC3 @E109
  Scenario: OFFB-27 AC3: the status shows that a forced off-boarding waits and Review forced off-boarding
    Given [ui] a forced request for P is PENDING
    When [ui] operator1 opens the detail page of P
    Then [ui] the status shows that a forced off-boarding waits and Review forced off-boarding replaces Off-board

  @ui @AC_OFFB-27_AC4 @E109
  Scenario: OFFB-27 AC4: it shows requester, time, reason, expiry and checks, with Confirm, Cancel reques
    Given [ui] I am operator2 and chose Review forced off-boarding
    When [ui] the review dialog opens
    Then [ui] it shows requester, time, reason, expiry and checks, with Confirm, Cancel request and Close

  @ui @AC_OFFB-27_AC5 @E109
  Scenario: OFFB-27 AC5: it says another operator must confirm and has no confirm button
    Given [ui] I am operator1, the requester, and chose Review forced off-boarding
    When [ui] the review dialog opens
    Then [ui] it says another operator must confirm and has no confirm button

  @ui @AC_OFFB-27_AC6 @E109
  Scenario: OFFB-27 AC6: I see the forced text, reason, who asked and confirmed, checks, counts and e-mai
    Given [ui] operator2 confirmed a forced request
    When [ui] the answer is 201 FORCED
    Then [ui] I see the forced text, reason, who asked and confirmed, checks, counts and e-mail state

  @ui @AC_OFFB-27_AC7 @E109
  Scenario: OFFB-27 AC7: I see the error text, the status read again and no automatic repeat
    Given [ui] I confirm or cancel a forced request
    When [ui] the answer is 409 sameOperator, invalidState or resourceInUse
    Then [ui] I see the error text, the status read again and no automatic repeat
