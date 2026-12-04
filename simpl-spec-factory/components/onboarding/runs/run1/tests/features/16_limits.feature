Feature: Limits per applicant and per request
  At most 10 requests per applicant and 20 submits per request; beyond a limit a
  defined 409 limitReached, never a crash (D15, Q3).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @D15 @Q3 @negative @NFR-04 @OWA-API8
  Scenario: The eleventh request of an applicant answers 409 limitReached and is not stored
    Given a throwaway user "U1" without roles
    When "U1" creates onboarding requests until one is refused
    Then the response is a problem "limitReached" with status 409
    And "U1" holds 10 onboarding requests
    And no onboarding request with the organisation of "L11" exists

  @D15 @Q3 @negative @NFR-04
  Scenario: The twenty-first submit of a request answers 409 limitReached
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    And "applicant1" submits "R1" 20 times with a revision in between
    When "applicant1" submits "R1"
    Then the response is a problem "limitReached" with status 409
    And "R1" has the status "IN_PROGRESS"
