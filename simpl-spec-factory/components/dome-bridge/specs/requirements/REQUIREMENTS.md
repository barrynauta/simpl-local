# DOME Marketplace Bridge: requirements (step 1)

Status: approved 21 Dec 2026, re-approved 22 Dec 2026; validation/approvals.json holds the approved version. Approver: business owner (Simpl-Open product owner for the DOME extension).

"People write" means human-dictated. Thirteen requirements rest on public sources; fourteen were taken over by the business owner as dictation on 21 Dec 2026 (Q0). Every requirement names its source. Nothing in it is invented. Where the sources are silent or disagree, the point is a question in [QUESTIONS.md](QUESTIONS.md) with a proposed answer, not a requirement.

**Input rule.** The spec-lifecycle method allows only public programme material as input, never correspondence, meeting notes or contract material. Only BP02 and BP06 (and WEB, a public community event) meet that rule. D131 is a contractor deliverable and SR6 and RI2 are internal reviews. Requirements that rest on them are marked "internal" in the Class column: they count only once the business owner confirms them as dictation (Q0). The business owner did so on 21 Dec 2026: those fourteen now read "dictated 21 Dec 2026". The run is held at data level 1 (STD-15): the input is public programme material and the owner's dictation.

Sources used:

| Key | Source | Date | Class |
|---|---|---|---|---|
| BP06 | Published BP06 v2.0, high-level requirements 6.8 to 6.10 (SIMPL-6760 to SIMPL-6762) and step BP06.12, code.europa.eu foundations/business-processes | revised 30 Sep 2026, captured 5 Oct 2026 | public |
| BP02 | Published BP02F (5 HLRs, 5 steps), BP02G (1 HLR, 1 step), SA12 (3 HLRs, 2 steps), same repository | 28 to 30 Sep 2026 | public |
| WEB | Simpl-Open community preview webinar "DOME and Monetisation" | 28 Oct 2026 | public |
| D131 | SC3 D1.3.1 Simpl-Open Architecture Impact Analysis and Implementation Roadmap, v0.3 (service cards, NFR table, roadmap table 41) | v0.3, 8 Dec 2026 | internal |
| SR6 | SC-3 sprint 6 review: discovery configuration API, search client, query mapper adapter contract | 18 Dec 2026 | internal |
| RI2 | RI-DOME-02 roadmap item v10 and its review | 23 Nov 2026 | internal |

A requirement is "public" when at least one public source carries it; otherwise it is "internal".

## 1. Purpose

Simpl-Open data spaces and the DOME Marketplace (Distributed Open Marketplace for Europe) do not see each other today. The DOME Marketplace Bridge lets a Consumer of a Simpl-Open data space find DOME offerings with the normal Simpl-Open search, and lets the Governance Authority make the data space AI services visible in DOME as offerings. Providers gain visibility outside their data space; Consumers gain a wider search without leaving Simpl-Open.

## 2. Scope

| In scope | Out of scope |
|---|---|
| Enabling, viewing, updating and removing the DOME discovery configuration of a data space (BP02G) | Contracting, provisioning and consumption of DOME offerings (D131) |
| Searching the DOME Marketplace as an extra search scope and showing DOME offerings beside data space results (BP06.12) | Replicating DOME offerings into the Simpl-Open catalogue (D131) |
| Requesting, recording, updating and deactivating the onboarding of the data space into DOME (BP02F) | The onboarding decision itself, taken by DOME in its own portal (D131) |
| Loading the DOME search schema and the DOME publication schema into the Schema Manager (BP02G, BP02F) | Selecting which AI services are published (outside SA12, D131) |
| Publishing data space AI services as DOME offerings, keeping them aligned and withdrawing them (SA12) | Hosting or running AI services in DOME; DOME is a discovery and exposure layer (D131) |
| | Agentic AI and the AI services themselves (AI/ML extension, WEB) |
| | Billing through DOME (WEB: possible for a Governance Authority, not part of this integration) |

## 3. Actors

| Actor | Who | Note |
|---|---|---|
| Federation Manager | A user of the Governance Authority with the Federation Manager role (default role for the DOME configuration, D131) | Configures discovery, onboarding and the publication connection |
| Consumer | A participant user who searches the data space catalogues (BP06) | Selects the DOME search scope |
| Governance Authority AI services | The AI services of the Governance Authority, defined by the SC3 AI extension (D131) | Ask for publication, alignment and withdrawal of AI services marked for publication |
| Query Mapper Adapter | Component of the Catalogue Service (D131) | Sends DOME-scoped searches to the Bridge and merges the results |
| Schema Manager | Schema repository of Simpl-Open (D131) | Holds the DOME search schema and the DOME publication schema |
| DOME Marketplace | External marketplace, TM Forum Product Catalogue Management interface TMF620 v4 (D131) | Answers searches without credentials; takes the onboarding decision; holds the offerings |

## 4. Requirements

### 4.1 Discovery (BP02G, BP06.12; release JELGAVA)

| Id | Requirement | Source | Rationale | Class |
|---|---|---|---|---|
| DOME-R01 | The Federation Manager can enable the DOME Marketplace as a search scope of the data space, for one of the DOME environments declared for the deployment. One discovery configuration is active per data space (Q9). | BP02 (BP02G, SIMPL-6752); SR6 (list of declared DOME environments) | A data space chooses to open its search to DOME. | public, environment list dictated 21 Dec 2026 |
| DOME-R02 | The Federation Manager can view, update and remove the DOME discovery configuration. An update or a removal is refused when the configuration was changed by someone else since it was read. | SR6 (delete with version check); D131 (Search engine card) | Two managers must not overwrite each other without knowing. | dictated 21 Dec 2026 |
| DOME-R03 | Enabling DOME discovery needs no onboarding into DOME and no DOME credentials. | D131 (BP02G) | The DOME catalogue is searchable without credentials. | dictated 21 Dec 2026 |
| DOME-R04 | When DOME discovery is enabled, the DOME search schema is available in the Schema Manager as a schema type of its own. It defines the fields a Consumer can search in DOME and the DOME offering properties shown. | BP02 (BP02G); D131 (Schema Management card, glossary) | Search fields are configuration, not code (NFR03). | public |
| DOME-R05 | A Consumer can add the DOME Marketplace as a search scope only when DOME discovery is enabled for the data space. DOME is queried only when the Consumer selects it. | BP06 (6.8, SIMPL-6760) | DOME is an opt-in scope. | public |
| DOME-R06 | The Governance Authority forwards the Consumer search to the DOME Marketplace and receives the offerings that match the search criteria. | BP06 (6.9, SIMPL-6761) | The Consumer never calls DOME directly. | public |
| DOME-R07 | The Governance Authority returns the DOME offerings together with the results of the other selected search scopes, in a list of their own that is not interleaved with the others; each list has its own total and paging (Q7). Each DOME offering shows its DOME origin and a link to the offering in DOME. Each DOME offering also gives the offering information and the provider contact points that DOME provides, even when they are not search fields (Q12, V4). | BP06 (6.10, SIMPL-6762, step BP06.12, outcome); SR6 ("origin DOME" attribute) | The Consumer sees one result view, knows where each result comes from and can reach the provider, because contracting happens outside Simpl-Open. | public |
| DOME-R08 | DOME offerings are read at search time and are not stored in Simpl-Open; DOME stays authoritative for them. DOME offerings do not pass the Simpl-Open policy-based filtering. | D131 (BP06 constraints, Catalogue Service card) | No replication, no stale copies. | dictated 21 Dec 2026 |
| DOME-R09 | The quick-search attributes sent to DOME are set at deployment. The default set is name, description, category name and product specification name. | SR6 | Data spaces differ in what they want to match. | dictated 21 Dec 2026 |
| DOME-R10 | A failure or a slow answer of DOME does not make the Simpl-Open search fail: the results of the data space catalogues are returned and the DOME results are reported as degraded. Each DOME call waits at most 5 seconds and is retried once, and DOME calls stop for 30 seconds after 5 failures in a row (Q6, confirmed by the architect with step 2, V31). | D131 (NFR02, NFR12) | DOME is outside the data space's control. | dictated 21 Dec 2026 |
| DOME-R11 | An error returned by DOME is recorded in the technical log without its details reaching the Consumer; the Consumer sees the DOME part as degraded (DOME-R10). Only a fault of the Bridge itself reaches the Consumer as a generic error. | D131 (NFR11, NFR14, Schema Management constraints) | No internal details in user-facing errors. | dictated 21 Dec 2026 |
| DOME-R27 | A Consumer can use advanced search with the DOME Marketplace scope. The advanced search criteria are mapped with the DOME search schema (DOME-R04); a criterion that DOME cannot take is reported to the Consumer. The quality filter and the quality rating apply to data space results only, because DOME has no quality profile. | BP06 (step BP06.12, "Both quick and advanced search are supported"; step BP06.01, quality filter) | The Consumer gets the same search options as for the data space, as far as DOME has them. | public |

### 4.2 Onboarding into DOME (BP02F; releases KOPRIVNICA and LYON)

| Id | Requirement | Source | Rationale | Class |
|---|---|---|---|---|
| DOME-R12 | The Federation Manager can request the onboarding of the data space into the DOME Marketplace from Simpl-Open. Simpl-Open prepares the request with the information DOME requires for onboarding, and the Federation Manager sends it to DOME through the channel DOME gives, until DOME names an interface for it (Q14). The same holds when a pending request is withdrawn. A request that is still requested or waiting for clarification can be withdrawn by the Federation Manager. | BP02 (BP02F, SIMPL-6747 to 6751; HLR 2F.1); D131 (Marketplace card) | Onboarding is the precondition for publishing (WEB). | public |
| DOME-R13 | The onboarding decision is taken by DOME in its own portal. DOME may ask for clarification or a correction of the request; the Federation Manager can answer it from Simpl-Open by sending a correction or additional information or documents: Simpl-Open prepares the correction, and the Federation Manager sends it through the channel DOME gives (Q14). Simpl-Open records the result: approved, rejected, or clarification requested, and shows clarification requested as pending until DOME approves or rejects. Simpl-Open does not read the decision from DOME: the Federation Manager enters the result (A5). | D131 (Marketplace card constraints) | DOME owns its membership. | dictated 21 Dec 2026 |
| DOME-R14 | After DOME approves, the Federation Manager configures the publication connection with the DOME credentials of the data space. The credentials are kept for the Bridge only. They are removed when the onboarding is deactivated and the Federation Manager can replace them. | D131 (Marketplace card assumptions, Bridge card: machine credential and access token) | Publication needs credentials; search does not. | dictated 21 Dec 2026 |
| DOME-R15 | When the publication connection is configured, the DOME publication schema is available in the Schema Manager as a schema type of its own, distinct from the DOME search schema. It defines how data space AI services are described as DOME offerings. | BP02 (BP02F.03, SIMPL-6748); D131 (Schema Management card, glossary) | The mapping is configuration held by the Governance Authority. See Q1. | public |
| DOME-R16 | The Federation Manager can update the onboarding profile of the data space once the data space is connected. The change shows as done only after DOME confirms it; if DOME refuses it, the change is not applied and the refusal is reported. | BP02 (BP02F); D131 (Marketplace card) | The data space's presentation in DOME changes over time. | public |
| DOME-R17 | The Federation Manager can deactivate the onboarding of the data space. Deactivation first withdraws every published offering of the data space; if a withdrawal fails, the deactivation stops and reports which offerings are still published (Q3). | BP02 (BP02F); D131 (Marketplace card) | A data space can leave DOME. See Q3. | public |

### 4.3 Publication of AI services (SA12; releases MARIBOR and NITRA)

| Id | Requirement | Source | Rationale | Class |
|---|---|---|---|---|
| DOME-R18 | When a data space AI service is flagged for publication, the Governance Authority AI services order its publication and it is published as a DOME offering. If DOME rejects the offering, the rejection reason is recorded and can be read by the requester; a rejection is not retried. Only technical errors (DOME unavailable, timeout) are retried, with increasing delay, up to 3 times, and then the offering is recorded as FAILED with the reason (Q11, confirmed by the architect with step 2, V31). A FAILED offering can be submitted again, or withdrawn when its publication flag is removed. | BP02 (SA12, SIMPL-6755); D131 (Marketplace SA12 card) | Wider visibility of data space AI services. | public |
| DOME-R19 | Simpl-Open is the authoritative source of a published AI service: a change or a new version in Simpl-Open is propagated to its DOME offering. A new version is aligned in place: the existing DOME offering is updated, so DOME is never left without an offering for the AI service. A failure follows DOME-R18. | BP02 (SA12, SIMPL-6756); WEB | DOME must not drift from the data space. | public |
| DOME-R20 | A published DOME offering can be withdrawn, when the AI service is decommissioned, is no longer eligible for publication, is no longer discoverable in the data space, or is no longer to be published in DOME. Withdrawals ordered by a deactivation follow DOME-R17; a failure follows DOME-R18. | BP02 (SA12, SIMPL-6757); WEB | Retirement must reach DOME. | public |
| DOME-R21 | Contracting, provisioning and consumption of DOME offerings stay outside the integration; DOME does not host or run the AI service. | D131 | Scope boundary. | dictated 21 Dec 2026 |

### 4.4 Cross-cutting

| Id | Requirement | Source | Rationale | Class |
|---|---|---|---|---|
| DOME-R22 | The Bridge is the only Simpl-Open component that calls DOME, and it is not exposed outside the Governance Authority agent. The Query Mapper Adapter calls it with a service account. | D131 (Bridge card, NFR06, NFR14, ADR-02 of RI-DOME-01) | One place for the DOME interface, its credentials and its mapping. | dictated 21 Dec 2026 |
| DOME-R23 | Changes to the DOME configuration (discovery, onboarding, publication connection) are allowed only to the Federation Manager role, checked by Tier 1 Authorisation and again by the Bridge. Only the Governance Authority AI services, with their own service account, can order the publication, alignment or withdrawal of an offering (A4); the Federation Manager role can view the configuration and the onboarding status. Every configuration change and every publication action is recorded with user, time and result. | D131 (NFR14); SR6 (role and token rejection demonstrated) | Defence in depth. | dictated 21 Dec 2026 |
| DOME-R24 | The Bridge keeps its state only in the PostgreSQL database of the Governance Authority agent, exposes health endpoints, can run with several replicas and is deployed as a sub-chart of the Governance Authority agent. The exception is the DOME credentials, which stay in the secret store (Q4). | D131 (NFR02, NFR09, NFR13) | Same operations model as the rest of the agent. | dictated 21 Dec 2026 |

## 5. Process steps

Happy path first, then the failure exits. The official step ids are given where the source has them.

| Id | Step | Official step | Actor | Requirements | Failure exits |
|---|---|---|---|---|---|
| BP-DOME.01 | Federation Manager enables DOME discovery for a declared DOME environment | BP02G.01 | Federation Manager | DOME-R01, DOME-R03, DOME-R04, DOME-R23 | environment not declared; caller lacks the role; DOME search schema cannot be loaded (Q8) |
| BP-DOME.02 | Federation Manager updates or removes the discovery configuration | BP02G (maintenance, SR6) | Federation Manager | DOME-R02, DOME-R23 | configuration changed since it was read |
| BP-DOME.03 | Consumer selects the DOME Marketplace as a search scope | BP06.01, 6.8 | Consumer | DOME-R05 | DOME discovery not enabled: the scope is not offered |
| BP-DOME.04 | Governance Authority forwards the search to DOME | BP06.12, 6.9 | Query Mapper Adapter, Bridge | DOME-R06, DOME-R09, DOME-R22, DOME-R27 | DOME unavailable or too slow: results degraded (DOME-R10); DOME returns an error (DOME-R11) |
| BP-DOME.05 | Governance Authority aggregates and returns the results | BP06.12, 6.10 | Query Mapper Adapter | DOME-R07, DOME-R08 | DOME part degraded (DOME-R10) |
| BP-DOME.06 | Federation Manager requests onboarding of the data space into DOME, with the request prepared in Simpl-Open with the information DOME requires and sent through the channel DOME gives, or withdraws a pending request | BP02F.01 | Federation Manager | DOME-R12, DOME-R23 | onboarding already requested or active; request not pending, so it cannot be withdrawn |
| BP-DOME.07 | DOME decides or asks for clarification; the Federation Manager answers a clarification with a correction prepared in Simpl-Open and enters the result; Simpl-Open records it | BP02F.01, BP02F.02 | DOME, Federation Manager | DOME-R13 | DOME rejects: no publication possible |
| BP-DOME.08 | Federation Manager configures the publication connection; the DOME publication schema is loaded | BP02F.03 | Federation Manager | DOME-R14, DOME-R15 | credentials refused by DOME; schema cannot be loaded |
| BP-DOME.09 | Federation Manager updates the onboarding profile | BP02F.04 | Federation Manager | DOME-R16 | onboarding not connected; DOME refuses the change |
| BP-DOME.10 | Federation Manager deactivates the onboarding, and removes the DOME credential secret by hand if the Bridge may not delete it | BP02F.05 | Federation Manager | DOME-R17 | offerings still published (Q3) |
| BP-DOME.11 | AI service published as a DOME offering | SA12.01 | Governance Authority AI services, Bridge | DOME-R18, DOME-R21 | data space not onboarded; DOME refuses the offering (Q11) |
| BP-DOME.12 | Change or new version propagated; offering withdrawn | SA12.02 | Governance Authority AI services, Bridge | DOME-R19, DOME-R20 | offering unknown in DOME; DOME unavailable (Q11) |

### Onboarding states

| State | Moves |
|---|---|
| Requested | from none, Rejected, Withdrawn or Deactivated by a request (DOME-R12); to Approved, Rejected or Clarification requested when the Federation Manager enters the DOME result (DOME-R13); to Withdrawn when the Federation Manager withdraws the request (DOME-R12) |
| Clarification requested | to Approved or Rejected when the result is entered (DOME-R13); stays when DOME asks again and that is entered (DOME-R13); to Withdrawn when the Federation Manager withdraws the request (DOME-R12) |
| Approved | to Connected when the publication connection is configured (DOME-R14, DOME-R15); to Deactivating (DOME-R17) |
| Rejected | to Requested by a new request (DOME-R12) |
| Withdrawn | to Requested by a new request (DOME-R12) |
| Connected | stays Connected when the profile is updated after DOME confirms (DOME-R16) or the credentials are replaced (DOME-R14); to Deactivating (DOME-R17). Only Connected allows publication and a profile update |
| Deactivating | to Deactivated when every published offering is withdrawn (DOME-R17); back to Connected when a withdrawal fails (DOME-R17) |
| Deactivated | to Requested by a new request (DOME-R12); the credentials are removed (DOME-R14) |

Note: BP-DOME.06 to BP-DOME.10 were drafted from the D1.3.1 description of BP02F and checked against the published page on 21 Dec 2026 (Q5). The clarification loop of BP02F.02 is covered by DOME-R13 since Q13 and V1.

## 6. Quality targets

The sources give qualitative targets only (D131, NFR table). The numbers below are proposals of the business owner of 21 Dec 2026 (V7), confirmed by the architect with the step 2 approval (step 2, V31).

| Id | Target | Source | Class |
|---|---|---|---|
| DOME-R25 | A search that includes DOME returns the data space results within 12 seconds even when DOME does not answer, because the time and the retries given to DOME are limited and DOME calls stop while DOME fails (limits in DOME-R10). | D131 (NFR12) | dictated 21 Dec 2026 |
| DOME-R26 | The Bridge is available whenever the Governance Authority agent is; it is restarted by the platform through its health endpoints. The Bridge is ready within 60 seconds after the agent is ready, reported by its health endpoint. | D131 (NFR02) | dictated 21 Dec 2026 |

## 7. Known limits

- DOME offerings are not filtered by Simpl-Open access policies (DOME-R08). A Consumer can see a DOME offering that the data space policies would not show for a data space resource.
- Search of DOME does not use the Simpl-Open federated search, which is single hop between data spaces (D131).
- Whether participants as well as the Governance Authority may publish AI services to DOME is pending with the owner of the AI services functional description (D131). This draft covers the Governance Authority only, as the business owner confirmed on 21 Dec 2026 (Q2); O1 stays open with that owner.

## 8. Open questions

In [QUESTIONS.md](QUESTIONS.md), ids Q0 to Q14, V1 to V12, and O1 to O4 open with other owners.
