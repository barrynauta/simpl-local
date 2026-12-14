@ui @D102 @D129
Feature: OFFB-27 A forced off-boarding is requested and confirmed in the participant list

  @AC_OFFB-27_AC1
  Scenario Outline: the forced request is offered only when nothing failed: <checks>
    Given in the UI I am logged in as "operator1"
    When in the UI I off-board P and the attempt stops with <checks>
    Then in the UI the action Request forced off-boarding is <shown>

    Examples:
      | checks                       | shown     |
      | only NOT_POSSIBLE checks     | shown     |
      | only FAILED checks           | not shown |
      | one FAILED, one NOT_POSSIBLE | not shown |

  @AC_OFFB-27_AC2
  Scenario: the request dialog asks for a reason and sends one request
    Given in the UI I am logged in as "operator1"
    And in the UI the off-boarding of P stopped because the contract check was not possible
    When in the UI I choose Request forced off-boarding
    Then in the UI the dialog shows the checks that could not be performed and that a second operator must confirm
    And in the UI Send request is disabled until the reason has 20 to 2000 characters
    When in the UI I cancel the dialog
    Then in the UI no forced request was sent
    When in the UI I send a forced request for P with a valid reason
    Then in the UI exactly one forced request was sent
    And in the UI I see that the request waits for a second operator and until when

  @AC_OFFB-27_AC3
  Scenario: a pending request shows on the detail page and replaces Off-board
    Given in the UI "operator1" has requested a forced off-boarding of P
    And in the UI I am logged in as "operator2"
    When in the UI I open the detail page of P from the list
    Then in the UI the status field says that a forced off-boarding waits for confirmation
    And in the UI the page offers Review forced off-boarding and not Off-board

  @AC_OFFB-27_AC4 @AC_OFFB-27_AC6
  Scenario: the second operator reviews, confirms and sees the forced result
    Given in the UI "operator1" has requested a forced off-boarding of P
    And in the UI I am logged in as "operator2"
    When in the UI I choose Review forced off-boarding for P
    Then in the UI the review shows requester, time, reason, expiry and the checks that could not be performed
    When in the UI I confirm the forced off-boarding
    Then in the UI exactly one confirmation was sent
    And in the UI the forced result shows reason, both operators, checks, counts and the e-mail state
    And in the UI P is shown with status Offboarded

  @AC_OFFB-27_AC4
  Scenario: the second operator can cancel or close
    Given in the UI "operator1" has requested a forced off-boarding of P
    And in the UI I am logged in as "operator2"
    When in the UI I choose Review forced off-boarding for P
    And in the UI I close the dialog
    Then in the UI no confirmation and no cancellation was sent
    When in the UI I choose Review forced off-boarding for P
    And in the UI I choose Cancel request
    Then in the UI exactly one cancellation was sent

  @AC_OFFB-27_AC5 @negative
  Scenario: the requester cannot confirm
    Given in the UI "operator1" has requested a forced off-boarding of P
    And in the UI I am logged in as "operator1"
    When in the UI I choose Review forced off-boarding for P
    Then in the UI the dialog says that another operator must confirm and has no confirm button
    And in the UI I can cancel my request or close the dialog

  @AC_OFFB-27_AC7 @negative
  Scenario Outline: <action> is refused with <type>
    Given in the UI "operator1" has requested a forced off-boarding of P
    And in the UI I am logged in as "operator2"
    And in the UI the <action> of the request answers 409 "<type>"
    When in the UI I choose to <action> the forced request of P
    Then in the UI the error text for "<type>" is shown
    And in the UI P is shown with the status read again
    And in the UI the <action> call was sent only once

    Examples:
      | action  | type          |
      | confirm | sameOperator  |
      | confirm | invalidState  |
      | confirm | resourceInUse |
      | cancel  | invalidState  |
