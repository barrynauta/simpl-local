<!--
key: SIMPL-5130
type: Story
summary: Sign contract agreement
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-16203]
created: 2024-09-23
updated: 2026-12-01
-->

# SIMPL-5130 - Sign contract agreement

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16705](../../../README.md) (L1) › [SIMPL-16703](../../README.md) (L2) › [SIMPL-16203](../README.md) (Epic) › SIMPL-5130 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Provider/Consumer

**I want**

to digitally sign a contract agreement

**So that**

I can establish proof of identity, intent, and agreement

As a result a contract agreement is digitally signed by a signing service

**Technical Details:**

- Use XFSC signer service [Eclipse Projects / xfsc / Trust Services / signer · GitLab](https://gitlab.eclipse.org/eclipse/xfsc/tsa/signer)
- The process starts with consuming a Kafka message and ends with producing a Kafka message

**Acceptance criteria:**

- Signing service returning a digitally signed copy of the contract agreement document

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16203 - Consumer signs the usage contract offer](../README.md) (Epic)

