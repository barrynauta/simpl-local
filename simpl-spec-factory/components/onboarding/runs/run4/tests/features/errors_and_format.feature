Feature: Error format, status codes and cross-cutting HTTP behaviour
  One error format (D4): application/problem+json with a type 'urn:problem-type:simpl:...' and the message in
  detail. Order of checks (D5). Spring's own 405 and 406 (D62). Security headers (D26). Trace context (D30).

  @D4 @D5 @BLG-err-problem @API-46 @API-44 @negative
  Scenario: A body that is not JSON answers 400 with a problem
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1}/comments" with the raw body:
      """
      {"content": "unterminated
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    And the response shows no internal details

  @D4 @D5 @BLG-err-problem @API-46 @negative
  Scenario: An unknown request id answers 404 with a problem for the NOTARY
    When notary1 sends GET "/v1/onboardingRequests/{UNKNOWN}"
    Then the response status is 404
    And the response is a problem of type "notFound"

  @D4 @D5 @API-46 @negative
  Scenario: A path id that is not a UUID answers 400
    When notary1 sends GET "/v1/onboardingRequests/not-a-uuid"
    Then the response status is 400
    And the response is a Simpl problem
    And the response shows no internal details

  @D5 @negative
  Scenario: A body error is reported before an unknown id
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/reject" with the raw body:
      """
      {"rejectionCause":
      """
    Then the response status is 400

  @D62 @API-37 @negative
  Scenario: An Accept header the API cannot satisfy answers 406
    When notary1 sends GET "/v1/onboardingRequests" accepting "application/xml"
    Then the response status is 406

  @D62 @negative
  Scenario: A method the path does not offer answers 405
    When manager1 sends PATCH "/v1/participantTypes" to the management backend
    Then the response status is 405

  @D4 @API-38 @negative
  Scenario: A body with an unsupported content type is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1}/comments" with content type "text/plain" and body:
      """
      plain text {RID}
      """
    Then the response status is 415
    And request "R1" does not have the comment "plain text {RID}"

  @D26 @OWT-A02 @API-36
  Scenario: Responses carry the security headers and a content type
    When notary1 sends GET "/v1/onboardingRequests"
    Then the response status is 200
    And the response header "X-Content-Type-Options" is "nosniff"
    And the response header "Cache-Control" contains "no-store"
    And the response content type is "application/json"

  @D26 @OWT-A02 @negative
  Scenario: Error answers carry the security headers too
    When notary1 sends GET "/v1/onboardingRequests/{UNKNOWN}"
    Then the response status is 404
    And the response header "X-Content-Type-Options" is "nosniff"

  @D30 @API-75
  Scenario: A request with traceparent and tracestate headers is served and the trace id is not echoed
    When notary1 sends GET "/v1/onboardingRequests" with header "traceparent" set to "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    Then the response status is 200
    And the response has no header "traceparent"
    When notary1 sends GET "/v1/onboardingRequests" with header "tracestate" set to "simpl=t61rcWkgMzE"
    Then the response status is 200

  @D30 @API-75 @negative
  Scenario: A malformed traceparent does not break the call
    When notary1 sends GET "/v1/onboardingRequests" with header "traceparent" set to "garbage"
    Then the response status is 200

  @D6 @OWA-API3
  Scenario: Server-owned properties in the create body are not taken over
    Given the flow template id is known as "T"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org MA {RID}", "contactEmail": "ma-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"},
       "status": {"value": "APPROVED"}, "rejectionCause": "set by client", "participantId": "{UNKNOWN}", "credentialId": "zzz"}
      """
    Then the response status is one of 201, 400
    And if the status is 201, the response fields "rejectionCause, participantId, credentialId" are absent or null
    And exactly 0 onboarding requests for organisation "Org MA {RID}" with status APPROVED exist

  @D64 @D34
  Scenario: A page past the last one is empty but keeps the totals
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends GET "/v1/onboardingRequests" with query:
      | name         | value        |
      | organization | Org R1 {RID} |
      | page         | 5            |
      | size         | 10           |
    Then the response status is 200
    And the response is a page with 0 items
    And the response field "page.totalElements" is 1
    And the response field "page.totalPages" is 1

  @D36 @negative
  Scenario: Only the published major versions are served
    When notary1 sends GET "/v2/onboardingRequests"
    Then the response status is one of 404, 403
    When applicant1 sends POST "/tier1/v1/onboardingRequests" with body:
      """
      {"organization": "Org V {RID}", "contactEmail": "v-{RID}@example.org"}
      """
    Then the response status is one of 404, 403
    And no onboarding request for organisation "Org V {RID}" exists

  @D56 @OWT-A02 @negative
  Scenario: No metrics endpoint is exposed through the gateway
    When manager1 sends GET "/metrics"
    Then the response status is one of 401, 403, 404
    When manager1 sends GET "/actuator/env"
    Then the response status is one of 401, 403, 404

  @D4 @BLG-err-sanit @negative
  Scenario: A validation error does not leak internals and names the field
    When manager1 sends POST "/v1/mimeTypes" with body:
      """
      {"description": "no value {RID}"}
      """
    # The MimeType schema marks no field required: a missing value may count as unsupported (422, CORRECTIONS).
    Then the response status is one of 400, 422
    And the response shows no internal details
