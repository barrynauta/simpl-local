<!--
key: SIMPL-6111
type: Story
summary: Enforce Access policy
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-6110]
created: 2024-10-11
updated: 2026-12-01
-->

# SIMPL-6111 - Enforce Access policy

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-1368](../../../README.md) (L1) › [SIMPL-6109](../../README.md) (L2) › [SIMPL-6110](../README.md) (Epic) › SIMPL-6111 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Status:** Done

- Story for integrating the MTLS library is created in S8 SIMPL-6018
- Story for building a participant context (security attributes) - to use in policies SIMPL-6625

---

As a provider,

I want to ensure that a Consumer only gets access to my resource (Data/Infrastructure/Application) based on the security attributes of the consumer and the access policy that has been defined as part of the Self-Description ***f*or that resource** and registered in the EDC during publication of the Self-Description,

so that I can ensure access is only provided to my resources based on the policies I have defined.

---

**+Technical Description+**

There is a dependency to integration of Aruba Proxy Gateway to also support Aruba Security Credentials within policy rules (ODRL).

see as an example the sample from EDC transfer sample documented by Szymon:

\[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-edc/-/blob/develop/README.MD?ref_type=heads\]

Sequence diagram:

*\[image: image-2024-12-04-09-22-40-204.png\]*

Note that during the validation the contract negotiation is in state "AGREEING".

**Context:**

Security attribute "Consumer"

\[REDACTED\]

*\[image: image-2024-12-18-14-39-07-959.png\]*

Access Policy:

\[REDACTED\]

---

**++**

**Info for PSO on testing:**

Focus on acceptance criteria two scenarios for testing.

\*\*

**+Acceptance Criteria+**

- Only the security attribute "CONSUMER" is checked for a Contract Request Message (Note: other policies will be implemented at a later point).
- -In case the policy is valid,- validation is complied, the contract negotiation is in state "AGREED"
- -In case the policy is not valid,- validation is not complied, the contract negotiation is in state "TERMINATED"

+**Scenario One:\[negotiation request is successful\]**+

Given:

- SD is created on the agent of the participate who is a Provider in this case
- Participate agent with security attribute "Consumer 'has been added

When:

- The Consumer initiates the contract negotiation request

Then:

- The contract negotiation is in state "AGREED"

**+Scenario 2+** \[negotiation request is NOT successful\]

Given:

- SD is created on the agent of the participate who is a Provider in this case
- Participate agent with security attribute does NOT have "Consumer " added but other attributes

When:

- The Consumer initiates the contract negotiation request

Then:

- the contract negotiation is in state "TERMINATED"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6110 - A Provider verifies the consumption access policies of an application resource consumption request](../README.md) (Epic)

