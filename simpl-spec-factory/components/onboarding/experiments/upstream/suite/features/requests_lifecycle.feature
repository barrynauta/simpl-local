@requests @D7
Feature: Onboarding request state machine: submit, request revision, approve, reject
  States IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED; every move not in the
  table answers 409 invalidState (D7). Submit answers 200 with the request (D9). Approval
  needs at least one identity attribute and creates the participant (D17).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"}], "identityAttributes": 2}
      """
    And I save identity attribute code number 1 as "IA1"
    And I save identity attribute code number 2 as "IA2"

  # ---- submit (D9) ---------------------------------------------------------------------

  @D9 @AC_SIMPL-6273_AC1 @AC_SIMPL-6273_AC2
  Scenario: Submit without rules moves IN_PROGRESS to IN_REVIEW, answers 200 with the request and sets the status time
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    And I reload the request "R1"
    And the value "TS0" is "{R1.lastStatusUpdateTimestamp}"
    # Wait so the status time differs even at whole-second precision (review SR-16).
    And 2 seconds pass
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/submit"
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "status.value" is "IN_REVIEW"
    And the response field "status.label" is "In review"
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" field "lastStatusUpdateTimestamp" differs from "{TS0}"

  @D9 @negative
  Scenario: Submit without all mandatory documents answers 400 preconditionNotMet
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/submit"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Missing mandatory documents"
    And the request "R1" has status "IN_PROGRESS"

  @D9 @D26 @OWASP-02 @negative
  Scenario Outline: Only the APPLICANT submits
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/submit"
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" has status "IN_PROGRESS"

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | other1   |

  @D6 @D9 @negative
  Scenario: Another applicant cannot submit the request
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    When applicant2 sends POST "/v1/onboardingRequests/{R1.id}/submit"
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R1" has status "IN_PROGRESS"

  @D12 @AC_SIMPL-6273_AC2
  Scenario: An upload does not change the last status update time
    Given applicant1 has an onboarding request "R1"
    And I reload the request "R1"
    And the value "TS0" is "{R1.lastStatusUpdateTimestamp}"
    When applicant1 uploads the document "Statutes" of "R1"
    Then the response status is 200
    And the request "R1" field "lastStatusUpdateTimestamp" is "{TS0}"

  # ---- the transition table (D7) -------------------------------------------------------

  @AC_SIMPL-6273_AC1 @D5 @negative
  Scenario Outline: A move the state machine does not allow answers 409 invalidState and changes nothing
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/<action>"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "<status>"

    Examples:
      | status      | user       | action          |
      | IN_PROGRESS | notary1    | approve         |
      | IN_PROGRESS | notary1    | requestRevision |
      | IN_REVIEW   | applicant1 | submit          |
      | APPROVED    | applicant1 | submit          |
      | REJECTED    | applicant1 | submit          |

  @AC_SIMPL-6273_AC1 @D5 @negative
  Scenario: The NOTARY cannot reject a request that is IN_PROGRESS
    Given applicant1 has an onboarding request "R1"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Too early {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "IN_PROGRESS"

  # ---- approve (SIMPL-5504, D17) -------------------------------------------------------

  @AC_SIMPL-5504_AC1 @D17 @D28
  Scenario: The NOTARY approves a request in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the stub journal is marked
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And the response field "status.value" is "APPROVED"
    And the response field "status.label" is "Approved"
    And the response field "participantId" is a UUID
    And the request "R1" has status "APPROVED"
    And the Identity Provider received 1 participant creation calls for "R1"
    And the Security Attributes Provider received the identity attributes of "R1"

  @D70 @D17
  Scenario: Participant creation carries the onboarding request id as idempotency key
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the stub journal is marked
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And the Identity Provider participant creation for request "R1" carried the request id as Idempotency-Key

  @AC_SIMPL-5504_AC2 @D26 @OWASP-02 @negative
  Scenario Outline: A user without the NOTARY role cannot approve
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" has status "IN_REVIEW"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |
      | other1     |

  @AC_SIMPL-5504_AC3 @AC_SIMPL-5504_AC5 @D5 @negative
  Scenario Outline: Approving a final request answers 409 and the status stays
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-5504_AC5 @negative
  Scenario Outline: No status change is possible after approval
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/<action>"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "APPROVED"

    Examples:
      | action             |
      | requestRevision    |
      | evaluateFaultRules |

  @AC_SIMPL-5504_AC5 @negative
  Scenario: An approved request cannot be rejected
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Too late {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "APPROVED"

  @AC_SIMPL-5504_AC4 @negative
  Scenario: Approving an unknown request answers 404
    When notary1 sends POST "/v1/onboardingRequests/{uuid}/approve"
    Then the response is a problem "resourceNotFound" with status 404

  @D17 @D5 @negative
  Scenario: Approving without identity attributes answers 400 preconditionNotMet and calls nothing
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with body
      """
      []
      """
    And the response status is 204
    And the stub journal is marked
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem "preconditionNotMet" with status 400
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" has no value in the field "participantId"
    And the Identity Provider received 0 participant creation calls for "R1"

  @D17 @D23 @ARCH-35 @MSV-07 @negative
  Scenario: The Identity Provider fails: the request stays IN_REVIEW and the NOTARY gets 503 or 504
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers status 503 to participant creation
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is one of 503, 504
    And the response is a problem
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" has no value in the field "participantId"

  @D17 @D23 @negative
  Scenario: Attribute assignment fails: the participant is deleted again and the request stays IN_REVIEW
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the stub journal is marked
    And the value "PID" is a random UUID
    And the Identity Provider creates the participant "{PID}" for the notary request
    And the Security Attributes Provider answers status 503 to attribute assignment
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is one of 503, 504
    And the response is a problem
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" field "participantId" is absent
    And the Identity Provider received the deletion of participant "{PID}" for the notary request

  @D17 @D23
  Scenario: After a failed approval the NOTARY approves again when the dependency is back
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers status 503 to participant creation
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    And the response status is one of 503, 504
    And WireMock mappings added by this scenario are removed for the notary retry
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And the request "R1" has status "APPROVED"

  # ---- identity attributes before the decision (SIMPL-7929, D17, D73) -------------------

  @AC_SIMPL-7929_AC1 @D17
  Scenario: The request starts with the identity attributes of its template
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response status is 200
    And the response body is a list of 2 items
    And the response list "" has an item with "code" equal to "{IA1}"
    And the response list "" has an item with "code" equal to "{IA2}"

  @AC_SIMPL-7929_AC2 @AC_SIMPL-7929_AC3 @D17
  Scenario: The NOTARY replaces the identity attributes of a request in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with body
      """
      [{"code": "{IA2}"}]
      """
    Then the response status is 204
    And notary1 sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    And the response status is 200
    And the response body is a list of 1 items
    And the response list "" has an item with "code" equal to "{IA2}"
    And the response list "" has no item with "code" equal to "{IA1}"

  @AC_SIMPL-7929_AC4 @D17
  Scenario: The NOTARY clears the identity attributes of a request in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with body
      """
      []
      """
    Then the response status is 204
    And notary1 sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    And the response body is a list of 0 items

  @AC_SIMPL-7929_AC5 @D17 @D73 @negative
  Scenario: An identity attribute code unknown to the Security Attributes Provider answers 400
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with body
      """
      [{"code": "{IA1}"}, {"code": "UNKNOWN-{RID}"}]
      """
    Then the response is a problem "invalidInput" with status 400
    And notary1 sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    And the response body is a list of 2 items

  @AC_SIMPL-7929_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without the NOTARY role cannot change the identity attributes
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When <user> sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with body
      """
      [{"code": "{IA1}"}]
      """
    Then the response is a problem "accessDenied" with status 403
    And notary1 sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    And the response body is a list of 2 items

    Examples:
      | user       |
      | applicant1 |
      | manager1   |

  @D17 @negative
  Scenario Outline: The identity attributes change only while the request is IN_REVIEW
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with body
      """
      [{"code": "{IA1}"}]
      """
    Then the response is a problem "invalidState" with status 409

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D17 @negative
  Scenario: Identity attributes of an unknown request answer 404
    When notary1 sends PUT "/v1/onboardingRequests/{uuid}/identityAttributes" with body
      """
      [{"code": "{IA1}"}]
      """
    Then the response is a problem "resourceNotFound" with status 404

  @D16 @NFR-04 @negative
  Scenario: More than 100 identity attributes in one PUT answer 400
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And a list of 101 identity attributes is saved as "MANY" for the notary request
    When notary1 sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with body
      """
      {MANY}
      """
    Then the response is a problem "invalidInput" with status 400
    # the limit, not duplicate or unknown codes, must be the reason (review SR-40)
    And the problem detail contains "100"

  # ---- reject (SIMPL-5505) -------------------------------------------------------------

  @AC_SIMPL-5505_AC1 @D28
  Scenario: The NOTARY rejects a request in review with a cause
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Statutes are not signed {RID}"}
      """
    Then the response status is 200
    And the response field "status.value" is "REJECTED"
    And the response field "status.label" is "Rejected"
    And the response field "rejectionCause" is "Statutes are not signed {RID}"
    And the request "R1" field "rejectionCause" is "Statutes are not signed {RID}"

  @AC_SIMPL-5505_AC1
  Scenario: A rejection cause of 255 characters is accepted
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "{repeat:c:255}"}
      """
    Then the response status is 200
    And the response field "status.value" is "REJECTED"

  # A cause of spaces only is refused: the decided contract checks rejectionCause after
  # trimming (CHANGES.md D36 list, D65, D7) (review SR-02 rejected).
  @AC_SIMPL-5505_AC2 @D7 @NFR-04 @negative
  Scenario Outline: A missing or invalid rejection cause answers 400 and the request stays in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" has no value in the field "rejectionCause"

    Examples:
      | body                                    |
      | {}                                      |
      | {"rejectionCause": ""}                  |
      | {"rejectionCause": "   "}               |
      | {"rejectionCause": null}                |
      | {"rejectionCause": "{repeat:c:256}"}    |

  @AC_SIMPL-5505_AC2 @negative
  Scenario: A reject call without a body answers 400
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with a JSON null body
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-5505_AC3 @D26 @OWASP-02 @negative
  Scenario Outline: A user without the NOTARY role cannot reject
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "No {RID}"}
      """
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" has status "IN_REVIEW"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |
      | other1     |

  @AC_SIMPL-5505_AC4 @AC_SIMPL-5505_AC6 @D5 @negative
  Scenario Outline: Rejecting a final request answers 409 and the status stays
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Again {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "<status>"

    Examples:
      | status   |
      | REJECTED |
      | APPROVED |

  @AC_SIMPL-5505_AC6 @negative
  Scenario Outline: No status change is possible after rejection
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/<action>"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "REJECTED"

    Examples:
      | action          |
      | approve         |
      | requestRevision |

  @AC_SIMPL-5505_AC5 @negative
  Scenario: Rejecting an unknown request answers 404
    When notary1 sends POST "/v1/onboardingRequests/{uuid}/reject" with body
      """
      {"rejectionCause": "Unknown {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  # ---- request revision (SIMPL-6270) ---------------------------------------------------

  @AC_SIMPL-6270_AC1 @D7
  Scenario: The NOTARY requests a revision: same request back to IN_PROGRESS
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "status.value" is "IN_PROGRESS"
    And the request "R1" has status "IN_PROGRESS"
    And the applicant request list of applicant1 filtered by organisation "{R1.organization}" has 1 requests

  @AC_SIMPL-6270_AC2 @negative
  Scenario: A revision of a request that is not in review answers 409
    Given applicant1 has an onboarding request "R1"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-6270_AC3 @D5 @D26 @OWASP-02 @negative
  Scenario Outline: A user without the NOTARY role cannot request a revision
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" has status "IN_REVIEW"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |

  @AC_SIMPL-6270_AC4 @D5 @negative
  Scenario Outline: A revision of a final request answers 409
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-6270_AC5 @negative
  Scenario: A revision of an unknown request answers 404
    When notary1 sends POST "/v1/onboardingRequests/{uuid}/requestRevision"
    Then the response is a problem "resourceNotFound" with status 404

  @D7 @D9
  Scenario: After a revision the applicant submits the same request again
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And the response status is 200
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/submit"
    Then the response status is 200
    And the request "R1" has status "IN_REVIEW"

  # ---- loop limit (D15) ----------------------------------------------------------------

  @D15 @Q3 @NFR-04 @negative
  Scenario: The 21st submit of one request answers 409 limitReached
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    And applicant1 submits "R1" and the notary requests a revision 20 times
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/submit"
    Then the response is a problem "limitReached" with status 409
    And the request "R1" has status "IN_PROGRESS"
