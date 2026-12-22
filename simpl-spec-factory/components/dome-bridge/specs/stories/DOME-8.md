# DOME-8: [UI] Consumer selects the DOME Marketplace scope and sees where each result comes from
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Consumer,  
**I want** to choose the DOME Marketplace as an extra scope on the search page and see which results come from DOME,  
**so that** I can tell DOME offerings apart from resources of my data space.

Traces to: DOME-R05, DOME-R07, DOME-R10, BP-DOME.03, BP-DOME.05, AD-04, I4

### How

Catalogue Client Application search page. The DOME scope control is shown only when getSearchScopes lists DOME. The DOME list has its own paging control, which sends domePage and domeSize (default size 20; step 2, V24). Texts by role, defined in step 4.

### Notes

- *Step 4:* screen texts and layout are defined in 04-ux-ui; the criteria refer to texts by role.

Priority: P1

Independent test: with discovery enabled, the search page shows the DOME scope control; selecting it and searching shows a DOME result with the origin label.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R05  
**Given** discovery is enabled  
**And** I am signed in as a Consumer  
**When** I open the search page  
**Then** I see the DOME scope control  
**And** it is not selected

**AC2 (main)**  
Traces to: DOME-R05  
**Given** no discovery configuration exists  
**And** I am signed in as a Consumer  
**When** I open the search page  
**Then** I do not see the DOME scope control

**AC3 (main)**  
Traces to: DOME-R07  
**Given** discovery is enabled  
**And** DOME holds the offering Translation AI  
**And** I selected the DOME scope control  
**When** I search for translation  
**Then** I see Translation AI with the DOME origin label  
**And** its link opens the offering in DOME in a new tab

**AC4 (main)**  
Traces to: DOME-R10  
**Given** discovery is enabled  
**And** DOME results are degraded  
**And** I selected the DOME scope control  
**When** I search for weather  
**Then** I see the data space results  
**And** I see the DOME unavailable notice

**AC5 (corner)**  
Traces to: DOME-R07  
**Given** DOME results are shown  
**When** I use a screen reader on a DOME result  
**Then** the DOME origin label is read as text, not given by colour only

**AC6 (corner)**  
Traces to: DOME-R05  
**Given** discovery is enabled  
**When** I reach the DOME scope control with the keyboard only  
**Then** I can select it with the space key

**AC7 (main)**  
Traces to: DOME-R07  
**Given** discovery is enabled  
**And** DOME holds the offering Translation AI with the provider contact point support@translation-ai.example  
**And** I searched for translation with the DOME scope selected  
**When** I open the result Translation AI  
**Then** I see the offering information  
**And** the provider contact point support@translation-ai.example  
**And** a link to the offering in DOME

**AC8 (corner)**  
Traces to: DOME-R11  
**Given** discovery is enabled  
**And** the DOME part of the answer has status ERROR  
**And** I selected the DOME scope control  
**When** I search for weather  
**Then** I see the data space results  
**And** I see the generic DOME error notice

**AC9 (corner)**  
Traces to: DOME-R27  
**Given** discovery is enabled  
**And** the DOME block names colour in unsupportedCriteria  
**When** I see the results of that search  
**Then** I see a notice that names colour as a criterion DOME did not apply

**AC10 (corner)**  
Traces to: DOME-R07, AD-04, I4, quickSearch  
**Given** discovery is enabled  
**And** DOME holds 25 offerings that match translation  
**And** I searched for translation with the DOME scope selected  
**And** I see 20 DOME results  
**When** I use the next page control of the DOME list  
**Then** the search is sent with domePage 1 and domeSize 20  
**And** I see 5 DOME results
