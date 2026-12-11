Feature: Validation of schema definitions on create and new version
  Checks run in this order and stop at the first failure (D22): upload is a .ttl text file,
  Turtle syntax, semantic validation (D23), then the default property check of D19 (RESOURCE)
  or the shapes check of D20 (SEARCH). Every failure is 400 badRequest and stores nothing.

  @AC_SIMPL-14795_AC2 @AC_SIMPL-14796_AC2 @AC_SIMPL-14797_AC3 @AC_SIMPL-22407_AC1 @AC_SIMPL-14703_AC1 @AC_SIMPL-26105_AC1 @D19 @D22
  Scenario Outline: A valid resource description schema of resource type <rt> passes every check
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "<rt>"
    Then the response status is 201
    And the response field "schemaName" is "[A]"
    And the response field "schemaVersion" is "1"
    And the response field "validationWarnings" is a list

    Examples:
      | rt             |
      | Data           |
      | Application    |
      | Infrastructure |

  @AC_SIMPL-14797_AC4 @AC_SIMPL-22407_AC2 @AC_SIMPL-14703_AC2 @AC_SIMPL-26105_AC2 @D19 @D22
  Scenario: A valid new version passes every check
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A"
    Then the response status is 201
    And the response has the fields "name,title,description,resourceType,schemaType,version,changelog,status,validationWarnings"

  @AC_SIMPL-14795_AC1 @AC_SIMPL-14703_AC3 @D22 @negative
  Scenario: Syntax errors are reported with the Syntax Error prefix
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "syntax_error.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And no schema "A" was stored

  @AC_SIMPL-14796_AC1 @AC_SIMPL-14703_AC3 @D19 @D22 @negative
  Scenario Outline: A resource description schema that misses a default property is rejected (<file>)
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "<file>"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Default Properties Error: "
    And no schema "A" was stored

    Examples:
      | file                            |
      | data_missing_edc_connector.ttl  |
      | data_and_application_shapes.ttl |
      | data_missing_skos_prefix.ttl    |

  @AC_SIMPL-26105_AC3 @D19 @D22 @negative
  Scenario Outline: A resource description schema without the <property> default property is rejected
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "<file>"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Default Properties Error: "
    And no schema "A" was stored

    Examples:
      | property                 | file                        |
      | UUID (dcterms:identifier) | data_missing_identifier.ttl |
      | Version (schema:version)  | data_missing_version.ttl    |

  @AC_SIMPL-26105_AC4 @AC_SIMPL-14703_AC4 @D19 @D22 @negative
  Scenario Outline: A new version without the <property> default property is rejected
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" from the file "<file>"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Default Properties Error: "
    And "A" has 1 versions

    Examples:
      | property                  | file                           |
      | UUID (dcterms:identifier) | data_missing_identifier.ttl    |
      | Version (schema:version)  | data_missing_version.ttl       |
      | edcConnector link         | data_missing_edc_connector.ttl |

  @D19 @negative
  Scenario: The offering shape must be the one of the requested resource type
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "application.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Default Properties Error: "
    And no schema "A" was stored

  @AC_SIMPL-14797_AC1 @AC_SIMPL-22407_AC3 @D22 @D23 @D42 @negative @internal-vocabulary
  Scenario: A schema that uses unknown internal vocabularies is rejected with every semantic issue
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "data_semantic_error.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Semantic Validation Error: "
    And the problem has an issue with the code "localReferenceUnavailable"
    And every issue of the problem has a code, a description and a location
    And no schema "A" was stored

  @AC_SIMPL-14797_AC2 @AC_SIMPL-22407_AC4 @D22 @D23 @D42 @negative @internal-vocabulary
  Scenario: A new version that uses an unknown internal vocabulary is rejected and the schema is unchanged
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" from the file "data_semantic_error.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Semantic Validation Error: "
    And the problem has an issue with the code "localReferenceUnavailable"
    And every issue of the problem has a code, a description and a location
    And "A" has 1 versions
    When I request the latest content of "A"
    Then the response body is the schema definition of version "1" of "A"

  @D23
  Scenario: An external vocabulary gives a warning and does not block the create
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "data_external_warning.ttl"
    Then the response status is 201
    And the response list "validationWarnings" holds an item with "code" equal to "externalReferenceSkipped"

  @D22 @negative
  Scenario: Syntax is checked before the default properties
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "syntax_error.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And the problem detail does not start with "Default Properties Error: "

  @D22 @D23 @negative @internal-vocabulary
  Scenario: Semantic validation runs before the default property check
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "data_semantic_error_missing_connector.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Semantic Validation Error: "
    And no schema "A" was stored

  @D22 @negative
  Scenario: An upload that is not a .ttl file is rejected before the syntax check
    Given a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a schema with these fields
      | field        | value                           |
      | name         | [A]                             |
      | title        | Title                           |
      | description  | Description                     |
      | resourceType | Data                            |
      | schemaFile   | file:syntax_error.ttl as schema.txt |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Invalid file extension." or "Media type check error: "
    And no schema "A" was stored

  @D22 @negative
  Scenario: A new version upload that is not a .ttl file is rejected
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" with these fields
      | field      | value                       |
      | changelog  | Second                      |
      | schemaFile | file:data.ttl as schema.txt |
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Invalid file extension." or "Media type check error: "
    And "A" has 1 versions

  @AC_SIMPL-33537_AC1 @D20 @serial @negative
  Scenario: A federated search schema without any SHACL shape is rejected
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S" from the file "search_no_shape.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no schema "S" was stored

  @D20 @D22 @serial @negative
  Scenario: A federated search schema with syntax errors is rejected
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S" from the file "syntax_error.ttl"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And no schema "S" was stored

  @D20 @serial
  Scenario: A federated search schema has no default property check
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S" from the file "search.ttl"
    Then the response status is 201

  @D51 @D42 @D23 @wip
  Scenario: A term of a deprecated internal vocabulary gives a warning and does not block
    Given the vocabulary registry stub holds the deprecated internal vocabulary "DeprecatedVocabulary" with the term "someTerm"
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "data_deprecated_vocabulary.ttl"
    Then the response status is 201
    And the response list "validationWarnings" holds an item with "code" equal to "deprecatedVocabularyReference"

  @AC_SIMPL-22407_AC1 @D42 @D23 @wip
  Scenario: A schema that uses a known internal vocabulary term passes semantic validation
    Given the vocabulary registry stub holds the internal vocabulary "KnownVocabulary" with the term "someTerm"
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "data_known_vocabulary.ttl"
    Then the response status is 201

  @D22 @negative
  Scenario: A .ttl upload sent with a media type that is not text is rejected before the syntax check
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" with the file part sent as media type "application/octet-stream"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Media type check error: "
    And no schema "A" was stored
