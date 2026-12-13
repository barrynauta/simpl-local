Feature: Tier 1 access control for schema operations
  Reads need GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN; writes need GA_SCHEMA_ADMIN (D27).
  Denials come from the gateway or its role table: 401 without or with a bad token, 403
  without the role (D26). The same rules hold for both schema types (D27).

  @AC_SIMPL-17066_AC5 @D27 @SEC-05
  Scenario Outline: Both roles may read the schema list and the schema content
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "<user>"
    When I GET "<path>"
    Then the response status is 200

    Examples:
      | user      | path            |
      | ga-viewer | /schemas        |
      | ga-admin  | /schemas        |
      | ga-viewer | /schemas/{A}    |
      | ga-admin  | /schemas/{A}    |
      | ga-viewer | /schemas/{A}/1  |
      | ga-admin  | /schemas/{A}/1  |

  @AC_SIMPL-17066_AC6 @D27 @SEC-05
  Scenario Outline: Both roles may read the versions list
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "<user>"
    When I GET "/schemas/{A}/versions"
    Then the response status is 200

    Examples:
      | user      |
      | ga-viewer |
      | ga-admin  |

  @AC_SIMPL-17066_AC11 @D26 @D27 @negative @OWASP-02 @SEC-05
  Scenario Outline: Without a schema role the schema details cannot be read
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "<user>"
    When I GET "<path>"
    Then the response status is 403

    Examples:
      | user        | path           |
      | ga-norole   | /schemas       |
      | ga-norole   | /schemas/{A}   |
      | ga-norole   | /schemas/{A}/1 |
      | participant | /schemas/{A}   |

  @AC_SIMPL-17066_AC12 @D26 @D27 @negative @OWASP-02 @SEC-05
  Scenario: Without a schema role the versions list cannot be read
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-norole"
    When I GET "/schemas/{A}/versions"
    Then the response status is 403

  @D26 @negative @OWASP-08 @ARCH-32
  Scenario Outline: Reads without a valid token are refused
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And <who>
    When I GET "<path>"
    Then the response status is 401

    Examples:
      | who                       | path                  |
      | I send no token           | /schemas/{A}/versions |
      | I send no token           | /schemas/{A}/1        |
      | I send a malformed token  | /schemas              |
      | I send a tampered token   | /schemas/{A}          |

  @AC_SIMPL-17066_AC7 @AC_SIMPL-17066_AC10 @D9 @D26 @D27 @negative @OWASP-02 @SEC-05
  Scenario Outline: Creating a schema without the schema admin role is forbidden and nothing is stored
    Given I am "<user>"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 403
    And "A" was not created

    Examples:
      | user        |
      | ga-viewer   |
      | ga-norole   |
      | participant |

  @AC_SIMPL-17066_AC7 @D27 @negative @OWASP-02 @serial
  Scenario: Creating a federated search schema without the schema admin role is forbidden
    Given no federated search schema is published
    And I am "ga-viewer"
    When I create the federated search schema "S"
    Then the response status is 403
    And "S" was not created as a federated search schema

  @AC_SIMPL-17066_AC8 @D26 @D27 @negative @OWASP-02 @SEC-05
  Scenario Outline: Creating a version without the schema admin role is forbidden and nothing changes
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "<user>"
    When I add a version to "A"
    Then the response status is 403
    And "A" still has 1 version

    Examples:
      | user      |
      | ga-viewer |
      | ga-norole |

  @D26 @negative @OWASP-08
  Scenario: Writes without a token are refused and nothing is stored
    Given I send no token
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 401
    And "A" was not created

  @D26 @negative @OWASP-08
  Scenario: A new version with a tampered token is refused
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I send a tampered token
    When I add a version to "A"
    Then the response status is 401
    And "A" still has 1 version

  @D26 @D55 @negative
  Scenario: The role is checked before the request is validated
    Given I am "ga-viewer"
    When I create the resource description schema "A" of resource type "Data" from file "syntax-error.ttl"
    Then the response status is 403

  @D45 @D27 @serial
  Scenario: No OAuth2 scope is needed: the role alone allows the write
    Given no resource description schema of resource type "Data" is published
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
