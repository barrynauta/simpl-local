Feature: UI stories OFFB-18, OFFB-19, OFFB-20 and OFFB-27 (written for a browser run; the HTTP harness does not run them)

  @AC_OFFB-18_AC1 @OFFB-18 @ui
  Scenario: the Off-board action is offered in the participant list for an ACTIVE participant that is not the authority
    Given in the UI I am logged in with role IATTR_M and view the participant list
    When in the UI a participant has status ACTIVE and isAuthority false
    Then in the UI I see the Off-board action for it next to the revoke and suspend actions

  @AC_OFFB-18_AC2 @OFFB-18 @ui
  Scenario: the Off-board action is offered on the detail page
    Given in the UI I am logged in with role IATTR_M
    When in the UI I open the detail page of an ACTIVE participant
    Then in the UI I see the Off-board action next to the revoke and suspend actions

  @AC_OFFB-18_AC3 @OFFB-18 @ui
  Scenario: choosing Off-board shows the confirmation dialog and makes no call yet
    Given in the UI I am logged in with role IATTR_M and view an ACTIVE participant P
    When in the UI I choose the Off-board action
    Then in the UI I see the confirmation dialog for the off-boarding of P
    And in the UI no call to the Offboarding service has been made

  @AC_OFFB-18_AC4 @OFFB-18 @ui
  Scenario: confirming sends one call with the reason
    Given in the UI the confirmation dialog for participant P is shown
    When in the UI I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm
    Then in the UI one POST for the off-boarding of P is sent with that reason
    And in the UI I see the result as described in OFFB-19

  @AC_OFFB-18_AC5 @OFFB-18 @ui
  Scenario: cancelling the dialog makes no call
    Given in the UI the confirmation dialog for participant P is shown
    When in the UI I cancel it
    Then in the UI no call to the Offboarding service is made
    And in the UI P is shown with its unchanged status

  @AC_OFFB-18_AC6 @OFFB-18 @ui @negative
  Scenario: the Off-board action is not offered for OFFBOARDED, the authority, a missing isAuthority or a user without IATTR_M
    Given in the UI I view the participant list or a participant detail page
    When in the UI the participant is OFFBOARDED, has isAuthority true or no isAuthority, or I am logged in with role NOTARY only
    Then in the UI the Off-board action is not offered for it

  @AC_OFFB-18_AC7 @OFFB-18 @ui
  Scenario: an OFFBOARDING participant gets the repeat action instead of Off-board
    Given in the UI I am logged in with role IATTR_M
    When in the UI I view a participant with status OFFBOARDING in the list or on its detail page
    Then in the UI the repeat off-boarding action is offered instead of the Off-board action

  @AC_OFFB-18_AC8 @OFFB-18 @ui
  Scenario: while the answer is awaited the dialog shows that the off-boarding is running, for at most 75 seconds
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer has not yet arrived
    Then in the UI I see that the off-boarding of P is running until the answer arrives or 75 seconds have passed

  @AC_OFFB-18_AC9 @OFFB-18 @ui @negative
  Scenario: a reason that is empty, short or only spaces disables Confirm, shows the error on leaving the field, and the repeat dialog starts empty
    Given in the UI the confirmation dialog or the repeat confirmation dialog for participant P is shown
    When in the UI the reason field is empty, holds fewer than 20 characters or only spaces
    Then in the UI the confirm button is disabled and no call is made
    And in the UI when I leave the field the error text for the reason is shown next to it and linked to the field for screen readers
    And in the UI the repeat confirmation shows the field empty, not filled with an earlier reason

  @AC_OFFB-18_AC10 @OFFB-18 @ui @negative
  Scenario: while running the dialog cannot be left by Escape, a click outside, a link or Back without a warning
    Given in the UI the off-boarding of participant P is running
    When in the UI I press Escape, click outside the dialog, follow a link or use the Back button
    Then in the UI the dialog stays open and nothing is cancelled
    And in the UI for the link and the Back button I am first asked whether to leave, with the text that I will not see the result
    And in the UI when I reload or close the page the browser asks first

  @AC_OFFB-18_AC11 @OFFB-18 @ui
  Scenario: keyboard focus follows the dialog from running to result to the list
    Given in the UI I use only the keyboard and confirm the off-boarding of participant P from the participant list
    When in the UI the dialog moves to running, then to the result, and I close it
    Then in the UI while running focus is on the dialog itself and when the result is shown focus is on its heading
    And in the UI after Close focus is on the organisation link of P in the list read again, or on the list heading when P is no longer listed
    And in the UI at no point does focus leave the dialog while it is open

  @AC_OFFB-19_AC1 @OFFB-19 @ui
  Scenario: COMPLETED shows the completed text and P as Offboarded
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 with result COMPLETED
    Then in the UI I see the completed text
    And in the UI P is shown with status Offboarded

  @AC_OFFB-19_AC2 @OFFB-19 @ui
  Scenario: STOPPED with a FAILED contract check shows the count
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 with result STOPPED and ACTIVE_CONTRACTS FAILED with activeCount 2
    Then in the UI I see the stopped text
    And in the UI I see that the contract check failed with 2 active items
    And in the UI P is shown with status Active

  @AC_OFFB-19_AC3 @OFFB-19 @ui
  Scenario: a check that was NOT_POSSIBLE is shown as not performed, not as failed
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 with result STOPPED and a check has outcome NOT_POSSIBLE
    Then in the UI I see that this check could not be performed, distinct from a check that failed with active items

  @AC_OFFB-19_AC4 @OFFB-19 @ui
  Scenario: both FAILED checks are shown together
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 with result STOPPED and both checks have outcome FAILED
    Then in the UI I see both failed checks with their activeCount at the same time

  @AC_OFFB-19_AC5 @OFFB-19 @ui
  Scenario: INTERRUPTED shows the interrupted text and the repeat action
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 with result INTERRUPTED
    Then in the UI I see the interrupted text
    And in the UI P is shown with status Offboarding and the repeat off-boarding action

  @AC_OFFB-19_AC6 @OFFB-19 @ui
  Scenario: the repeat asks for confirmation first and then shows the new result
    Given in the UI participant P is shown with status Offboarding and the repeat off-boarding action
    When in the UI I choose repeat off-boarding
    Then in the UI I see the confirmation dialog first and no call is made before I confirm
    And in the UI once I confirm the UI sends the off-boarding call for P
    And in the UI I see the result of the new attempt

  @AC_OFFB-19_AC7 @OFFB-19 @ui @negative
  Scenario: a NOT_APPLICABLE check is not shown as failed or not possible
    Given in the UI the answer is 201 with a check of outcome NOT_APPLICABLE
    When in the UI I see the result
    Then in the UI that check is not shown as failed or as not possible

  @AC_OFFB-19_AC8 @OFFB-19 @ui @negative
  Scenario: 409 invalidState shows the not-allowed text and the status read again
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 409 with problem type invalidState
    Then in the UI I see an error text that the off-boarding is not allowed for P
    And in the UI P is shown with its status as read from the Identity Provider

  @AC_OFFB-19_AC9 @OFFB-19 @ui @negative
  Scenario: 409 resourceInUse shows that another off-boarding runs and does not resend
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 409 with problem type resourceInUse
    Then in the UI I see an error text that another off-boarding of P is running
    And in the UI the UI does not send the call again by itself

  @AC_OFFB-19_AC10 @OFFB-19 @ui @negative
  Scenario: 403, 404, 500 and 503 show a matching error text and the status read again
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 403 accessDenied, 404 resourceNotFound, 500 internalError or 503 dependencyUnavailable
    Then in the UI I see an error text matching the answer
    And in the UI for 403, 500 and 503 P is shown with its status as read again
    And in the UI for 404 P is no longer shown in the participant list, and closing the error from the detail page leads to the participant list

  @AC_OFFB-19_AC11 @OFFB-19 @ui
  Scenario: back in the list P shows its current status
    Given in the UI an off-boarding attempt for participant P has ended with any result
    When in the UI I return to the participant list
    Then in the UI P is shown with its current status as read from the Identity Provider, not the status from before the attempt

  @AC_OFFB-19_AC12 @OFFB-19 @ui
  Scenario: COMPLETED with NO_ADDRESS tells the operator to inform P another way
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 with result COMPLETED and notification NO_ADDRESS
    Then in the UI I see that no e-mail was sent to P and that I must inform P another way
    And in the UI I see how many credentials were revoked and how many accounts were disabled in this attempt

  @AC_OFFB-19_AC13 @OFFB-19 @ui @negative
  Scenario: 401 shows that the session ended and leads to the login
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 401 authenticationRequired
    Then in the UI I see the text that my session has ended, without a status line for P
    And in the UI closing it leads to the existing login of the frontend
    And in the UI the UI does not send the call again by itself

  @AC_OFFB-19_AC14 @OFFB-19 @ui @negative
  Scenario: 400, 406 and unknown answers get the matching or the unexpected-answer text
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 400, 406, or an answer the UI does not know
    Then in the UI I see the invalid input text only for a 400 with problem type invalidInput and the format text only for a 406 with problem type notAcceptable
    And in the UI for another problem type and every unknown answer I see the text for an unexpected answer
    And in the UI P is shown with its status as read again
    And in the UI the UI does not send the call again by itself

  @AC_OFFB-19_AC15 @OFFB-19 @ui @negative
  Scenario: no answer in 75 seconds tells the operator to wait a minute
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI no answer arrives within 75 seconds, or the connection fails
    Then in the UI I see the text that no answer was received, that the off-boarding may still be running or may have run, and that I should wait a minute before checking the status
    And in the UI P is shown with its status as read again
    And in the UI the UI does not send the call again by itself

  @AC_OFFB-19_AC16 @OFFB-19 @ui @negative
  Scenario: 409 invalidState is explained from the status read again, never from the problem detail
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 409 invalidState and reading P again gives status OFFBOARDED, or isAuthority true, or neither
    Then in the UI I see the text that P is already offboarded, the text that P is the governance authority, or the general not-allowed text, as matches what was read
    And in the UI the text is never taken from the detail of the problem answer

  @AC_OFFB-19_AC17 @OFFB-19 @ui @negative
  Scenario: an error with P read as OFFBOARDING offers the repeat action
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is an error and reading P again gives status OFFBOARDING
    Then in the UI the error state shows P with status Offboarding and offers repeat off-boarding
    And in the UI choosing it opens the repeat confirmation and no call is made before I confirm

  @AC_OFFB-19_AC18 @OFFB-19 @ui
  Scenario: a STOPPED result shows the advice that matches its outcomes
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 STOPPED with only FAILED checks, with only NOT_POSSIBLE and NOT_APPLICABLE checks, or with one FAILED and one NOT_POSSIBLE check
    Then in the UI I see only the text to inform the participant, only the text to wait and try again, or both texts, as matches the outcomes

  @AC_OFFB-20_AC1 @OFFB-20 @ui
  Scenario: the list has a status column
    Given in the UI I am logged in with a role that may read the participant list, IATTR_M or NOTARY
    When in the UI I view the participant list
    Then in the UI I see a status column with Active, Offboarding or Offboarded for every participant

  @AC_OFFB-20_AC2 @OFFB-20 @ui
  Scenario: the detail page shows the status
    Given in the UI I am logged in with a role that may read the participant list
    When in the UI I open the detail page of a participant
    Then in the UI I see its status

  @AC_OFFB-20_AC3 @OFFB-20 @ui
  Scenario: an OFFBOARDED participant stays listed without a filter
    Given in the UI participant P has status OFFBOARDED
    When in the UI I view the participant list without a filter
    Then in the UI P is listed with status Offboarded

  @AC_OFFB-20_AC4 @OFFB-20 @ui
  Scenario: filtering on Offboarded shows only those
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I filter the list on status Offboarded
    Then in the UI only the Offboarded participants are shown

  @AC_OFFB-20_AC5 @OFFB-20 @ui
  Scenario: OFFBOARDING is not shown as a final state, and a read-only role sees no repeat action
    Given in the UI I am logged in with role IATTR_M and participant P has status OFFBOARDING
    When in the UI I view the participant list
    Then in the UI P is shown with status Offboarding, not as a final state, with the repeat off-boarding action
    And in the UI a user with role NOTARY sees the same status without the repeat off-boarding action

  @AC_OFFB-20_AC6 @OFFB-20 @ui
  Scenario: clearing the filter shows every status again
    Given in the UI the list is filtered on status Offboarded
    When in the UI I clear the filter
    Then in the UI participants of every status are shown again

  @AC_OFFB-20_AC7 @OFFB-20 @ui
  Scenario: filtering on Active and Offboarding together hides Offboarded
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I filter on Active and Offboarding together
    Then in the UI participants of both statuses are shown and no Offboarded one

  @AC_OFFB-20_AC8 @OFFB-20 @ui
  Scenario: for an OFFBOARDING participant only Revoke is available and the others say why they are disabled
    Given in the UI I am logged in with role IATTR_M
    When in the UI I view participant P with status OFFBOARDING in the list or on its detail page
    Then in the UI Revoke is available for P
    And in the UI Suspend and Re-activate, the padlock in the list, and on the detail page Renew are shown disabled with the reason that they are not available while the off-boarding is not finished, readable on hover and on keyboard focus

  @AC_OFFB-20_AC9 @OFFB-20 @ui
  Scenario: for an OFFBOARDED participant every action is disabled and says why
    Given in the UI I am logged in with role IATTR_M
    When in the UI I view participant P with status OFFBOARDED in the list or on its detail page
    Then in the UI Revoke, Suspend, Re-activate, the padlock in the list, and on the detail page Renew are shown disabled with the reason that the participant is offboarded, readable on hover and on keyboard focus

  @AC_OFFB-20_AC10 @OFFB-20 @ui
  Scenario: the filter and the second page are kept when the operator comes back or reloads
    Given in the UI the participant list is filtered on Offboarding and Offboarded and shows its second page
    When in the UI I open a participant detail page and go back, or close the off-boarding dialog, or reload the page
    Then in the UI the list is shown with the same filter on its second page, read again with the statuses OFFBOARDING and OFFBOARDED and that page, as kept in the page address
    And in the UI the pager under the table shows "Page 2 of" the number of pages, with Previous and Next
    And in the UI when I then change the filter the list shows its first page

  @AC_OFFB-20_AC11 @OFFB-20 @ui @negative
  Scenario: a status in the page address that is not known is dropped with a note
    Given in the UI I open the participant list from a link whose page address holds the status SUSPENDED
    When in the UI the list is loaded
    Then in the UI the unknown status is dropped before the list is read, so the list loads with the known statuses only
    And in the UI I see a note that a status in the page address was not known and has been ignored

  @AC_OFFB-27_AC1 @OFFB-27 @ui
  Scenario: Request forced off-boarding is offered only when a check was NOT_POSSIBLE and none FAILED
    Given in the UI I have confirmed the off-boarding of participant P
    When in the UI the answer is 201 with result STOPPED, at least one check NOT_POSSIBLE and no check FAILED
    Then in the UI the stopped result offers the action Request forced off-boarding next to Close
    And in the UI when any check is FAILED the action is not shown

  @AC_OFFB-27_AC2 @OFFB-27 @ui
  Scenario: the request dialog explains, validates the reason and sends once
    Given in the UI I chose Request forced off-boarding for participant P
    When in the UI the request dialog opens
    Then in the UI it shows which checks could not be performed, that a second operator must confirm, and a mandatory reason field with its rule of 20 to 2000 characters
    And in the UI Send request stays disabled until the reason is valid, Cancel closes the dialog without a call, and Send request sends the creation once
    And in the UI after a 201 answer I see that the request waits for a second operator, until when

  @AC_OFFB-27_AC3 @OFFB-27 @ui
  Scenario: a pending request shows on the detail page and replaces Off-board
    Given in the UI a forced request for participant P is PENDING
    When in the UI a user with role IATTR_M opens the detail page of P
    Then in the UI the status field shows that a forced off-boarding waits for confirmation
    And in the UI the action Review forced off-boarding replaces Off-board and the participant list shows no marker

  @AC_OFFB-27_AC4 @OFFB-27 @ui
  Scenario: the second operator reviews, confirms or cancels
    Given in the UI I am operator O2, not the requester, and I chose Review forced off-boarding for participant P
    When in the UI the review dialog opens
    Then in the UI it shows the requester, when it was asked, the reason, the expiry and the checks that could not be performed
    And in the UI Confirm forced off-boarding sends the confirmation once and moves to the running state, Cancel request sends the cancellation, and Close sends nothing

  @AC_OFFB-27_AC5 @OFFB-27 @ui @negative
  Scenario: the requester cannot confirm their own request
    Given in the UI I am operator O1, the requester, and I chose Review forced off-boarding for participant P
    When in the UI the review dialog opens
    Then in the UI it says that another operator must confirm the request and has no confirm button
    And in the UI I can cancel my request or close the dialog

  @AC_OFFB-27_AC6 @OFFB-27 @ui
  Scenario: a FORCED result shows who asked and who confirmed
    Given in the UI operator O2 confirmed a forced request for participant P
    When in the UI the answer is 201 with result FORCED
    Then in the UI I see the forced text, the reason, who asked and who confirmed, the checks with their outcome, the counts of revoked credentials and disabled accounts, and the e-mail state
    And in the UI P is shown with status Offboarded

  @AC_OFFB-27_AC7 @OFFB-27 @ui @negative
  Scenario: 409 answers on confirm or cancel show their own text and are not resent
    Given in the UI I confirm or cancel a forced request for participant P
    When in the UI the answer is 409 sameOperator, 409 invalidState or 409 resourceInUse
    Then in the UI I see the error text for that answer and the status of P read again
    And in the UI the UI does not send the call again by itself
