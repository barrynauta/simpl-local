# SIMPL-272: [UI] Onboarding administration dashboard for users with NOTARY role – access granted
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-04-30, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-272 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the NOTARY role

**I want** to

access the administration dashboard of the Public Dataspace Onboarding Site through keycloak configured into my agent (Tier 1)

**So that**

I can manage the onboarding requests

Linked Sovereign X US ID: ARU_US_031

Acceptance Criteria:\
# Given that I am a dataspace governance authority user with the NOTARY role, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into my agent (Tier 1).\
# Given that I am redirected to the keycloak login page, when I enter valid login credentials for my agent, I should be authenticated successfully.\
# Given that I am authenticated successfully by my agent, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site again, I should be granted access and directed to the main page or dashboard of the administration area.
