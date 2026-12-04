Feature: Submitting, reviewing and deciding an onboarding request
  Submit, requestRevision, approve and reject, and the state machine (D7, D8, D9, D15,
  D17, D70). Wrong-state calls answer 409 invalidState (D5 replaces 400).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ submit

  @AC_SIMPL-10821_AC1 @D9 @D7
  Scenario: Submitting a request without rules moves it to IN_REVIEW and answers 200 with the request (D9)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "id" is "{REQ}"
    And the response field "status.value" is "IN_REVIEW"
    And the onboarding request status is "IN_REVIEW"

  @D9 @negative
  Scenario: Submitting without all mandatory documents answers 400 preconditionNotMet (D9)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Missing mandatory documents"
    And the onboarding request status is "IN_PROGRESS"

  @AC_SIMPL-7924_AC1 @D8 @D9
  Scenario: Submitting with a rule on an uploaded document moves the request to EVALUATING (D8)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active presence check rule "presence" on "Document A" with required true and auto approval false
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "presence" on the document "Document A" is "SUCCESS"

  @AC_SIMPL-7924_AC2 @AC_SIMPL-10820_AC1 @D8 @D9
  Scenario: Resubmitting after a return for correction with an updated document re-runs the rules (D8, D9 answers 200)
    Given the onboarding procedure template for "DATA_PROVIDER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |
    And the template for "DATA_PROVIDER" has an active presence check rule "needsB" on "Document B" with required true and auto approval false
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_PROGRESS"
    And "applicant1" has uploaded a valid file to the document "Document B"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "needsB" on the document "Document B" is "SUCCESS"

  @AC_SIMPL-10820_AC2 @D8 @D9
  Scenario: Resubmitting re-runs a rule that ended in FAULT (D8)
    Given the onboarding procedure template for "DATA_PROVIDER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |
    And the template for "DATA_PROVIDER" has an active presence check rule "needsB" on "Document B" with required true and auto approval false
    And the template for "DATA_PROVIDER" has an active content check rule "content" on "Document A" with required false and auto approval false, and the validation service answers "an error"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_PROGRESS"
    And the rule execution of "content" on the document "Document A" is "FAULT"
    And the validation service now answers "SUCCESS" for the rule "content"
    And "applicant1" has uploaded a valid file to the document "Document B"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "content" on the document "Document A" is "SUCCESS"

  @AC_SIMPL-7924_AC2 @D8 @D9
  Scenario: Resubmitting re-runs a SUCCESS rule whose document changed (D8)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active content check rule "content" on "Document A" with required false and auto approval false, and the validation service answers "SUCCESS"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "content" on the document "Document A" is "SUCCESS"
    And the NOTARY has requested a revision
    And the validation service now answers "REJECTED" for the rule "content"
    And "applicant1" has uploaded a valid file to the document "Document A"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "content" on the document "Document A" is "REJECTED"

  @D8 @D9
  Scenario: Resubmitting re-runs a required rule that was REJECTED even without a changed document (D8)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active content check rule "hard" on "Document A" with required true and auto approval false, and the validation service answers "REJECTED"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_PROGRESS"
    And the rule execution of "hard" on the document "Document A" is "REJECTED"
    And the validation service now answers "SUCCESS" for the rule "hard"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "hard" on the document "Document A" is "SUCCESS"

  @AC_SIMPL-10820_AC3 @D8 @D9
  Scenario: Resubmitting with every rule SUCCESS and no document changed goes straight to IN_REVIEW (D8)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active presence check rule "presence" on "Document A" with required true and auto approval false
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And the NOTARY has requested a revision
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"

  @AC_SIMPL-7924_AC3 @AC_SIMPL-10820_AC4 @AC_SIMPL-10821_AC2 @D7 @D5 @negative
  Scenario Outline: Submitting a request that is not IN_PROGRESS answers 409 'Operation not permitted' (D5 replaces 400)
    Given "applicant1" has an onboarding request in status "<status>"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response is a problem "invalidState" with status 409
    And the onboarding request status is "<status>"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @AC_SIMPL-7924_AC3 @D7 @negative
  Scenario: Submitting a request that is EVALUATING answers 409 (D7)
    Given "applicant1" has an onboarding request in status "EVALUATING"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response is a problem "invalidState" with status 409

  @D6 @negative
  Scenario: Submitting another applicant's request answers 404 (D6)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant2" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response is a problem "resourceNotFound" with status 404
    And the onboarding request status is "IN_PROGRESS"

  @D15 @Q3 @NFR-04 @negative
  Scenario: The 21st submit of one request answers 409 limitReached (D15)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And the onboarding request has been submitted 20 times
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response is a problem "limitReached" with status 409
    And the onboarding request status is "IN_PROGRESS"

  @AC_SIMPL-7924_AC4 @D8
  Scenario: A disabled rule is not linked to the new request (D8 snapshot)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an inactive presence check rule "disabled" on "Document A"
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"
    And the document "Document A" has no rule execution

  @D8
  Scenario: A rule that is not yet valid is not linked to the new request (D8 snapshot)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active presence check rule "future" on "Document A" that is valid only from tomorrow
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response field "status.value" is "IN_REVIEW"
    And the document "Document A" has no rule execution

  @AC_SIMPL-24263_AC1 @D8
  Scenario: A rule added after the request was created does not touch it (D8 snapshot)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And the template for "DATA_PROVIDER" has an active presence check rule "late" on "Document A" with required true and auto approval false
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response field "status.value" is "IN_REVIEW"
    And the document "Document A" has no rule execution

  # ------------------------------------------------------------------ revision

  @AC_SIMPL-6270_AC1 @D7
  Scenario: The NOTARY requests a revision of a request IN_REVIEW
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/requestRevision"
    Then the response status is 200
    And the onboarding request status is "IN_PROGRESS"

  @AC_SIMPL-6270_AC2 @AC_SIMPL-6270_AC4 @D7 @D5 @negative
  Scenario Outline: A revision of a request that is not IN_REVIEW answers 409 (D5 replaces 400)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/requestRevision"
    Then the response is a problem "invalidState" with status 409
    And the onboarding request status is "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @AC_SIMPL-6270_AC3 @D5 @OWASP-02 @negative
  Scenario: A user without NOTARY cannot request a revision (D5 reads 401 as 403)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/requestRevision"
    Then the response is a problem "accessDenied" with status 403
    And the onboarding request status is "IN_REVIEW"

  @AC_SIMPL-6270_AC5 @D5 @negative
  Scenario: A revision of an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UNKNOWN}/requestRevision"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ approve

  @AC_SIMPL-5504_AC1 @D17 @D70 @E6
  Scenario: The NOTARY approves a request IN_REVIEW; the participant is created with an idempotency key (D17, D70)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response status is 200
    And the onboarding request status is "APPROVED"
    And the participant id of the onboarding request is kept
    And the Identity Provider received a participant creation for the onboarding request with the Idempotency-Key header
    And the Security Attributes Provider received the identity attributes for the participant

  @AC_SIMPL-5504_AC2 @D26 @OWASP-02 @negative
  Scenario Outline: A user without NOTARY cannot approve
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "<user>" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "accessDenied" with status 403
    And the onboarding request status is "IN_REVIEW"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |

  @AC_SIMPL-5504_AC3 @AC_SIMPL-5504_AC5 @D7 @D5 @negative
  Scenario Outline: Approving a final request answers 409 and nothing changes (D7)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "invalidState" with status 409
    And the onboarding request status is "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @D7 @negative
  Scenario: Approving a request IN_PROGRESS answers 409 (D7)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "invalidState" with status 409
    And the Identity Provider received no participant creation for the onboarding request

  @AC_SIMPL-5504_AC4 @D5 @negative
  Scenario: Approving an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UNKNOWN}/approve"
    Then the response is a problem "resourceNotFound" with status 404

  @D17 @D5 @negative
  Scenario: Approving a request without identity attributes answers 400 preconditionNotMet (D17)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the NOTARY has set the identity attributes of the onboarding request to ""
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "preconditionNotMet" with status 400
    And the onboarding request status is "IN_REVIEW"
    And the Identity Provider received no participant creation for the onboarding request

  @D17 @D23 @OWA-API10 @negative
  Scenario: When the Identity Provider fails, the request stays IN_REVIEW and the NOTARY gets 503 (D17, D23)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the Identity Provider stub answers "POST /idp/participants" with status 500
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the onboarding request status is "IN_REVIEW"

  @D17 @D23 @negative
  Scenario: When the Identity Provider times out, the NOTARY gets 504 (D17, D23)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the Identity Provider stub answers "POST /idp/participants" after 20 seconds
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "dependencyTimeout" with status 504
    And the onboarding request status is "IN_REVIEW"

  @D17 @D70 @OWA-API10 @negative
  Scenario: When the Security Attributes Provider fails, the participant is deleted again (D17, D70 compensation)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the Security Attributes Provider stub answers "PUT /sap/participants/.*/identityAttributes" with status 500
    And the stub journal of the Identity Provider is noted
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the onboarding request status is "IN_REVIEW"
    And the Identity Provider received a participant creation for the onboarding request with the Idempotency-Key header
    And the Identity Provider received a new deletion of the participant that was sent to the Security Attributes Provider

  @D17 @D70 @OWA-API10
  Scenario: A repeated approval after a failure uses the same idempotency key (D70)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the Security Attributes Provider stub answers "PUT /sap/participants/.*/identityAttributes" with status 500
    And "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    And the onboarding request status is "IN_REVIEW"
    When the stub mappings of this scenario are removed
    And "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response status is 200
    And the onboarding request status is "APPROVED"
    And the Identity Provider received a participant creation for the onboarding request with the Idempotency-Key header

  @D17 @OWA-API10 @negative
  Scenario: An invalid answer of the Identity Provider is not accepted (D17, OWA-API10)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the Identity Provider stub answers "POST /idp/participants" with this body:
      """
      {"unexpected": true}
      """
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response status is 503
    And the onboarding request status is "IN_REVIEW"

  # ------------------------------------------------------------------ reject

  @AC_SIMPL-5505_AC1 @D7
  Scenario: The NOTARY rejects a request IN_REVIEW with a cause
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/reject" with body:
      """
      {"rejectionCause": "Company register extract is missing {RID}"}
      """
    Then the response status is 200
    And the onboarding request status is "REJECTED"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "rejectionCause" is "Company register extract is missing {RID}"
    And the response field "status.label" is "Rejected"

  @AC_SIMPL-5505_AC2 @D7 @negative
  Scenario Outline: A missing or invalid rejection cause answers 400 (D7)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/reject" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the onboarding request status is "IN_REVIEW"

    Examples:
      | body                                  |
      | {}                                    |
      | {"rejectionCause": ""}                |
      | {"rejectionCause": "{LONG:256}"}      |

  @AC_SIMPL-5505_AC2 @D7 @negative
  Scenario: A JSON null body for reject answers 400 (D7)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/reject" with a JSON null body
    Then the response is a problem "invalidInput" with status 400
    And the onboarding request status is "IN_REVIEW"

  @AC_SIMPL-5505_AC3 @D26 @OWASP-02 @negative
  Scenario: A user without NOTARY cannot reject
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/reject" with body:
      """
      {"rejectionCause": "Self rejection {RID}"}
      """
    Then the response is a problem "accessDenied" with status 403
    And the onboarding request status is "IN_REVIEW"

  @AC_SIMPL-5505_AC4 @AC_SIMPL-5505_AC6 @D7 @D5 @negative
  Scenario Outline: Rejecting a final request answers 409 and nothing changes (D7)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/reject" with body:
      """
      {"rejectionCause": "Too late {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the onboarding request status is "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @D7 @D5 @negative
  Scenario Outline: Rejecting a request that is not IN_REVIEW answers 409 and nothing changes (D7)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/reject" with body:
      """
      {"rejectionCause": "Too early {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the onboarding request status is "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |

  @AC_SIMPL-5505_AC5 @D5 @negative
  Scenario: Rejecting an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UNKNOWN}/reject" with body:
      """
      {"rejectionCause": "Unknown {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ state machine

  @AC_SIMPL-6273_AC1 @D7
  Scenario: A full cycle follows the state machine: submit, revision, resubmit, approve (D7)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/requestRevision"
    Then the onboarding request status is "IN_PROGRESS"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the onboarding request status is "APPROVED"

  @AC_SIMPL-6273_AC1 @D7 @negative
  Scenario Outline: The NOTARY cannot change a request in EVALUATING (D7)
    Given "applicant1" has an onboarding request in status "EVALUATING"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/<action>"
    Then the response is a problem "invalidState" with status 409

    Examples:
      | action          |
      | approve         |
      | requestRevision |
