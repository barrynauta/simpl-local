# Input specs: Contract Management

Frozen input set for the first full SAIL run of Contract Management, collected **2026-12-18** with step 10 (`collect_specs.py`, the manifest [`../sources.yaml`](../sources.yaml)). It replaces the set of 2026-10-29, which stays in the git history. As for every component, it holds only material that is published or approved for publication: no review comments, no Confluence pages. The factory works from these files only. Do not refresh them in place: a new copy is a new, dated input set.

## What is here

| Folder | Content | Source |
|---|---|---|
| `stories/` | 25 user stories: every approved story of the Jira component "Contract Management". 18 with their published text, 7 read from Jira (see below). Key, summary, status, dates and the description with the acceptance criteria. | The published requirements (code.europa.eu `simpl/simpl-open/foundations/requirements`, export of 2026-12-14); Jira SIMPL for the 7, converted by a local model (Mistral Small 3.2 through Ollama), all 7 with a word match of 1.000 against the source |
| `api/contract-manager-be/` | OpenAPI of the contract manager backend, 12 operations; unchanged since the October set | `.../contract-lifecycle-management/contract-manager/contract-manager-be`, commit `7aaafb7` (main, 2026-12-02) |
| `api/contract-ui-be/` | OpenAPI of the contract UI backend, 5 operations, plus `cdm.puml` and `flow.puml`. Changed since October: the offer decision values are `ACCEPTED` and `REJECTED` (were `accept`, `reject`), a new offer status `TERMINATED` (no decision within the offer timeout, default 7 days), a `409` when the offer is no longer `CREATED`, and a sentence on empty catalogue results | `.../contract-manager/contract-ui-be`, commit `f5448c1` (main, 2026-12-02) |
| `api/contract-consumption-adapter-be/` | OpenAPI of the contract consumption adapter (Tier 1), 9 operations. Context only: no story of this component describes it | `simpl/simpl-open/integration/resource-sharing/resource-sharing-runtime/resource-consumption/contract-consumption-adapter-be`, commit `59c9225` (main, 2026-12-02) |
| `functional/bp07-*/` | Business process BP07 "Establish usage contract" (BP71 to BP78 and the dynamic view); unchanged since May 2026 | code.europa.eu `simpl/simpl-open/foundations/business-processes`, commit `027b831` (develop, 2026-11-30), without the `media/` diagrams |
| `functional/bp10-*/` | Business process BP10 "Provider bills consumer based on resource consumption" (README only) | same commit; the newer develop version (10 Nov) only drops the source page metadata |

`SOURCES.json` holds the full commit ids, the story keys and a sha256 per file.

## Approved, but not yet published: 7 stories from Jira

The requirements export runs weekly, on Mondays (last: 2026-12-14). These 7 stories became "PBI Defined" on 2026-12-17, after that export, and should be published with the next one (2026-12-21). Their epics are already published. They are read from Jira, as the latest information; the manifest's `stories.source: "requirements, jira"` takes the published text wherever it exists, so a later collection picks up the published version.

- SIMPL-31053, SIMPL-31076, SIMPL-31115, SIMPL-31116, SIMPL-31117, SIMPL-31118: the usage contract lifecycle (revocation request and answer, suspension, reactivation request, reactivation, termination); epics SIMPL-27812 to SIMPL-27820, under BP11 in the requirements.
- SIMPL-34633: aggregated usage contract data (epic SIMPL-28889, BP12D).

## Not included, on purpose

- **8 stories still in review** (status "For PSO Review", "FOR SC TO RESPOND" or "PBI for SC review" on 2026-12-18): the 7 [API] stories written in October 2026 for the delivered APIs of R17 (SIMPL-35440, SIMPL-35526, SIMPL-35584, SIMPL-35677, SIMPL-35858, SIMPL-35863, SIMPL-35888) and SIMPL-37643 (Kafka dead letter topics). The behaviour of the delivered APIs is in the OpenAPI files. Once approved, the [API] stories can serve as a held-out check of the build.
- **Stories no longer in the component:** SIMPL-21963, SIMPL-22690 (replaced, out of scope in the requirements), SIMPL-32509, SIMPL-32511, SIMPL-35889 were in the October set and are no longer live stories of the component.
- **Upstream source code and tests**, also the repository READMEs. Spec-only generation.
- **Review comments**, roadmap item descriptions in Confluence, the Helm route values next to the OpenAPI, the business process diagrams (`media/`) and Figma designs.

## First observations

- **No published business process for the lifecycle.** The 6 lifecycle stories sit under BP11 in the requirements, but `business-processes` has no BP11 folder (main or develop). Their only functional source is the stories.
- **No published event contract** between the parties (Kafka topics, messages), as in October.
- **Signer, wallet and VC issuer** are outside the component; their contracts are not in this set (neighbours, as for Schema Manager run 3).
- The October digest (`../spec-digest.md`, D1 to D83) was made for the October set and the first prototype; the full run makes its decisions again with steps 20 to 30.

## Story index

| Key | Text | Kind | Given/When/Then | Status | Summary |
|---|---|---|---|---|---|
| [SIMPL-19824](stories/SIMPL-19824.md) | published | API | yes | DevTeam PBI is ready for Implementation check | [API] - API to verify existing usage contract |
| [SIMPL-19829](stories/SIMPL-19829.md) | published |  | yes | DevTeam PBI is ready for Implementation check | Provider creates the usage contract offer using Contract Manager API |
| [SIMPL-19927](stories/SIMPL-19927.md) | published |  | yes | DevTeam PBI is ready for Implementation check | Consumer stores signed usage contract securely in digital wallet |
| [SIMPL-19933](stories/SIMPL-19933.md) | published |  | yes | DevTeam PBI blocked | Provider Contract Manager to validate the usage contract offer signed by the Consumer |
| [SIMPL-19934](stories/SIMPL-19934.md) | published |  | yes | DevTeam PBI is ready for Implementation check | Provider signs the received contract previously signed by the Consumer |
| [SIMPL-19938](stories/SIMPL-19938.md) | published |  | yes | DevTeam PBI is ready for Implementation check | Provider stores signed usage contract securely in digital wallet |
| [SIMPL-21924](stories/SIMPL-21924.md) | published |  | yes | PBI Defined | [UI] Consumer requests a contract offer for using a resource via UI |
| [SIMPL-21928](stories/SIMPL-21928.md) | published |  | yes | DevTeam PBI is ready for Implementation check | Consumer signs the usage contract offer received from a Provider |
| [SIMPL-21948](stories/SIMPL-21948.md) | published |  | yes | DevTeam PBI blocked | Consumer validates the usage contract signed by the Provider |
| [SIMPL-21966](stories/SIMPL-21966.md) | published |  | yes | DevTeam PBI blocked | Provider notifies Consumer about incorrectly signed usage contract offer |
| [SIMPL-28846](stories/SIMPL-28846.md) | published |  | yes | DevTeam PBI is ready for Implementation check | Store uploaded Contract Clauses documents and generate hash metadata |
| [SIMPL-30959](stories/SIMPL-30959.md) | published |  | yes | PBI INTERNAL QA | A Consumer consults an overview of their usage contracts via UI |
| [SIMPL-30960](stories/SIMPL-30960.md) | published |  | yes | PBI INTERNAL QA | A Consumer consults the details of a usage contract via UI |
| [SIMPL-31047](stories/SIMPL-31047.md) | published |  | yes | PBI Defined | A Provider chooses the action to update the contract consent assertion status of a selected usage contract in their contract manager UI |
| [SIMPL-31053](stories/SIMPL-31053.md) | Jira |  | yes | PBI Defined | A Provider or Consumer requests the revocation of a usage contract in their contract manager UI |
| [SIMPL-31076](stories/SIMPL-31076.md) | Jira |  | yes | PBI Defined | A Provider or Consumers responds to a revocation request of a usage contract in their contract manager UI |
| [SIMPL-31115](stories/SIMPL-31115.md) | Jira |  | yes | PBI Defined | A Provider suspends a usage contract by providing a reason in their contract manager UI |
| [SIMPL-31116](stories/SIMPL-31116.md) | Jira |  | yes | PBI Defined | A Consumer requests the reactivation of a suspended usage contract in their contract manager UI |
| [SIMPL-31117](stories/SIMPL-31117.md) | Jira |  | yes | PBI Defined | A Provider reactivates a suspended usage contract in their contract manager UI |
| [SIMPL-31118](stories/SIMPL-31118.md) | Jira |  | yes | PBI Defined | A Provider terminates a usage contract by providing a reason related to the termination conditions in their contract manager UI |
| [SIMPL-32505](stories/SIMPL-32505.md) | published |  | yes | DevTeam PBI blocked | A Consumer accepts a usage contract offer via UI |
| [SIMPL-34633](stories/SIMPL-34633.md) | Jira | API | yes | PBI Defined | [API] A Participant generates aggregated usage contract data for auditing purposes |
| [SIMPL-35660](stories/SIMPL-35660.md) | published |  | yes | PBI Defined | Contract Manager signs contract on consumer side |
| [SIMPL-35692](stories/SIMPL-35692.md) | published |  | yes | DevTeam PBI is ready for Implementation check | Contract UI backend will terminate unsigned contract offers after X days |
| [SIMPL-35994](stories/SIMPL-35994.md) | published |  | yes | PBI Defined | A Consumer establishes a usage contract with a Provider [Extension federation] |
