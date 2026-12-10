@ui @D102 @D129
Feature: OFFB-18 The off-boarding is started from the participant list

  @AC_OFFB-18_AC1 @D111
  Scenario: the Off-board action is offered in the list for an active participant
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the ACTIVE participant P that is not the authority
    When in the UI I open the participant list
    Then in the UI the row of P offers Off-board next to Revoke and Suspend

  @AC_OFFB-18_AC2 @D111
  Scenario: the Off-board action is offered on the detail page
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the ACTIVE participant P that is not the authority
    When in the UI I open the detail page of P from the list
    Then in the UI the page offers Off-board next to Revoke and Suspend

  @AC_OFFB-18_AC3 @AC_OFFB-18_AC5
  Scenario: choosing Off-board asks first, and cancelling does nothing
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the ACTIVE participant P that is not the authority
    When in the UI I choose Off-board for P
    Then in the UI the confirmation dialog for P is shown
    And in the UI no call to the Offboarding service has been made
    When in the UI I cancel the dialog
    Then in the UI no call to the Offboarding service has been made
    And in the UI P is shown with status Active

  @AC_OFFB-18_AC4
  Scenario: confirming sends one call with the reason and shows the result
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the ACTIVE participant P whose checks pass
    When in the UI I off-board P with the reason "Participant asked to leave the data space, case GA-2026-114."
    Then in the UI exactly one off-boarding POST for P was sent with that reason
    And in the UI the completed result is shown

  @AC_OFFB-18_AC6 @negative
  Scenario Outline: the Off-board action is not offered: <case>
    Given in the UI I am logged in as "<user>"
    And in the UI the list holds the participant P that is <case>
    When in the UI I open the participant list
    Then in the UI the row of P offers no Off-board action
    When in the UI I open the detail page of P from the list
    Then in the UI the page offers no Off-board action

    Examples:
      | user      | case                          |
      | operator1 | OFFBOARDED                    |
      | operator1 | the governance authority      |
      | operator1 | without isAuthority           |
      | notary1   | ACTIVE, seen by a NOTARY only |

  @AC_OFFB-18_AC7
  Scenario: an Offboarding participant gets the repeat action instead
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the OFFBOARDING participant P
    When in the UI I open the participant list
    Then in the UI the row of P offers repeat off-boarding and not Off-board
    When in the UI I open the detail page of P from the list
    Then in the UI the page offers repeat off-boarding and not Off-board

  @AC_OFFB-18_AC8
  Scenario: the running state is shown until the answer arrives
    Given in the UI I am logged in as "operator1"
    And in the UI the off-boarding of P answers after 8 seconds
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI the dialog says that the off-boarding of P is running
    And in the UI the result is shown once the answer arrived

  @AC_OFFB-18_AC8 @slow
  Scenario: a late answer is still awaited
    Given in the UI I am logged in as "operator1"
    And in the UI the off-boarding of P answers after 65 seconds
    When in the UI I confirm the off-boarding of P with a valid reason
    Then in the UI after 60 seconds the dialog still says that the off-boarding of P is running
    And in the UI the result is shown once the answer arrived

  @AC_OFFB-18_AC9 @negative
  Scenario Outline: the reason is mandatory: <reason>
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the ACTIVE participant P that is not the authority
    When in the UI I choose Off-board for P
    And in the UI I type the reason "<reason>" and leave the field
    Then in the UI the confirm button is disabled
    And in the UI the reason error is shown and linked to the field
    And in the UI no call to the Offboarding service has been made

    Examples:
      | reason                         |
      | (empty)                        |
      | too short                      |
      | (30 spaces)                    |

  @AC_OFFB-18_AC9
  Scenario: the repeat confirmation starts with an empty reason
    Given in the UI I am logged in as "operator1"
    And in the UI an off-boarding of P was interrupted
    When in the UI I choose repeat off-boarding for P
    Then in the UI the reason field is empty

  @AC_OFFB-18_AC10
  Scenario: while running the dialog cannot be closed and leaving asks first
    Given in the UI I am logged in as "operator1"
    And in the UI I reached the detail page of P from the participant list
    And in the UI the off-boarding of P answers after 30 seconds
    When in the UI I confirm the off-boarding of P with a valid reason
    And in the UI I press Escape and click outside the dialog
    Then in the UI the dialog is still open
    When in the UI I follow a link inside the application
    Then in the UI I am asked whether to leave and I stay
    When in the UI I use the browser's Back button
    Then in the UI I am asked whether to leave and I stay
    When in the UI I reload the page and dismiss the browser's question
    Then in the UI the browser asked before leaving

  @AC_OFFB-18_AC11 @a11y @NFR-10
  Scenario: focus is defined in every state of the dialog
    Given in the UI I am logged in as "operator1"
    And in the UI the off-boarding of P answers after 5 seconds
    When in the UI I off-board P from the list using only the keyboard
    Then in the UI while running the focus is on the dialog
    And in the UI with the result shown the focus is on its heading
    And in the UI the focus never left the open dialog
    When in the UI I close the result with the keyboard
    Then in the UI the focus is on the organisation link of P or on the list heading
