Feature: Deleting onboarding requests and applicant accounts
  The applicant deletes its open requests, the NOTARY deletes decided ones (D13).
  DELETE /user removes the applicant's open requests and account in the background.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-31515_AC1 @D13
  Scenario Outline: The applicant deletes its own request in <status>, with its documents and comments
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And "<commenter>" adds the comment "Before deletion {RID}" to "R1"
    When "applicant1" deletes the onboarding request "R1"
    Then the response status is 204
    And the onboarding request "R1" no longer exists
    And no onboarding request with the organisation of "R1" exists

    Examples:
      | status      | commenter  |
      | IN_PROGRESS | applicant1 |
      | IN_REVIEW   | notary1    |

  @AC_SIMPL-31515_AC2 @AC_SIMPL-31515_AC3 @D13 @negative
  Scenario Outline: The applicant cannot delete a decided request: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" deletes the onboarding request "R1"
    Then the response is a problem "invalidState" with status 409
    And the onboarding request "R1" still exists

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31515_AC4 @D6 @negative @OWA-API3
  Scenario: Another applicant's request answers 404 and is not deleted
    Given "applicant1" has created the onboarding request "R1"
    When "applicant2" deletes the onboarding request "R1"
    Then the response is a problem "resourceNotFound" with status 404
    And the onboarding request "R1" still exists

  @AC_SIMPL-31515_AC5 @AC_SIMPL-31514_AC4 @D5 @negative
  Scenario Outline: Deleting an unknown request answers 404 for <user>
    When "<user>" sends DELETE "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | user       |
      | applicant1 |
      | notary1    |

  @AC_SIMPL-31514_AC1 @AC_SIMPL-31514_AC2 @D13
  Scenario Outline: The NOTARY deletes a decided request: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" deletes the onboarding request "R1"
    Then the response status is 204
    And the onboarding request "R1" no longer exists
    And no onboarding request with the organisation of "R1" exists

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31514_AC3 @D13 @negative
  Scenario Outline: The NOTARY cannot delete an open request: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" deletes the onboarding request "R1"
    Then the response is a problem "invalidState" with status 409
    And the onboarding request "R1" still exists

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @D13 @D15
  Scenario: A deleted request frees its organisation name and its place in the limit
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" deletes the onboarding request "R1"
    When "applicant1" creates the onboarding request "R2" with the organisation "{ORG:R1}"
    Then the response status is 201

  # ------------------------------------------------------------------ account deletion

  @D13 @E1
  Scenario: DELETE /user answers 204; open requests and the account go, decided requests stay
    Given a throwaway user "U1" without roles
    And "U1" has created the onboarding request "R1"
    And "U1" has an onboarding request "R2" in status "REJECTED"
    And "U1" has an onboarding request "R3" in status "IN_REVIEW"
    When "U1" deletes their account
    Then the response status is 204
    And the onboarding request "R1" is deleted within the account deletion time
    And the onboarding request "R3" is deleted within the account deletion time
    And the account of "U1" is deleted within the account deletion time
    And the onboarding request "R2" still exists

  @D13 @D26 @negative
  Scenario: Only an APPLICANT may delete its account
    When "notary1" sends DELETE "/tier1/v2/user"
    Then the response is a problem "accessDenied" with status 403

  @wip @AC_SIMPL-10115_AC1 @AC_SIMPL-10115_AC2 @AC_SIMPL-24269_AC1 @AC_SIMPL-24269_AC2 @D13
  Scenario: The retention job deletes rejected requests after the retention period
    # The retention period stays P30D in the build profile, so a run cannot observe the job.
    Given a throwaway user "U1" without roles
    And "U1" has an onboarding request "R1" in status "REJECTED"
    And "U1" has created the onboarding request "R2"
    Then the onboarding request "R1" is deleted within the account deletion time
    And the onboarding request "R2" still exists
