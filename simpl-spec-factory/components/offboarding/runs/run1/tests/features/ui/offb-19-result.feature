@ui
Feature: OFFB-19 Governance Authority sees the result of an off-boarding attempt
  The Offboarding service answer is set per scenario (the real backend with stubbed neighbours, or a stubbed answer
  in step 60). Browser steps are added in step 60.

  @AC_OFFB-19_AC1 @E109
  Scenario: COMPLETED shows the completed text and status Offboarded
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "COMPLETED"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the text "offb.result.completed.heading"
    And in the UI I see the text "offb.result.completed.body"
    And in the UI P is shown with status "Offboarded"

  @AC_OFFB-19_AC2 @E109
  Scenario: STOPPED with a failed contract check shows the count
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "STOPPED" and ACTIVE_CONTRACTS "FAILED" with activeCount 2
    When in the UI I give a valid reason and confirm
    Then in the UI I see the stopped text
    And in the UI I see that the contract check failed with 2 active items
    And in the UI P is shown with status "Active"

  @AC_OFFB-19_AC3 @E109
  Scenario: A NOT_POSSIBLE check is shown apart from a failed check
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "STOPPED" and ACTIVE_CONTRACTS "NOT_POSSIBLE"
    When in the UI I give a valid reason and confirm
    Then in the UI I see that the contract check could not be performed

  @AC_OFFB-19_AC4 @E109
  Scenario: Both checks FAILED are shown together with their counts
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "STOPPED" and both checks "FAILED"
    When in the UI I give a valid reason and confirm
    Then in the UI I see both failed checks with their activeCount

  @AC_OFFB-19_AC5 @E109
  Scenario: INTERRUPTED shows the interrupted text, status Offboarding and the repeat action
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "INTERRUPTED"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the interrupted text
    And in the UI P is shown with status "Offboarding" and the repeat off-boarding action

  @AC_OFFB-19_AC6 @E109
  Scenario: The repeat asks for confirmation first, then sends the call and shows the new result
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status OFFBOARDING and isAuthority false
    When in the UI I choose repeat off-boarding for P
    Then in the UI I see the confirmation dialog for P
    And in the UI no call to the Offboarding service has been made
    When in the UI I give a valid reason and confirm
    Then in the UI one POST /v1/participants/{participantId}/offboardings for P was sent
    And in the UI I see the result of the attempt

  @AC_OFFB-19_AC7 @E109
  Scenario: A NOT_APPLICABLE check is not shown as failed or not possible
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "COMPLETED" and ACTIVE_RESOURCE_DESCRIPTIONS "NOT_APPLICABLE"
    When in the UI I give a valid reason and confirm
    Then in the UI the resource description check is not shown as failed or as not possible

  @AC_OFFB-19_AC8 @E109 @negative
  Scenario: 409 invalidState shows that the off-boarding is not allowed
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers problem 409 "invalidState"
    When in the UI I give a valid reason and confirm
    Then in the UI I see an error text that the off-boarding is not allowed for P
    And in the UI P is shown with its status as read again from the Identity Provider

  @AC_OFFB-19_AC9 @E109 @negative
  Scenario: 409 resourceInUse shows that another off-boarding runs and does not resend
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers problem 409 "resourceInUse"
    When in the UI I give a valid reason and confirm
    Then in the UI I see an error text that another off-boarding of P is running
    And in the UI the call was not sent again

  @AC_OFFB-19_AC10 @E109 @negative
  Scenario Outline: 403, 404, 500 and 503 show a matching error text
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers problem <code> "<type>"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the error text for <code>
    And in the UI the status of P is shown as the error answer requires

    Examples:
      | code | type                  |
      | 403  | accessDenied          |
      | 500  | internalError         |
      | 503  | dependencyUnavailable |

  @AC_OFFB-19_AC10 @E109 @negative
  Scenario Outline: 404 shows that P is gone; P leaves the list and closing goes to the list
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown from the <page>
    And the off-boarding of P answers problem 404 "resourceNotFound"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the error text for 404
    When in the UI I close the dialog
    Then in the UI I am on the participant list
    And in the UI P is not in the list

    Examples:
      | page             |
      | participant list |
      | detail page      |

  @AC_OFFB-19_AC11 @E109
  Scenario: Back in the list, P shows its current status
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "COMPLETED"
    When in the UI I give a valid reason and confirm
    And in the UI I close the dialog and return to the participant list
    Then in the UI P is shown with its status as read again from the Identity Provider

  @AC_OFFB-19_AC12 @E109
  Scenario: COMPLETED with NO_ADDRESS says that no e-mail was sent and shows the counts
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "COMPLETED" and notification "NO_ADDRESS"
    When in the UI I give a valid reason and confirm
    Then in the UI I see that no e-mail was sent and that I must inform P another way
    And in the UI I see how many credentials were revoked and how many accounts were disabled

  @AC_OFFB-19_AC13 @E109 @negative
  Scenario: 401 shows that the session has ended and leads to the login
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers problem 401 "authenticationRequired"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the text that my session has ended, without a status line for P
    And in the UI closing it leads to the login
    And in the UI the call was not sent again

  @AC_OFFB-19_AC14 @E109 @negative
  Scenario Outline: 400, 406 or an unknown answer shows the matching text and does not resend
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers "<answer>"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the error text for "<answer>"
    And in the UI P is shown with its status as read again from the Identity Provider
    And in the UI the call was not sent again

    Examples:
      | answer          |
      | 400 invalidInput |
      | 406 notAcceptable |
      | 418 no problem   |
      | 400 unknownType  |

  @AC_OFFB-19_AC15 @E109 @negative
  Scenario: No answer within 75 seconds shows the no-answer text and does not resend
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers "no answer"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the text that no answer was received
    And in the UI P is shown with its status as read again from the Identity Provider
    And in the UI the call was not sent again

  @AC_OFFB-19_AC15 @E109 @negative
  Scenario: A failed connection shows the no-answer text and does not resend
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers "connection failed"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the text that no answer was received
    And in the UI the call was not sent again

  @AC_OFFB-19_AC16 @E109 @negative
  Scenario Outline: The text for 409 invalidState follows the participant as read again
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers problem 409 "invalidState"
    And reading P again gives "<read>"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the invalid-state text for "<read>", not the problem detail

    Examples:
      | read             |
      | OFFBOARDED       |
      | isAuthority true |
      | ACTIVE           |

  @AC_OFFB-19_AC17 @E109 @negative
  Scenario: An error while P reads back as OFFBOARDING offers the repeat
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers problem 503 "dependencyUnavailable"
    And reading P again gives "OFFBOARDING"
    When in the UI I give a valid reason and confirm
    Then in the UI P is shown with status "Offboarding" and the repeat off-boarding action
    When in the UI I choose repeat off-boarding for P
    Then in the UI I see the confirmation dialog for P
    And in the UI no second call to the Offboarding service has been made before I confirm

  @AC_OFFB-19_AC18 @E109
  Scenario Outline: The advice texts of a STOPPED result follow the outcomes
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And in the UI the confirmation dialog for P is shown
    And the off-boarding of P answers 201 with result "STOPPED" and outcomes "<outcomes>"
    When in the UI I give a valid reason and confirm
    Then in the UI I see the advice "<advice>"
    And in the UI no other advice text than "<advice>" is shown

    Examples:
      | outcomes                     | advice        |
      | FAILED, FAILED               | inform        |
      | NOT_POSSIBLE, NOT_APPLICABLE | wait and retry |
      | FAILED, NOT_POSSIBLE         | both          |
