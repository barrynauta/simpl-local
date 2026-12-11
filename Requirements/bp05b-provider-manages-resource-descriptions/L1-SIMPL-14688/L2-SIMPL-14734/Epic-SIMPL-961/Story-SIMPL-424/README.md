<!--
key: SIMPL-424
type: Story
summary: UI for definition of usage policies
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-961]
created: 2024-05-24
updated: 2026-12-01
-->

# SIMPL-424 - UI for definition of usage policies

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14734](../../README.md) (L2) › [SIMPL-961](../README.md) (Epic) › SIMPL-424 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Provider, creating a Self-Description through a UI,

I want to have an extension of the Self-description UI for creating a Usage Policy that will be assigned to the Self-Description

So that I can define the usage policy for the Self-Description being created, i.e. define the constraints under which a consumer can use my resource

---

**Technical Detail**

The new sd-creator-frontend (https://strive.devops.t-systems. net/jira/browse/SIMPL-1083) should be extended with the capabilities to set the parameters for the usage policies. The supported usage policies are described in \[REDACTED\]

It should be possible in the UI to describe one or more constraints for the usage of the data. The supported types of constraints are:

1. Restricted Number of Usages (one parameter that is the number of allowed access to the dataset)
2. Duration-restricted Data Usage (two date time parameter that describe the from and until of usage)
3. Deletion after usage (no parameter)

It should be possible to add constraints and set the parameter. The backend will later translate those into valid ODRL Policies.

\[https://www.w3.org/TR/odrl-model/\]

**Mock**

!usage policy.png|width=528,height=364!

**AC:**

1. Three different types of usage policy constraint are supported
2. The user can add more constraints with a button
3. The user can remove constraints with a button
4. Depending on the type 0, 1 or 2 parameters are set
5. After pressing the "save button" the parameters are passed to the API (SIMPL-3241) and the usage policie(s) are attached to the SD

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-961 - A Provider assigns usage policies to a new resource description by using policy template via UI](../README.md) (Epic)

