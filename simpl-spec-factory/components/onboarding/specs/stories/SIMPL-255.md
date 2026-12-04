# SIMPL-255: [UI] Onboarding administration dashboard - access denied
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-04-30, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-255 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user without the T2IAA_M role

**I want** to

access the administration dashboard of the Public Dataspace Onboarding Site through keycloak configured into my agent (Tier 1)

**So that**

I cannot see into the administration dashboard

Linked Sovereign X US ID: ARU_US_001

Acceptance Criteria:\
# A dataspace governance authority user accesses the keycloak login page for the public dataspace onboarding site by clicking on the login button.\
# A dataspace governance authority user fills the login form composed of username and password\
# A dataspace governance authority user without T2IAA_M role access to the administration panel of the Public Dataspace Onboarding Site is rejected.
