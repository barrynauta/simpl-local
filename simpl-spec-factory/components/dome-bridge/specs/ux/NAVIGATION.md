# DOME Marketplace Bridge: navigation (step 4)

Status: draft. Approver: designer. Channel: web.

Traces to: DOME-8, DOME-20, DOME-21, DOME-22, DOME-23

## Per role

| Role | Lands on | Reaches the process by | Where actions lead |
|---|---|---|---|
| Consumer | the existing landing page of the Catalogue Client Application (unchanged) | the existing search entry, then the DOME scope control on SC1 | result name: D1; View in DOME: DOME, new tab; close D1: SC1 |
| Federation Manager | the existing landing page of the Governance Authority UI (unchanged) | menu `nav.dome`: `nav.dome.discovery` (SC2), `nav.dome.onboarding` (SC3) | SC2: D2; SC3: D3, D4, SC4; SC4: back to SC3 |
| Other users of the GA UI | unchanged | no DOME menu entries (U8); a direct address shows `error.forbidden` | none |
| GA AI services | no screen: publication runs over the API only | | |

## Diagram

```mermaid
flowchart LR
  subgraph CCA[Catalogue Client Application, Consumer]
    S1[SC1 Catalogue search] -->|open a DOME result| D1[D1 Offering details]
    D1 -->|close| S1
    S1 -->|View in DOME| EXT[DOME, new tab]
    D1 -->|View in DOME| EXT
  end
  subgraph GAUI[Governance Authority UI, Federation Manager]
    M[Menu DOME Marketplace] --> S2[SC2 DOME discovery]
    M --> S3[SC3 DOME onboarding]
    S2 -->|remove| D2[D2 Confirm removal]
    D2 --> S2
    S3 -->|withdraw| D3[D3 Confirm withdrawal]
    D3 --> S3
    S3 -->|deactivate| D4[D4 Confirm deactivation]
    D4 --> S3
    S3 -->|change profile| S4[SC4 DOME profile]
    S4 -->|back| S3
  end
```
