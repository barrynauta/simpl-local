Feature: Onboarding procedure templates
  The T2IAA_M user manages one template per participant type (D21). The scenarios use the participant type
  APPLICATION_PROVIDER as a scratch type: they delete its template and create it again. Document templates are
  managed inside the template body.

  Background:
    Given the participant type APPLICATION_PROVIDER is known as "PT"
    And the MIME type "application/pdf" is known as "M"

  @AC_SIMPL-5114_AC4 @AC_SIMPL-8410_AC1 @AC_SIMPL-9745_AC1 @AC_SIMPL-18235_AC1 @AC_SIMPL-20532_AC1 @D21 @D32
  Scenario: The T2IAA_M user creates a template with named and typed document templates
    Given no scratch template exists
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 6, "expirationTimeframeTimeUnit": "YEAR",
       "applicationInstructions": "Upload your statutes {RID}",
       "documentTemplates": [{"name": "OB-test-A", "description": "Statutes", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "expirationTimeframe" is 6
    And the response field "expirationTimeframeTimeUnit" is "YEAR"
    And the response field "applicationInstructions" is "Upload your statutes {RID}"
    And the response field "documentTemplates[0].name" is "OB-test-A"
    And the response field "documentTemplates[0].type" is "UPLOAD"
    And I remember the response field "id" as "NEW"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{NEW}"
    Then the response status is 200
    And the response field "documentTemplates[0].name" is "OB-test-A"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"

  @AC_SIMPL-5114_AC1 @AC_SIMPL-8410_AC3 @AC_SIMPL-9745_AC3 @D21
  Scenario: The T2IAA_M user reads a template with its document names, timeframe and unit
    Given a scratch template exists
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the response status is 200
    And the response field "id" is "{STPL}"
    And the response field "participantType.value" is "APPLICATION_PROVIDER"
    And the list "documentTemplates" of the response has an item whose "name" is "OB-test-A"
    And the list "documentTemplates" of the response has an item whose "name" is "OB-test-B"
    And the response field "expirationTimeframe" is 10
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @AC_SIMPL-5114_AC2 @AC_SIMPL-8410_AC2 @AC_SIMPL-9745_AC2 @AC_SIMPL-18235_AC3 @AC_SIMPL-20532_AC4 @D21
  Scenario: The T2IAA_M user updates a template, renames a document template and adds one
    Given a scratch template exists
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch updated {RID}", "expirationTimeframe": 48, "expirationTimeframeTimeUnit": "HOUR",
       "applicationInstructions": "New instructions {RID}",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A2", "description": "renamed", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "kept", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"name": "OB-test-C", "description": "new", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the response field "expirationTimeframe" is 48
    And the response field "expirationTimeframeTimeUnit" is "HOUR"
    And the response field "applicationInstructions" is "New instructions {RID}"
    And the response field "documentTemplates" has 3 items
    And the list "documentTemplates" of the response has an item whose "name" is "OB-test-A2"
    And the list "documentTemplates" of the response has an item whose "name" is "OB-test-C"
    And the list "documentTemplates" of the response has an item whose "type" is "UPLOAD"

  @AC_SIMPL-5114_AC3 @D21 @D36
  Scenario: The T2IAA_M user deletes an unused template
    Given a scratch template exists
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{STPL}"
    Then the response status is 204
    # CORRECTIONS.md keeps 204 for an unknown template; D5 and D21 say 404. Both are accepted (COVERAGE question).
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the response status is one of 204, 404
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the list "." of the response has no item whose "id" is "{STPL}"

  @AC_SIMPL-5114_AC5 @D21
  Scenario: The T2IAA_M user lists all templates with their ids
    Given a scratch template exists
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the list "." of the response has an item whose "id" is "{STPL}"
    And the list "." of the response has an item whose "participantType.value" is "APPLICATION_PROVIDER"

  @AC_SIMPL-24290_AC1 @D14
  Scenario: An applicant lists the templates to pick one for a new request
    Given a scratch template exists
    When applicant1 sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the list "." of the response has an item whose "id" is "{STPL}"

  @D21 @negative
  Scenario: A second template for the same participant type is refused
    Given a scratch template exists
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Second {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"name": "OB-test-A", "description": "x", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 409
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the list "." of the response has no item whose "description" is "Second {RID}"

  @D21 @negative
  Scenario: A template that an onboarding request references cannot be deleted
    Given applicant1 has an onboarding request "R1"
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{TPL}"
    Then the response status is 409
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{TPL}"
    Then the response status is 200

  @AC_SIMPL-18235_AC2 @D57
  Scenario: A template created with empty application instructions keeps them empty
    Given no scratch template exists
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Empty instr {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "",
       "documentTemplates": [{"name": "OB-test-A", "description": "x", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 201
    And the response field "applicationInstructions" is empty

  @AC_SIMPL-18235_AC4 @D57
  Scenario: Updating a template with empty application instructions empties them
    Given a scratch template exists
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "b", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the response field "applicationInstructions" is empty

  @AC_SIMPL-18235_AC5 @D21 @negative
  Scenario: Application instructions longer than 2000 characters are refused
    Given the flow template is prepared with application instructions "Keep me {RID}"
    When manager1 updates the flow template with application instructions of 2001 characters
    Then the response status is 400
    And the response is a problem of type "badRequest"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{TPL}"
    Then the response field "applicationInstructions" is "Keep me {RID}"

  @D21
  Scenario: Application instructions of exactly 2000 characters are accepted
    Given the flow template is prepared
    When manager1 updates the flow template with application instructions of 2000 characters
    Then the response status is 200

  @D25 @D57
  Scenario: Application instructions are stored as plain text, as sent
    Given the flow template is prepared with application instructions "<b>Bold</b> & <script>alert(1)</script> {RID}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{TPL}"
    Then the response field "applicationInstructions" is "<b>Bold</b> & <script>alert(1)</script> {RID}"

  @AC_SIMPL-20532_AC2 @D21
  Scenario: A document template created with a null type becomes UPLOAD
    Given no scratch template exists
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Null type {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"name": "OB-test-A", "description": "x", "mandatory": true, "mimeType": {"id": "{M}"}, "type": null}]}
      """
    Then the response status is 201
    And the response field "documentTemplates[0].type" is "UPLOAD"

  @AC_SIMPL-20532_AC3 @D21 @negative
  Scenario: A document template with an invalid type is refused on create
    Given no scratch template exists
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Bad type {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"name": "OB-test-A", "description": "x", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "SCAN"}]}
      """
    Then the response status is 400
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the list "." of the response has no item whose "description" is "Bad type {RID}"

  @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: The type of an existing document template cannot be changed
    Given a scratch template exists
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "EIDAS"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "b", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 400
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then every item of the list "documentTemplates" of the response has "type" equal to "UPLOAD"

  @AC_SIMPL-20532_AC6 @D21 @negative
  Scenario: A new document template with a null type is refused on update
    Given a scratch template exists
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "b", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"name": "OB-test-N", "description": "null type", "mandatory": false, "mimeType": {"id": "{M}"}, "type": null}]}
      """
    Then the response status is 400
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the list "documentTemplates" of the response has no item whose "name" is "OB-test-N"

  @AC_SIMPL-20532_AC7 @D21 @negative
  Scenario: A document template with an invalid type is refused on update
    Given a scratch template exists
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "b", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"name": "OB-test-X", "description": "bad", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "SCAN"}]}
      """
    Then the response status is 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the list "documentTemplates" of the response has no item whose "name" is "OB-test-X"

  @D21 @negative
  Scenario: A document template name outside the allowed characters is refused
    Given no scratch template exists
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Bad name {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"name": "<script>", "description": "x", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the list "." of the response has no item whose "description" is "Bad name {RID}"

  @D12 @negative
  Scenario Outline: A template expiration timeframe outside 0 to 1000 or with an unknown unit is refused
    Given a scratch template exists
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": <value>, "expirationTimeframeTimeUnit": "<unit>",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "b", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the response field "expirationTimeframe" is 10

    Examples:
      | value | unit   |
      | 1001  | DAY    |
      | -1    | DAY    |
      | 5     | MINUTE |

  @AC_SIMPL-20519_AC1 @D24 @D21
  Scenario: A template is created with one document template of type EIDAS
    Given no scratch template exists
    And the MIME type "application/json" is known as "J"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "eIDAS {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
                             {"name": "OB-test-E", "description": "eID", "mandatory": false, "mimeType": {"id": "{J}"}, "type": "EIDAS"}]}
      """
    Then the response status is 201
    And the list "documentTemplates" of the response has an item whose "type" is "EIDAS"

  @AC_SIMPL-20519_AC2 @D21 @D24 @negative
  Scenario: Two EIDAS document templates in one new template are refused
    Given no scratch template exists
    And the MIME type "application/json" is known as "J"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Two eIDAS {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"name": "OB-test-E", "description": "e1", "mandatory": false, "mimeType": {"id": "{J}"}, "type": "EIDAS"},
                             {"name": "OB-test-F", "description": "e2", "mandatory": false, "mimeType": {"id": "{J}"}, "type": "EIDAS"}]}
      """
    Then the response status is 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the list "." of the response has no item whose "description" is "Two eIDAS {RID}"

  @AC_SIMPL-20519_AC3 @D21 @D24 @negative
  Scenario: A second EIDAS document template added on update is refused
    Given a scratch template with an eIDAS document template exists
    And the MIME type "application/json" is known as "J"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "b", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.E}", "name": "OB-test-E", "description": "e", "mandatory": false, "mimeType": {"id": "{J}"}, "type": "EIDAS"},
         {"name": "OB-test-F", "description": "second", "mandatory": false, "mimeType": {"id": "{J}"}, "type": "EIDAS"}]}
      """
    Then the response status is 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the list "documentTemplates" of the response has no item whose "name" is "OB-test-F"

  @AC_SIMPL-20519_AC4 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off, a new template with an EIDAS document template is refused
    Given no scratch template exists
    And the MIME type "application/json" is known as "J"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" to the eidas-off backend with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Off {RID}", "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"name": "OB-test-E", "description": "e", "mandatory": false, "mimeType": {"id": "{J}"}, "type": "EIDAS"}]}
      """
    Then the response status is 403
    And the problem detail contains "eIDAS Login feature disabled"
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the list "." of the response has no item whose "description" is "Off {RID}"

  @AC_SIMPL-20519_AC5 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off, adding an EIDAS document template on update is refused
    Given a scratch template exists
    And the MIME type "application/json" is known as "J"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" to the eidas-off backend with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [
         {"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"id": "{STPL.B}", "name": "OB-test-B", "description": "b", "mandatory": false, "mimeType": {"id": "{M}"}, "type": "UPLOAD"},
         {"name": "OB-test-E", "description": "e", "mandatory": false, "mimeType": {"id": "{J}"}, "type": "EIDAS"}]}
      """
    Then the response status is 403
    And the problem detail contains "eIDAS Login feature disabled"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the list "documentTemplates" of the response has no item whose "type" is "EIDAS"

  @AC_SIMPL-20519_AC6 @wip
  Scenario: The deployment documentation describes the eIDAS document template switch
    # Documentation criterion (property and default): reviewed in the build documents, not over HTTP.
    Given in the UI, the deployment documentation of the onboarding backend is open
    Then in the UI, it describes the eIDAS switch for document templates and its default off

  @AC_SIMPL-24176_AC1 @D21 @D5 @negative
  Scenario: A document template that a rule uses cannot be removed from the template
    # SIMPL-24176 says 422; D21 and D5 (confirmed) say 409 resourceInUse and win over the story (D1).
    Given a scratch template exists
    And the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | B        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}" with body:
      """
      {"participantType": {"id": "{PT}"}, "description": "Scratch {RID}", "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "DAY",
       "documentTemplates": [{"id": "{STPL.A}", "name": "OB-test-A", "description": "a", "mandatory": true, "mimeType": {"id": "{M}"}, "type": "UPLOAD"}]}
      """
    Then the response status is 409
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}"
    Then the list "documentTemplates" of the response has an item whose "name" is "OB-test-B"

  @AC_SIMPL-7928_AC1 @D17
  Scenario: A new template has no identity attributes
    Given a scratch template exists
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes"
    Then the response status is 200
    And the response field "." has 0 items

  @AC_SIMPL-7928_AC2 @D17
  Scenario: Putting identity attributes on a template replaces the previous selection
    Given a scratch template exists
    And the identity attribute codes are known
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}, {"code": "{IA2}"}]
      """
    Then the response status is 204
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes" with body:
      """
      [{"code": "{IA2}"}]
      """
    Then the response status is 204
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes"
    Then the response field "." has 1 item
    And the list "." of the response has an item whose "code" is "{IA2}"

  @AC_SIMPL-7928_AC3 @negative
  Scenario: An identity attribute code that cannot be valid is refused on a template
    # D73 (checking codes against the catalogue at template level) is dropped: only a structurally invalid code is tested.
    Given a scratch template exists
    And the identity attribute codes are known
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}, {"code": "CODE-TOO-LONG-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"}]
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes"
    Then the response field "." has 0 items

  @AC_SIMPL-7928_AC4 @D4 @negative
  Scenario: A malformed identity attribute body is refused on a template
    Given a scratch template exists
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes" with body:
      """
      [{"name": "no code"}]
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/identityAttributes" with the raw body:
      """
      [{"code":
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
