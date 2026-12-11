Feature: Authentication and roles for the schema operations (Tier 1, D26, D27)
  Reads need GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN; writes need GA_SCHEMA_ADMIN.
  401 without a token or with a bad token, 403 without the role. Same rules for RESOURCE and SEARCH.

  @AC_SIMPL-17066_AC5 @AC_SIMPL-17066_AC6 @AC_SIMPL-13343_AC1 @D27 @D52 @SEC-05 @OWASP-02
  Scenario Outline: The <user> role may use every read
    Given a resource description schema "A" of resource type "Data"
    And I am "<user>"
    When I send "GET" to "<path>"
    Then the response status is 200

    Examples:
      | user      | path                  |
      | ga-viewer | /schemas              |
      | ga-viewer | /schemas/[A]          |
      | ga-viewer | /schemas/[A]/versions |
      | ga-viewer | /schemas/[A]/1        |
      | ga-admin  | /schemas              |
      | ga-admin  | /schemas/[A]          |
      | ga-admin  | /schemas/[A]/versions |
      | ga-admin  | /schemas/[A]/1        |

  @AC_SIMPL-13343_AC3 @AC_SIMPL-32258_AC4 @D26 @OWASP-08 @ARCH-32 @negative
  Scenario Outline: A read without a valid token gets 401 (<caller>, <path>)
    Given a resource description schema "A" of resource type "Data"
    And <caller>
    When I send "GET" to "<path>"
    Then the response status is 401

    Examples:
      | caller                                                | path                  |
      | I send no token                                       | /schemas              |
      | I send no token                                       | /schemas/[A]          |
      | I send no token                                       | /schemas/[A]/versions |
      | I send no token                                       | /schemas/[A]/1        |
      | I send a token with a broken signature                | /schemas              |
      | I send a malformed token                              | /schemas              |
      | I send an unsigned token that claims the schema admin role | /schemas         |
      | I send a token with a broken signature                | /schemas/[A]/1        |

  @AC_SIMPL-13343_AC4 @AC_SIMPL-32258_AC5 @AC_SIMPL-17066_AC11 @AC_SIMPL-17066_AC12 @D27 @SEC-05 @OWASP-02 @API-46 @negative
  Scenario Outline: A read without a schema role gets 403 (<user>, <path>)
    Given a resource description schema "A" of resource type "Data"
    And I am "<user>"
    When I send "GET" to "<path>"
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"

    Examples:
      | user        | path                  |
      | ga-norole   | /schemas              |
      | ga-norole   | /schemas/[A]          |
      | ga-norole   | /schemas/[A]/versions |
      | ga-norole   | /schemas/[A]/1        |
      | participant | /schemas              |
      | participant | /schemas/[A]/versions |

  @AC_SIMPL-17066_AC7 @AC_SIMPL-17066_AC10 @D9 @D27 @SEC-05 @OWASP-02 @negative
  Scenario Outline: Creating a schema needs the schema admin role (<user>)
    Given I am "<user>"
    When I create the resource description schema "A" of resource type "Data"
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"
    And no schema "A" was stored

    Examples:
      | user        |
      | ga-viewer   |
      | ga-norole   |
      | participant |

  @AC_SIMPL-17066_AC8 @AC_SIMPL-14712_AC3 @D27 @SEC-05 @OWASP-02 @negative
  Scenario Outline: Creating a new version needs the schema admin role (<user>)
    Given a resource description schema "A" of resource type "Data"
    And I am "<user>"
    When I create a new version of "A"
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"
    And "A" has 1 versions

    Examples:
      | user        |
      | ga-viewer   |
      | ga-norole   |
      | participant |

  @AC_SIMPL-13360_AC3 @AC_SIMPL-20529_AC4 @AC_SIMPL-17066_AC9 @D27 @SEC-05 @OWASP-02 @serial @negative
  Scenario Outline: Revoking needs the schema admin role (<user>)
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I am "<user>"
    When I revoke "A"
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"
    And "A" has the status "PUBLISHED"

    Examples:
      | user        |
      | ga-viewer   |
      | ga-norole   |
      | participant |

  @D26 @OWASP-08 @ARCH-32 @negative
  Scenario Outline: A write without a valid token gets 401 (<caller>)
    Given a resource description schema "A" of resource type "Data"
    And <caller>
    When I create a new version of "A"
    Then the response status is 401
    And "A" has 1 versions
    When I create the resource description schema "B" of resource type "Data"
    Then the response status is 401
    And no schema "B" was stored

    Examples:
      | caller                                                     |
      | I send no token                                            |
      | I send a token with a broken signature                     |
      | I send an unsigned token that claims the schema admin role |

  @D26 @OWASP-08 @serial @negative
  Scenario: Revoking without a token gets 401
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And I send no token
    When I revoke "A"
    Then the response status is 401
    And "A" has the status "PUBLISHED"

  @D27 @serial @negative
  Scenario: The role rules apply to federated search schemas too
    Given a federated search schema "S" that is PUBLISHED
    And I am "ga-viewer"
    When I revoke "S"
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"
    When I create a new version of "S"
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"
    When I request the versions of "S"
    Then the response status is 200
    And "S" has the status "PUBLISHED"

  @D26 @OWASP-08 @wip @negative
  Scenario: An expired token gets 401
    Given I send an expired token of "ga-admin"
    When I request the list of schemas
    Then the response status is 401
