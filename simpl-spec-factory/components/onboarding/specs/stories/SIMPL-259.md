# SIMPL-259: [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access denied
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-04-30, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-259 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user of an applicant dataspace participant, responsible for onboarding the applicant dataspace participant, without any account in the dataspace governance authority

**I want** to

access the Restricted Dataspace Onboarding Site through keycloak configured into the dataspace governance authority agent (Tier 1)

**So that**

I cannot login into the restricted to registered users Public Dataspace Onboarding Site

Linked Sovereign X US ID: ARU_US_005

Acceptance Criteria:\
# Given that I am a user of an applicant dataspace participant without any account in the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into the dataspace governance authority agent (Tier 1).\
# Given that I am redirected to the keycloak login page, when I enter an invalid login credentials for the dataspace governance authority, I should not be authenticated successfully.\
# An applicant dataspace participant user login is rejected.
