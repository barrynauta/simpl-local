<!--
key: SIMPL-241
type: Story
summary: Deploy signer service
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
release: [Minor Release Q3-2024]
parents: [SIMPL-2292]
created: 2024-04-29
updated: 2026-12-01
-->

# SIMPL-241 - Deploy signer service

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2292](../README.md) (Epic) › SIMPL-241 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

Create the helm charts for the deployment of the Gaia-X XSFC TSA signer service. Deploy the helm chart in the development kubernates cluster. Set up the token to sign SD

`AC:`

- The Signer application is deployed on the development K8 cluster
- The deployed Signer is accessible at the designated URL \[\[REDACTED\]|\[REDACTED\]\]
- Core features of the Signer are functional, including:
  - Signing of SDs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2292 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (Epic)

