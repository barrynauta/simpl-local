@ui @D102 @D129
Feature: OFFB-19 The result of an off-boarding attempt is shown

  Background:
    Given in the UI I am logged in as "operator1"

  @AC_OFFB-19_AC1 @AC_OFFB-19_AC11
  Scenario: completed
    When in the UI I off-board P and the result is COMPLETED
    Then in the UI the completed text is shown
    And in the UI P is shown with status Offboarded
    When in the UI I return to the participant list
    Then in the UI the row of P shows status Offboarded

  @AC_OFFB-19_AC2 @AC_OFFB-19_AC11
  Scenario: stopped because of active agreements
    When in the UI I off-board P whose contract check finds 2 active items
    Then in the UI the stopped text is shown
    And in the UI the contract check is shown as failed with 2 active items
    And in the UI P is shown with status Active

  @AC_OFFB-19_AC3
  Scenario: a check that could not be performed looks different from a failed one
    When in the UI I off-board P whose contract check is NOT_POSSIBLE
    Then in the UI the contract check is shown as not possible, not as failed

  @AC_OFFB-19_AC4
  Scenario: two failed checks are shown together
    When in the UI I off-board P with 2 active agreements and 3 active resource descriptions
    Then in the UI both failed checks are shown with the counts 2 and 3

  @AC_OFFB-19_AC5
  Scenario: interrupted
    When in the UI I off-board P and a revocation fails
    Then in the UI the interrupted text is shown
    And in the UI P is shown with status Offboarding and the repeat off-boarding action

  @AC_OFFB-19_AC6
  Scenario: the repeat asks again and shows the new result
    Given in the UI an off-boarding of P was interrupted
    When in the UI I choose repeat off-boarding for P
    Then in the UI the confirmation dialog for P is shown
    And in the UI no further call to the Offboarding service has been made
    When in the UI I confirm with a valid reason
    Then in the UI one more off-boarding POST for P was sent
    And in the UI the completed text is shown

  @AC_OFFB-19_AC7
  Scenario: a check that does not apply is not shown as a problem
    When in the UI I off-board the consumer P whose contract check finds 1 active item
    Then in the UI the resource description check is shown neither as failed nor as not possible

  @AC_OFFB-19_AC8 @AC_OFFB-19_AC16 @negative
  Scenario Outline: refused with invalidState, participant read again as <read>
    Given in the UI the off-boarding of P answers 409 "invalidState" and P is then read as <read>
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the error text for <read> is shown, not the detail of the problem
    And in the UI P is shown with the status that was read

    Examples:
      | read                     |
      | OFFBOARDED               |
      | the governance authority |
      | ACTIVE                   |

  @AC_OFFB-19_AC9 @negative
  Scenario: another off-boarding is running
    Given in the UI the off-boarding of P answers 409 "resourceInUse"
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the text that another off-boarding is running is shown
    And in the UI the off-boarding POST for P was sent only once

  @AC_OFFB-19_AC10 @negative
  Scenario Outline: error answer <code> <type>
    Given in the UI the off-boarding of P answers <code> "<type>"
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the error text for "<type>" is shown
    And in the UI P is shown with the status read again

    Examples:
      | code | type                  |
      | 403  | accessDenied          |
      | 500  | internalError         |
      | 503  | dependencyUnavailable |

  @AC_OFFB-19_AC10 @negative
  Scenario: the participant no longer exists
    Given in the UI the off-boarding of P answers 404 "resourceNotFound"
    And in the UI I started from the detail page of P
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the error text for "resourceNotFound" is shown
    When in the UI I close the error
    Then in the UI the participant list is shown without P

  @AC_OFFB-19_AC12
  Scenario: completed without an e-mail address
    When in the UI I off-board P, who has no e-mail address, 2 credentials and 1 account
    Then in the UI I am told that no e-mail was sent and that P must be informed another way
    And in the UI the counts 2 revoked credentials and 1 disabled account are shown

  @AC_OFFB-19_AC13 @negative
  Scenario: the session has ended
    Given in the UI the off-boarding of P answers 401 "authenticationRequired"
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the session ended text is shown without a status line for P
    When in the UI I close the error
    Then in the UI the Keycloak login page is shown
    And in the UI the off-boarding POST for P was sent only once

  @AC_OFFB-19_AC14 @negative
  Scenario Outline: <code> with <body> shows the <text> text
    Given in the UI the off-boarding of P answers <code> with <body>
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the <text> text is shown
    And in the UI P is shown with the status read again
    And in the UI the off-boarding POST for P was sent only once

    Examples:
      | code | body                       | text                       |
      | 400  | problem type invalidInput  | invalid input              |
      | 406  | problem type notAcceptable | format cannot be answered  |
      | 400  | problem type internalError | unexpected answer          |
      | 418  | no problem body            | unexpected answer          |

  @AC_OFFB-19_AC15 @negative @slow
  Scenario Outline: no answer: <case>
    Given in the UI the off-boarding of P <case>
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI within 80 seconds the no answer text is shown
    And in the UI P is shown with the status read again
    And in the UI the off-boarding POST for P was sent only once

    Examples:
      | case                         |
      | gets no answer for 80 seconds |
      | loses the connection         |

  @AC_OFFB-19_AC17
  Scenario: after an error the participant turns out to be Offboarding
    Given in the UI the off-boarding of P answers 500 "internalError" and P is then read as OFFBOARDING
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the error state shows P as Offboarding and offers repeat off-boarding
    When in the UI I choose repeat off-boarding in the dialog
    Then in the UI the repeat confirmation is shown and no further call was made

  @AC_OFFB-19_AC18
  Scenario Outline: the what next text follows the outcomes: <checks>
    When in the UI I off-board P and the attempt stops with <checks>
    Then in the UI the what next text shown is <text>

    Examples:
      | checks                       | text                        |
      | only FAILED checks           | inform the participant only |
      | only NOT_POSSIBLE checks     | wait and try again only     |
      | one FAILED, one NOT_POSSIBLE | both texts                  |
