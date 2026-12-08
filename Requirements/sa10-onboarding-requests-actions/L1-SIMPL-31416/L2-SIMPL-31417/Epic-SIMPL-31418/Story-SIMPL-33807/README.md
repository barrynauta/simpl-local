<!--
key: SIMPL-33807
type: Story
summary: "[API] Delete applicant email from participant profile"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31418]
created: 2026-09-23
updated: 2026-12-01
-->

# SIMPL-33807 - [API] Delete applicant email from participant profile

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31416](../../../README.md) (L1) › [SIMPL-31417](../../README.md) (L2) › [SIMPL-31418](../README.md) (Epic) › SIMPL-33807 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

The deletion of a user account is

**As a**

dataspace agent component

**I want to**

via API, remove applicant contact data from a participant during batch account deletion

**So that**

applicant data can be removed when an applicant account is delete from the platform

**Acceptance criteria:**

1. **GIVEN** I am a Governance Authority agent component\
    **AND** the participant contains an applicant email\
    **WHEN** the component sends `DELETE /tier1/v2/participants/{participantId}/applicant/email`\
    **THEN** the Identity Provider deletes the applicant email from the participant\
    **AND** the API returns HTTP `204 No Content` with no response body\
    **AND** the applicant email is removed from the participant profile
2. **GIVEN** I am a Governance Authority agent component\
    **AND** the participant does not contain an applicant email\
    **WHEN** the component sends `DELETE /tier1/v2``/participants/{participantId}/applicant``/email`\
    **THEN** the participant remains without an applicant email\
    **AND** the API returns HTTP `204 No Content` with no response body.
3. **GIVEN** I am a Governance Authority agent component\
    **AND** `participantId` is not in UUID format\
    **WHEN** the component sends `DELETE /tier1/v2/``participants/{participantId}/applicant``/email`\
    **THEN** the API returns HTTP `400 Bad Request`.
4. **GIVEN** I am a Governance Authority agent component\
    **AND** `participantId` is in UUID format\
    **AND** no participant exists with that `participantId`\
    **WHEN** the component sends `DELETE `{{/tier1/v2/}}`participants/{participantId}/applicant``/email`\
    **THEN** the API returns HTTP `404 Not Found`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31418 - Applicant deletes personal information from onboarding applications](../README.md) (Epic)

