Feature: Off-boarding screens of the participant list (OFFB-18, OFFB-19, OFFB-20, OFFB-27)
  These scenarios are Gherkin only. They are tagged @ui and are skipped by the API run. Step 60 adds the browser steps.
  The UI scenarios carry the tag @D129 (the UI counts in the verdict). Until step 60 delivers the browser steps they cannot run, so the UI part of the verdict is empty.
  The texts they name come from specs/ux/texts.json; step 60 binds each "I see ... text" line to its text key.
  Every step starts with [UI] so that the dry run finds a definition and no API step can match by accident.

  @ui @AC_OFFB-18_AC1 @D129
  Scenario: The list offers Off-board next to revoke and suspend for an ACTIVE participant
    Given [UI] I am logged in as a Governance Authority Representative with role IATTR_M
    And [UI] I view the participant list
    When [UI] a participant in the list has status ACTIVE and isAuthority false
    Then [UI] I see the Off-board action for that participant next to the revoke and suspend actions

  @ui @AC_OFFB-18_AC2 @D129
  Scenario: The detail page offers Off-board next to revoke and suspend
    Given [UI] I am logged in with role IATTR_M
    When [UI] I open the detail page of an ACTIVE participant
    Then [UI] I see the Off-board action next to the revoke and suspend actions

  @ui @AC_OFFB-18_AC3 @D129
  Scenario: Choosing Off-board shows the confirmation dialog and makes no call
    Given [UI] I am logged in with role IATTR_M and view an ACTIVE participant P
    When [UI] I choose the Off-board action
    Then [UI] I see the confirmation dialog for the off-boarding of P
    And [UI] no call to the Offboarding service has been made yet

  @ui @AC_OFFB-18_AC4 @D129
  Scenario: Confirming sends exactly one POST with the reason
    Given [UI] the confirmation dialog for participant P is shown
    When [UI] I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm
    Then [UI] the UI sends one POST /v1/participants/{participantId}/offboardings for P with that reason
    And [UI] when the answer arrives I see the result as described in OFFB-19

  @ui @AC_OFFB-18_AC5 @D129
  Scenario: Cancelling the dialog makes no call and keeps the status
    Given [UI] the confirmation dialog for participant P is shown
    When [UI] I cancel it
    Then [UI] no call to the Offboarding service is made
    And [UI] P is shown with its unchanged status

  @ui @AC_OFFB-18_AC6 @D129 @negative
  Scenario: The Off-board action is not offered when it does not apply
    Given [UI] I view the participant list or a participant's detail page
    When [UI] the participant is OFFBOARDED, has isAuthority true or no isAuthority in the answer, or I am logged in without role IATTR_M
    Then [UI] the Off-board action is not offered for it

  @ui @AC_OFFB-18_AC7 @D129
  Scenario: An OFFBOARDING participant gets the repeat action instead of Off-board
    Given [UI] I am logged in with role IATTR_M
    When [UI] I view a participant with status OFFBOARDING in the list or on its detail page
    Then [UI] the repeat off-boarding action is offered for it instead of the Off-board action

  @ui @AC_OFFB-18_AC8 @D129 @slow
  Scenario: While the call runs the dialog says the off-boarding is running
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer has not yet arrived
    Then [UI] I see that the off-boarding of P is running, until the answer arrives or the 75 seconds have passed

  @ui @AC_OFFB-18_AC9 @D129 @negative
  Scenario: An invalid reason disables the confirm button and shows a linked error
    Given [UI] the confirmation dialog or the repeat confirmation dialog for participant P is shown
    When [UI] the reason field is empty, holds fewer than 20 characters or only spaces
    Then [UI] the confirm button is disabled and no call is made
    And [UI] when I leave the field, I see the error text for the reason next to it, linked to the field for screen readers
    And [UI] the repeat confirmation shows the field empty, not filled with an earlier reason

  @ui @AC_OFFB-18_AC10 @D129
  Scenario: While the call runs the dialog cannot be left by accident
    Given [UI] the off-boarding of participant P is running
    When [UI] I press Escape, click outside the dialog, follow a link inside the application or use the browser's Back button
    Then [UI] the dialog stays open and nothing is cancelled
    And [UI] for the link and the Back button I am first asked whether to leave, with the text that I will not see the result
    And [UI] when I reload or close the page, the browser asks first

  @ui @AC_OFFB-18_AC11 @D129
  Scenario: Keyboard focus follows the dialog states
    Given [UI] I use only the keyboard and confirm the off-boarding of participant P from the participant list
    When [UI] the dialog moves to running, then to the result, and I close it
    Then [UI] while running, focus is on the dialog itself; when the result is shown, focus is on its heading
    And [UI] after Close, focus is on P's organisation link in the list read again, or on the list heading when P is no longer listed
    And [UI] at no point does focus leave the dialog while it is open

  @ui @AC_OFFB-19_AC1 @D129
  Scenario: A COMPLETED answer shows the completed text and status Offboarded
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 with result COMPLETED
    Then [UI] I see the completed text
    And [UI] P is shown with status Offboarded

  @ui @AC_OFFB-19_AC2 @D129
  Scenario: A STOPPED answer shows the failed contract check with its count
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 with result STOPPED and the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    Then [UI] I see the stopped text
    And [UI] I see that the contract check failed with 2 active items
    And [UI] P is shown with status Active

  @ui @AC_OFFB-19_AC3 @D129
  Scenario: A check that could not be performed is shown apart from a failed check
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 with result STOPPED and a check has outcome NOT_POSSIBLE
    Then [UI] I see that this check could not be performed, distinct from a check that failed with active items

  @ui @AC_OFFB-19_AC4 @D129
  Scenario: Two failed checks are shown at the same time
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 with result STOPPED and both checks have outcome FAILED
    Then [UI] I see both failed checks with their activeCount at the same time

  @ui @AC_OFFB-19_AC5 @D129
  Scenario: An INTERRUPTED answer shows the interrupted text and the repeat action
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 with result INTERRUPTED
    Then [UI] I see the interrupted text
    And [UI] P is shown with status Offboarding and the repeat off-boarding action

  @ui @AC_OFFB-19_AC6 @D129
  Scenario: Repeat off-boarding asks for confirmation first
    Given [UI] participant P is shown with status Offboarding and the repeat off-boarding action
    When [UI] I choose repeat off-boarding
    Then [UI] I see the confirmation dialog first, and no call is made before I confirm
    And [UI] once I confirm, the UI sends POST /v1/participants/{participantId}/offboardings for P
    And [UI] I see the result of the new attempt

  @ui @AC_OFFB-19_AC7 @D129
  Scenario: A NOT_APPLICABLE check is not shown as failed or not possible
    Given [UI] the answer is 201 with a check of outcome NOT_APPLICABLE
    When [UI] I see the result
    Then [UI] that check is not shown as failed or as not possible

  @ui @AC_OFFB-19_AC8 @D129 @negative
  Scenario: 409 invalidState shows the not-allowed text and the status read again
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 409 with problem type urn:problem-type:simpl:offboarding:invalidState
    Then [UI] I see an error text that the off-boarding is not allowed for P
    And [UI] P is shown with its status as read from the Identity Provider

  @ui @AC_OFFB-19_AC9 @D129 @negative
  Scenario: 409 resourceInUse shows that another off-boarding runs and no automatic retry
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 409 with problem type urn:problem-type:simpl:offboarding:resourceInUse
    Then [UI] I see an error text that another off-boarding of P is running
    And [UI] the UI does not send the call again by itself

  @ui @AC_OFFB-19_AC10 @D129 @negative
  Scenario: 403, 404, 500 and 503 show a matching error text and a fresh status
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 403 accessDenied, 404 resourceNotFound, 500 internalError or 503 dependencyUnavailable
    Then [UI] I see an error text matching the answer
    And [UI] for 403, 500 and 503, P is shown with its status as read again from the Identity Provider
    And [UI] for 404, P is no longer shown in the participant list, and when I started from P's detail page, closing the error takes me to the participant list

  @ui @AC_OFFB-19_AC11 @D129
  Scenario: The list shows the current status after any attempt
    Given [UI] an off-boarding attempt for participant P has ended with any result
    When [UI] I return to the participant list
    Then [UI] P is shown with its current status as read from the Identity Provider, not with the status from before the attempt

  @ui @AC_OFFB-19_AC12 @D129
  Scenario: NO_ADDRESS tells the operator to inform the participant and shows the counts
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 with result COMPLETED and notification NO_ADDRESS
    Then [UI] I see that no e-mail was sent to P and that I must inform P another way
    And [UI] I see how many credentials were revoked and how many accounts were disabled in this attempt

  @ui @AC_OFFB-19_AC13 @D129 @negative
  Scenario: 401 shows that the session ended and leads to the login
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 401 authenticationRequired
    Then [UI] I see the text that my session has ended, without a status line for P
    And [UI] closing it leads to the existing login of the frontend
    And [UI] the UI does not send the call again by itself

  @ui @AC_OFFB-19_AC14 @D129 @negative
  Scenario: An unknown or mismatched error answer shows the unexpected-answer text
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 400, 406, or an answer the UI does not know
    Then [UI] I see the error text for invalid input only for a 400 with problem type invalidInput, and the text for a format that cannot be answered only for a 406 with problem type notAcceptable
    And [UI] for a 400 or 406 with another problem type, and for every other answer the UI does not know, I see the text for an unexpected answer
    And [UI] P is shown with its status as read again from the Identity Provider
    And [UI] the UI does not send the call again by itself

  @ui @AC_OFFB-19_AC15 @D129 @slow @negative
  Scenario: No answer within 75 seconds shows the no-answer text
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] no answer arrives within 75 seconds, or the connection fails
    Then [UI] I see the text that no answer was received, that the off-boarding may still be running or may have run, and that I should wait a minute before checking the status
    And [UI] P is shown with its status as read again from the Identity Provider
    And [UI] the UI does not send the call again by itself

  @ui @AC_OFFB-19_AC16 @D129 @negative
  Scenario: The invalidState text follows what was read, never the problem detail
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 409 invalidState and reading P again gives status OFFBOARDED, or isAuthority true, or neither
    Then [UI] I see the text that P is already offboarded, the text that P is the governance authority, or the general text that the off-boarding is not allowed in its current status, as matches what was read
    And [UI] the text is never taken from the detail of the problem answer

  @ui @AC_OFFB-19_AC17 @D129 @negative
  Scenario: An error with P read as OFFBOARDING offers the repeat action
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is an error and reading P again gives status OFFBOARDING
    Then [UI] the error state shows P with status Offboarding and offers repeat off-boarding
    And [UI] choosing it opens the repeat confirmation; no call is made before I confirm

  @ui @AC_OFFB-19_AC18 @D129
  Scenario: The follow-up texts match the outcomes of the checks
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 STOPPED with only FAILED checks, with only NOT_POSSIBLE and NOT_APPLICABLE checks, or with one FAILED and one NOT_POSSIBLE check
    Then [UI] I see only the text that tells me to inform the participant of what was found, only the text that tells me to wait and try again, or both texts, as matches the outcomes

  @ui @AC_OFFB-20_AC1 @D129
  Scenario: The participant list shows a status column
    Given [UI] I am logged in with a role that may read the participant list
    When [UI] I view the participant list
    Then [UI] I see a status column with Active, Offboarding or Offboarded for every participant

  @ui @AC_OFFB-20_AC2 @D129
  Scenario: The detail page shows the status
    Given [UI] I am logged in with a role that may read the participant list
    When [UI] I open the detail page of a participant
    Then [UI] I see its status

  @ui @AC_OFFB-20_AC3 @D129
  Scenario: An OFFBOARDED participant stays in the unfiltered list
    Given [UI] participant P has status OFFBOARDED
    When [UI] I view the participant list without a filter
    Then [UI] P is listed with status Offboarded

  @ui @AC_OFFB-20_AC4 @D129
  Scenario: Filtering on Offboarded shows only Offboarded participants
    Given [UI] the list holds participants with status Active, Offboarding and Offboarded
    When [UI] I filter the list on status Offboarded
    Then [UI] only the Offboarded participants are shown

  @ui @AC_OFFB-20_AC5 @D129
  Scenario: An OFFBOARDING participant is not shown as final and only IATTR_M gets the repeat action
    Given [UI] I am logged in with role IATTR_M and participant P has status OFFBOARDING
    When [UI] I view the participant list
    Then [UI] P is shown with status Offboarding, which the list does not present as a final state, together with the repeat off-boarding action
    And [UI] a user with a read-only role such as NOTARY sees the same status without the repeat off-boarding action

  @ui @AC_OFFB-20_AC6 @D129
  Scenario: Clearing the filter shows every status again
    Given [UI] the list is filtered on status Offboarded
    When [UI] I clear the filter
    Then [UI] participants of every status are shown again

  @ui @AC_OFFB-20_AC7 @D129
  Scenario: Filtering on Active and Offboarding together hides Offboarded ones
    Given [UI] the list holds participants with status Active, Offboarding and Offboarded
    When [UI] I filter on Active and Offboarding together
    Then [UI] the participants of both statuses are shown and no Offboarded one

  @ui @AC_OFFB-20_AC8 @D129
  Scenario: An OFFBOARDING participant keeps Revoke and has the other actions disabled with a reason
    Given [UI] I am logged in with role IATTR_M
    When [UI] I view participant P with status OFFBOARDING in the list or on its detail page
    Then [UI] Revoke is available for P
    And [UI] Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason that they are not available while the off-boarding is not finished, readable on hover and on keyboard focus

  @ui @AC_OFFB-20_AC9 @D129
  Scenario: An OFFBOARDED participant has every action disabled with a reason
    Given [UI] I am logged in with role IATTR_M
    When [UI] I view participant P with status OFFBOARDED in the list or on its detail page
    Then [UI] Revoke, Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason that the participant is offboarded, readable on hover and on keyboard focus

  @ui @AC_OFFB-20_AC10 @D129
  Scenario: The filter and page survive a detail visit, closing the dialog and a reload
    Given [UI] the participant list is filtered on Offboarding and Offboarded and shows its second page
    When [UI] I open a participant's detail page and go back, or close the off-boarding dialog, or reload the page
    Then [UI] the list is shown with the same filter on its second page, read again with statuses OFFBOARDING and OFFBOARDED and that page, as kept in the page address
    And [UI] the pager under the table shows "Page 2 of" the number of pages, with Previous and Next
    And [UI] when I then change the filter, the list shows its first page

  @ui @AC_OFFB-20_AC11 @D129 @negative
  Scenario: An unknown status in the page address is dropped with a note
    Given [UI] I open the participant list from a link whose page address holds a status that is not known
    When [UI] the list is loaded
    Then [UI] the unknown status is dropped before the list is read, so the list loads with the known statuses only
    And [UI] I see a note that a status in the page address was not known and has been ignored

  @ui @AC_OFFB-27_AC1 @D129
  Scenario: The stopped result offers Request forced off-boarding only without a FAILED check
    Given [UI] I have confirmed the off-boarding of participant P
    When [UI] the answer is 201 with result STOPPED, at least one check NOT_POSSIBLE and no check FAILED
    Then [UI] the stopped result offers the action Request forced off-boarding next to Close
    And [UI] when any check is FAILED, the action is not shown

  @ui @AC_OFFB-27_AC2 @D129
  Scenario: The request dialog shows the checks, the four-eyes rule and a reason field
    Given [UI] I chose Request forced off-boarding for participant P
    When [UI] the request dialog opens
    Then [UI] it shows which checks could not be performed, that a second operator must confirm, and a mandatory reason field with its rule (20 to 2000 characters)
    And [UI] Send request stays disabled until the reason is valid, Cancel closes the dialog without a call, and Send request sends createForcedOffboardingRequest once
    And [UI] after a 201 answer I see that the request waits for a second operator, until when

  @ui @AC_OFFB-27_AC3 @D129
  Scenario: A pending request shows on the detail page and replaces Off-board
    Given [UI] a forced request for participant P is PENDING
    When [UI] a user with role IATTR_M opens the detail page of P
    Then [UI] the status field shows that a forced off-boarding waits for confirmation
    And [UI] the action Review forced off-boarding replaces Off-board and the participant list shows no marker

  @ui @AC_OFFB-27_AC4 @D129
  Scenario: The second operator reviews, confirms or cancels
    Given [UI] I am operator O2, not the requester, and I chose Review forced off-boarding for participant P
    When [UI] the review dialog opens
    Then [UI] it shows the requester, when it was asked, the reason, the expiry and the checks that could not be performed
    And [UI] Confirm forced off-boarding sends confirmForcedOffboardingRequest once and moves to the running state; Cancel request sends cancelForcedOffboardingRequest; Close sends nothing

  @ui @AC_OFFB-27_AC5 @D129 @negative
  Scenario: The requester sees no confirm button
    Given [UI] I am operator O1, the requester, and I chose Review forced off-boarding for participant P
    When [UI] the review dialog opens
    Then [UI] it says that another operator must confirm the request, and it has no confirm button
    And [UI] I can cancel my request or close the dialog

  @ui @AC_OFFB-27_AC6 @D129
  Scenario: A FORCED result shows the forced text, who asked and who confirmed
    Given [UI] operator O2 confirmed a forced request for participant P
    When [UI] the answer is 201 with result FORCED
    Then [UI] I see the forced text, the reason, who asked and who confirmed, the checks with their outcome, the counts of revoked credentials and disabled accounts, and the e-mail state
    And [UI] P is shown with status Offboarded

  @ui @AC_OFFB-27_AC7 @D129 @negative
  Scenario: 409 answers on confirm or cancel show their own text and no automatic retry
    Given [UI] I confirm or cancel a forced request for participant P
    When [UI] the answer is 409 sameOperator, 409 invalidState or 409 resourceInUse
    Then [UI] I see the error text for that answer, the status of P read again, and the UI does not send the call again by itself
