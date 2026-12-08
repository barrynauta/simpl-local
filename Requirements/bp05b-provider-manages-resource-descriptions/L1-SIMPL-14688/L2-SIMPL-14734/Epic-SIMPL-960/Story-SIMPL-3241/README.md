<!--
key: SIMPL-3241
type: Story
summary: API for Usage Policy
status: Ready for DG Acceptance
priority: Low
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-960]
created: 2024-07-31
updated: 2026-12-01
-->

# SIMPL-3241 - API for Usage Policy

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14734](../../README.md) (L2) › [SIMPL-960](../README.md) (Epic) › SIMPL-3241 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Provider User

I want to use an API to assign the previously formulated machine-readable usage policies to the self-description and thus to the dataset/application/infrastructure

so that the usage to the dataset/application/infrastructure can be evaluated and enforced as defined in the policy.

+**Technical Description**+

The API must retrieve the parameters for the usage policies, create a valid ODRL expression and return it.

Definition of the policies is described as follows:

\[REDACTED\]

Should written in the form of ODRL Policies

\[https://www.w3.org/TR/odrl-model/\]

can be embedded in the JSON-LD document of the self-description.

Example can be found here:

\[REDACTED\]

```java
{
  "@context": "http://www.w3.org/ns/odrl.jsonld",
  "@type": "Policy",
  "uid": "{POLICY_URI}",
  "profile": "http://www.w3.org/ns/odrl/2/odrl.jsonld",
  "target": "{RESSOURCE_URI}",
  "assigner": {
    "uid": "{PROVIDER_URI}",
    "role": "http://www.w3.org/ns/odrl/2/assigner"
  },
  "permission": [
    {
      "assignee": {
        "uid": "Consumer",
        "role": "http://www.w3.org/ns/odrl/2/assignee"
      },
      "action": [
        { "name": "http://www.w3.org/ns/odrl/2/use" }
      ],
      "target": "{RESSOURCE_URI}",
      "constraint": [
        {to be added by frontend)
      ]
    }
  ]
}
```

- POLICY_URI: generated uuid
- RESSOURCE_URI: web:did of the service offering (SD)
- PROVIDER_URI: participant ID from Aruba API

the constraints are set using the information from the frontend

**Restricted Number of Usages:**

```java
        {
          "leftOperand": "http://www.w3.org/ns/odrl/2/count",
          "operator": "http://www.w3.org/ns/odrl/2/lteq",
          "rightOperand": "10"
        }
```

The 10 is replaced by the parameter provided in the frontend

**Duration-restricted Data Usage**

```java
        {
          "leftOperand": "http://www.w3.org/ns/odrl/2/dateTime",
          "operator": "http://www.w3.org/ns/odrl/2/leq",
          "rightOperand": "2024-12-31T23:59:59"
        },
        {
          "leftOperand": "http://www.w3.org/ns/odrl/2/dateTime",
          "operator": "http://www.w3.org/ns/odrl/2/geq",
          "rightOperand": "2024-01-01T00:00:00"
        }
```

the rightOperand are replaced by the value from the frontend

**Deletion after usage (no parameter)**

```java
        {
          "leftOperand": "http://www.w3.org/ns/odrl/2/deletion",
          "operator": "http://www.w3.org/ns/odrl/2/eq",
          "rightOperand": "after_use"
        }
```

+**Acceptance Criteria**+

1. The API creates a valid ODRL Expression (manual testing, validaton of JSON format automatically)
2. The API must ensure that all specified constraints are part of the ODRL Expression
3. The API automatically inserts the provider and resource information
4. The API validates the ODRL expression format
5. The API provides comprehensive feedback / error messages in case of missmatch / validation errors
6. The API returns the JSON Object containing the ODRL Expression
7. THE JSON ODRL expression is assigned to the SD formatted as a string

Once US is done the related US can be closed/marked as done

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-960 - A Provider is supported in defining a usage policy by using a policy template via API](../README.md) (Epic)

