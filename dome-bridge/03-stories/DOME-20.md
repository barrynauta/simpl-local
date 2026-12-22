# DOME-20: [UI] Federation Manager manages the DOME discovery configuration on screen
- Status: Draft
- Type: Story
- Created: 2026-12-22
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to enable, view, change and remove DOME discovery on the Governance Authority screens,  
**so that** I can configure the DOME search scope without calling the API.

Traces to: DOME-R01, DOME-R02, BP-DOME.01, BP-DOME.02, I1, I2, listDomeEnvironments, getDiscoveryConfiguration, putDiscoveryConfiguration, deleteDiscoveryConfiguration

### How

Governance Authority UI, discovery configuration screen. Owner: GA UI team. Texts by role, defined in step 4.

### Notes

- *Step 3, V6:* screen texts and layout are defined in 04-ux-ui; the criteria refer to texts by role.

Priority: P2

Independent test: with the environment sandbox declared and no configuration, the screen offers sandbox; after enabling, it shows sandbox as configured.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R01, listDomeEnvironments, putDiscoveryConfiguration  
**Given** I am signed in with the Federation Manager role  
**And** no discovery configuration exists  
**And** the deployment declares the DOME environment sandbox  
**When** I choose sandbox and enable DOME discovery  
**Then** the screen shows the configuration with environment sandbox

**AC2 (main)**  
Traces to: DOME-R02, getDiscoveryConfiguration  
**Given** I am signed in with the Federation Manager role  
**And** discovery is enabled with environment sandbox  
**When** I open the discovery configuration screen  
**Then** I see environment sandbox and the quick-search attributes

**AC3 (main)**  
Traces to: DOME-R02, putDiscoveryConfiguration  
**Given** I am signed in with the Federation Manager role  
**And** discovery is enabled with environment sandbox  
**And** the deployment declares the DOME environment production  
**When** I change the environment to production  
**Then** the screen shows environment production

**AC4 (main)**  
Traces to: DOME-R02, deleteDiscoveryConfiguration  
**Given** I am signed in with the Federation Manager role  
**And** discovery is enabled  
**When** I remove the configuration  
**Then** the screen shows that DOME discovery is not enabled

**AC5 (corner)**  
Traces to: DOME-R02, putDiscoveryConfiguration  
**Given** I am signed in with the Federation Manager role  
**And** the configuration was changed by someone else since I opened the screen  
**When** I save my change  
**Then** I see the version conflict notice  
**And** the screen shows the current configuration

**AC6 (corner)**  
Traces to: DOME-R01, putDiscoveryConfiguration  
**Given** I am signed in with the Federation Manager role  
**And** the DOME search schema cannot be loaded  
**When** I enable DOME discovery  
**Then** I see the schema error notice  
**And** the screen shows that DOME discovery is not enabled
