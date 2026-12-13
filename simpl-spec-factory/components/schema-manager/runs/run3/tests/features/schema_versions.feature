Feature: New versions and the versions list
  POST /schemas/{schemaName}/versions creates the next version ("highest plus 1", D3)
  from flat multipart fields (D14). GET /schemas/{schemaName}/versions lists them (D30, D31).

  @AC_SIMPL-13357_AC1 @AC_SIMPL-32807_AC1 @AC_SIMPL-20534_AC1 @AC_SIMPL-17066_AC2 @D3 @D11 @D14 @D15 @serial
  Scenario: A new version of a published resource description schema without a schema type
    Given a published resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I add a version to "A" without a schema type
    Then the response status is 201
    And the response content type is "application/json"
    And the response field "name" is "{A}"
    And the response field "version" is the string "2"
    And the response field "status" is "PUBLISHED"
    And the response field "schemaType" is "RESOURCE"
    And the response field "resourceType" is "Data"
    And the Location header is the URI of version "2" of "A"
    And "A" has status "PUBLISHED"
    And the list item of "A" has version "2"
    And the latest content of "A" is version "2"

  @AC_SIMPL-32807_AC2 @D14 @D11 @serial
  Scenario: A new version of a resource description schema with schema type RESOURCE
    Given a published resource description schema "A" of resource type "Application"
    When I add a version to "A" with changelog "Adds a constraint"
    Then the response status is 201
    And the response field "version" is the string "2"
    And the response field "changelog" is "Adds a constraint"
    And the response field "status" is "PUBLISHED"
    And the list item of "A" has changelog "Adds a constraint"
    And the list item of "A" has the title and description it was created with

  @AC_SIMPL-32807_AC3 @AC_SIMPL-33537_AC1 @D14 @D11 @serial
  Scenario: A new version of the published federated search schema
    Given a published federated search schema "S"
    When I add a version to "S"
    Then the response status is 201
    And the response field "version" is the string "2"
    And the response field "status" is "PUBLISHED"
    And the response field "schemaType" is "SEARCH"
    And the Location header is the URI of version "2" of "S"
    And "S" has status "PUBLISHED"
    And the latest content of "S" is version "2"

  @AC_SIMPL-20534_AC1 @D3 @serial
  Scenario: Each new version is the highest existing version plus 1
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 3 versions
    When I add a version to "A"
    Then the response field "version" is the string "4"
    And the Location header is the URI of version "4" of "A"

  @D3 @serial
  Scenario: A version sent by the client is ignored
    Given a published resource description schema "A" of resource type "Data"
    When I send POST /schemas/{A}/versions with the fields
      | field      | value                   |
      | changelog  | Client tries a version  |
      | version    | 9                       |
      | schemaFile | resource-valid.ttl Data |
    Then the response status is 201
    And the response field "version" is the string "2"

  @AC_SIMPL-13357_AC2 @AC_SIMPL-32807_AC4 @D14 @D47 @negative @BLG-err-problem @API-46
  Scenario: A new version of a resource description schema that does not exist
    When I add a version to "Missing" without a schema type
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"
    And "Missing" was not created

  @AC_SIMPL-32807_AC5 @D14 @D47 @negative
  Scenario: A new version of a federated search schema that does not exist
    When I send POST /schemas/{Missing}/versions with the fields
      | field      | value              |
      | changelog  | Change             |
      | schemaType | SEARCH             |
      | schemaFile | search-valid.ttl   |
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"
    And "Missing" was not created as a federated search schema

  @AC_SIMPL-32807_AC6 @D4 @D14 @negative
  Scenario: A new federated search version for a name that exists only as resource description schema
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send POST /schemas/{A}/versions with the fields
      | field      | value            |
      | changelog  | Change           |
      | schemaType | SEARCH           |
      | schemaFile | search-valid.ttl |
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"
    And "A" still has 1 version

  @AC_SIMPL-13357_AC4 @AC_SIMPL-32807_AC7 @D22 @negative @BLG-err-problem
  Scenario: A new version with an invalid SHACL file is rejected and nothing changes
    Given a published resource description schema "A" of resource type "Data"
    When I add a version to "A" from file "syntax-error.ttl"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And the problem detail starts with "Syntax Error: "
    And "A" still has 1 version
    And the latest content of "A" is version "1"

  @AC_SIMPL-32807_AC8 @AC_SIMPL-13357_AC5 @D14 @negative @BLG-err-problem
  Scenario: A new version without a changelog is rejected
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send POST /schemas/{A}/versions with the fields
      | field      | value                   |
      | schemaFile | resource-valid.ttl Data |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" still has 1 version

  @D14 @negative @BLG-err-problem
  Scenario: A new version without a file is rejected
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send POST /schemas/{A}/versions with the fields
      | field     | value     |
      | changelog | No file   |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" still has 1 version

  @D14 @D19 @negative
  Scenario: A new version must declare the resource type of the stored schema
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I add a version to "A" with a "Application" offering shape
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "A" still has 1 version

  @D14 @D4 @D48 @negative @serial
  Scenario: A new federated search version with a resource type is rejected
    Given a published federated search schema "S"
    When I send POST /schemas/{S}/versions with the fields
      | field        | value            |
      | changelog    | Change           |
      | schemaType   | SEARCH           |
      | resourceType | Data             |
      | schemaFile   | search-valid.ttl |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"
    And "S" still has 1 version

  @D14 @D4
  Scenario: The resource type field is ignored on a new version of a resource description schema
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send POST /schemas/{A}/versions with the fields
      | field        | value                   |
      | changelog    | Change                  |
      | resourceType | Application             |
      | schemaFile   | resource-valid.ttl Data |
    Then the response status is 201
    And the response field "resourceType" is "Data"
    And the list item of "A" has resourceType "Data"

  @D15 @negative @BLG-err-problem
  Scenario: A new version for a name that breaks the pattern is rejected
    When I send POST /schemas/Bad$Name!/versions with the fields
      | field      | value                   |
      | changelog  | Change                  |
      | schemaFile | resource-valid.ttl Data |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @D55 @D14 @negative
  Scenario: Schema not found is reported before the file validation
    When I send POST /schemas/{Missing}/versions with the fields
      | field      | value                   |
      | changelog  | Change                  |
      | schemaFile | syntax-error.ttl Data   |
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"

  @D55 @D22 @negative
  Scenario: The file extension is checked before the schema lookup
    When I send POST /schemas/{Missing}/versions with the fields
      | field      | value                                 |
      | changelog  | Change                                |
      | schemaFile | resource-valid.ttl Data as schema.txt |
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @D14 @D15 @negative @API-38
  Scenario: A new version that is not multipart/form-data gets 415
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I send POST "/schemas/{A}/versions" with content type "application/json" and body "{}"
    Then the response is a problem with status 415
    And the problem type is "urn:problem-type:simpl:unsupportedMediaType"
    And "A" still has 1 version

  @D54 @serial
  Scenario: Parallel new versions of one schema never share a version
    Given a published resource description schema "A" of resource type "Data"
    When I add 5 versions to "A" in parallel
    Then every answer is 201 or 409
    And the versions answered for "A" are distinct and the versions list is 1 to the last of them

  # ---------------------------------------------------------------- new version of a revoked schema (D12)

  @D12 @D11 @D13 @serial
  Scenario: A new version re-publishes a revoked schema when no other schema of its scope is published
    Given a revoked resource description schema "A" of resource type "Data"
    When I add a version to "A"
    Then the response status is 201
    And the response field "version" is the string "2"
    And the response field "status" is "PUBLISHED"
    And "A" has status "PUBLISHED"

  @D12 @D11 @D13 @serial
  Scenario: A new version of a revoked schema stays revoked while another schema of its scope is published
    Given a resource description schema "A" of resource type "Infrastructure" stored as revoked
    When I add a version to "A"
    Then the response status is 201
    And the response field "version" is the string "2"
    And the response field "status" is "REVOKED"
    And "A" has status "REVOKED"

  @D12 @AC_SIMPL-33537_AC1 @serial
  Scenario: A new version re-publishes a revoked federated search schema when none is published
    Given a revoked federated search schema "S"
    When I add a version to "S"
    Then the response status is 201
    And the response field "status" is "PUBLISHED"
    And exactly one federated search schema is published and it is "S"

  @D12 @D8 @negative @serial
  Scenario: A new version of a revoked federated search schema is rejected while another is published
    Given a revoked federated search schema "Old"
    And a published federated search schema "Current"
    When I add a version to "Old"
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"
    And the problem detail is "There exists already another published search schema."
    And "Old" still has 1 version
    And "Old" has status "REVOKED"

  # ---------------------------------------------------------------- the versions list

  @AC_SIMPL-13345_AC1 @AC_SIMPL-32786_AC1 @AC_SIMPL-17066_AC6 @D30 @D31 @D27 @serial
  Scenario: List the versions of a resource description schema without a schema type
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 2 versions
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions"
    Then the response status is 200
    And the response is a page with page 1 and page size 20
    And the listed versions are "1,2" with schema type "RESOURCE"
    And every listed version has the fields "name, graphName, version, changelog, created, schemaType"
    And the response field "next" is null

  @AC_SIMPL-32786_AC2 @AC_SIMPL-33537_AC4 @D30 @serial
  Scenario: List the versions of a federated search schema
    Given a published federated search schema "S"
    And "S" has 2 versions
    And I am "ga-viewer"
    When I GET "/schemas/{S}/versions?schemaType=SEARCH"
    Then the response status is 200
    And the listed versions are "1,2" with schema type "SEARCH"

  @D11
  Scenario: The versions list shows no status per version
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions"
    Then the response status is 200
    And no listed version has a status

  @D31 @serial
  Scenario: Versions are ordered by the version URI as text, so 10 comes before 2
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 11 versions
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions"
    Then the response status is 200
    And the listed versions are 1 to 11 with schema type "RESOURCE"
    And versions "10,11" are listed before versions "2,3,4,5,6,7,8,9"

  @D31 @BLG-col-paging
  Scenario: The versions list is paged
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And "A" has 3 versions
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions?page=2&pageSize=2"
    Then the response status is 200
    And the response is a page with page 2 and page size 2
    And the listed versions are "3" with schema type "RESOURCE"
    And the response field "next" is null

  @D31 @negative
  Scenario: A versions page beyond the last page is not found
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions?page=5&pageSize=20"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"

  @D31 @negative @NFR-04
  Scenario Outline: A versions page or page size below 1 is rejected
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions?<query>"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

    Examples:
      | query      |
      | page=0     |
      | pageSize=0 |

  @AC_SIMPL-13345_AC2 @AC_SIMPL-32786_AC3 @D48 @negative @BLG-err-problem @API-46
  Scenario Outline: A schema name with illegal characters is rejected on the versions list
    Given I am "ga-viewer"
    When I GET "/schemas/<name>/versions"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

    Examples:
      | name                  |
      | Infrastructure$chema! |
      | Ab                    |
      | lowercase             |

  @AC_SIMPL-13345_AC3 @AC_SIMPL-32786_AC4 @D47 @negative @API-46
  Scenario: The versions of a schema that does not exist are not found
    Given I am "ga-viewer"
    When I GET "/schemas/{UnknownSchema}/versions"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"

  @D4 @D48 @negative
  Scenario: A resource type filter that differs from the schema's resource type gives 404
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions?resourceType=Application"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"

  @D4
  Scenario: A resource type filter equal to the schema's resource type lists the versions
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I GET "/schemas/{A}/versions?resourceType=Data"
    Then the response status is 200
    And the listed versions are "1" with schema type "RESOURCE"

  @D4 @D48 @negative @serial
  Scenario: Any resource type filter on the versions of a federated search schema gives 404
    Given a published federated search schema "S"
    And I am "ga-viewer"
    When I GET "/schemas/{S}/versions?schemaType=SEARCH&resourceType=Data"
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"

  @D4 @negative @serial
  Scenario: A federated search schema is not found as a resource description schema
    Given a published federated search schema "S"
    And I am "ga-viewer"
    When I GET "/schemas/{S}/versions"
    Then the response is a problem with status 404
