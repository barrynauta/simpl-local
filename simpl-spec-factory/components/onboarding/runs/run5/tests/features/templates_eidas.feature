Feature: The eIDAS attribute catalogue and the eIDAS switch
  GET /eidasAttributes lists the eIDAS attributes shipped with the component (SIMPL-20637, D24). When the eIDAS
  feature is off, eIDAS rules, EIDAS document templates and the catalogue answer 403 'eIDAS Login feature
  disabled' (SIMPL-20251/AC6, SIMPL-20519/AC4 and AC5, SIMPL-20637/AC4, D24). The switch is tested on the
  second backend started with eIDAS off (EIDAS_OFF_API_URL, D68). It shares the store with the main backend
  and runs without the gateway, so set-up and checks go through the main backend.

  # ------------------------------------------------------------------ the catalogue (SIMPL-20637)

  @AC_SIMPL-20637_AC1 @D24 @DDD-04
  Scenario: The manager lists the eIDAS attributes with their URI, names, person type and category
    When "manager1" sends GET "/v1/eidasAttributes"
    Then the response status is 200
    And the response list "" is not empty
    And every item of the response list "" has the field "uri"
    And every item of the response list "" has the field "friendlyName"
    And every item of the response list "" has the field "humanReadableName"
    And every item of the response list "" has "personType" one of "NATURAL_PERSON, LEGAL_PERSON"
    And every item of the response list "" has "category" one of "MANDATORY_MDS, OPTIONAL_MDS, COMMON, SECTOR_SPECIFIC"

  @AC_SIMPL-20637_AC2 @D26 @E2 @SEC-05 @negative
  Scenario Outline: <user>, without the T2IAA_M role, cannot list the eIDAS attributes
    When "<user>" sends GET "/v1/eidasAttributes"
    Then the gateway refuses the call with status 403

    Examples:
      | user       |
      | notary1    |
      | other1     |
      | applicant1 |

  @AC_SIMPL-20637_AC3 @D26 @E2 @ARCH-32 @negative
  Scenario: A call without a token on the eIDAS attributes answers 401
    When a caller without a token sends GET "/v1/eidasAttributes"
    Then the gateway refuses the call with status 401

  # ------------------------------------------------------------------ eIDAS off (D24, D68)

  @AC_SIMPL-20637_AC4 @D24 @D68 @negative
  Scenario: With eIDAS off the catalogue answers 403 'eIDAS Login feature disabled'
    When "manager1" sends GET "/v1/eidasAttributes" to the eidas-off backend
    Then the response is a problem with status 403
    And the problem detail contains "eIDAS Login feature disabled"

  @AC_SIMPL-20251_AC6 @D24 @D68 @negative
  Scenario: With eIDAS off an eIDAS rule is refused with 403 and not stored
    Given a fresh onboarding procedure template "T" for "APPLICATION_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And an eIDAS attribute for a natural person is saved as "A"
    When "manager1" posts a rule "E9" to the eidas-off backend with
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "IS_PRESENT"}
      """
    Then the response is a problem with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the rule list of the template has no rule "E9"

  @D24 @D68 @negative
  Scenario: With eIDAS off an update of an eIDAS rule is refused with 403 and nothing changes
    Given a fresh onboarding procedure template "T" for "APPLICATION_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And an eIDAS attribute for a natural person is saved as "A"
    And the template has the rule "E1" made of
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "CONTAINS", "value": "Test"}
      """
    When "manager1" puts the rule "E1" to the eidas-off backend with
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "IS_PRESENT"}
      """
    Then the response is a problem with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the rule list of the template has the rule "E1" with "eidasAttributeCondition" "CONTAINS"

  @AC_SIMPL-20519_AC4 @D24 @D68 @negative
  Scenario: With eIDAS off a new template with an EIDAS document template is refused with 403 and not stored
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" posts a template for "APPLICATION_PROVIDER" to the eidas-off backend with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    Then the response is a problem with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the template list has no template for "APPLICATION_PROVIDER"

  @AC_SIMPL-20519_AC5 @D24 @D68 @negative
  Scenario: With eIDAS off adding an EIDAS document template on update is refused with 403
    Given a fresh onboarding procedure template "T" for "APPLICATION_PROVIDER"
    When "manager1" puts the template "T" to the eidas-off backend with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    Then the response is a problem with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the template "T" has no document template "eIDAS proof"

  @D24 @D68
  Scenario: With eIDAS off a template without EIDAS document templates is still accepted
    Given a fresh onboarding procedure template "T" for "APPLICATION_PROVIDER"
    When "manager1" puts the template "T" to the eidas-off backend with
      """
      {"description": "Changed with eIDAS off {RID}"}
      """
    Then the response status is 200
    And the template "T" field "description" is "Changed with eIDAS off {RID}"
