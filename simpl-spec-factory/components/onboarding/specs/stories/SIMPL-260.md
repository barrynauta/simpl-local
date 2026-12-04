# SIMPL-260: [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-04-30, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-260 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user of an applicant dataspace participant, responsible for onboarding the applicant dataspace participant, with an account in the dataspace governance authority

**I want** to

access the Restricted Dataspace Onboarding Site through keycloak configured into the dataspace governance authority agent (Tier 1)

**So that**

I access the Public Dataspace Onboarding Site

Linked Sovereign X US ID: ARU_US_005

Acceptance Criteria:\
# Given that I am a user of an applicant dataspace participant with an account in the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into the dataspace governance authority agent (Tier 1).\
# Given that I am redirected to the keycloak login page, when I enter valid login credentials for the dataspace governance authority, I should be authenticated successfully.\
# Given that I am authenticated successfully by the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site again, I should be granted access and directed to the onboarding procedure form.
