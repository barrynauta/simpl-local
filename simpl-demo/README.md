# simpl-demo: one participant's life in a Simpl-Open data space

A participant joins a data space, publishes an offering, shares data with a consumer and is off-boarded again. Everything runs on one laptop in Docker Compose, through the real user interfaces where they exist.

## What "real" means here

"Real" means the published Simpl-Open R4.1 images from SC-1 (`code.europa.eu:4567/simpl/simpl-open/...`), pinned to the R4.1 chart tags, pulled and run unchanged. They are not rebuilt and the source is not modified. Where a part is not R4.1, it is named:

| Kind | What it is | Examples |
|---|---|---|
| Real | Published R4.1 image, unchanged, configured as its Helm chart configures it | Onboarding, Keycloak with the Simpl plugin, EJBCA, Tier 1 and Tier 2 gateways, federated catalogue, SD tooling, EDC connector |
| Generated | Built by the [spec factory](../simpl-spec-factory/README.md) from specifications, because R4.1 has no such component | Off-boarding (R4.1 has no off-boarding yet) |
| Shim | Small glue for something R4.1 does not have | Participant status (active, off-boarded), used by Off-boarding |
| Stub | Stands in for a component that is left out | VC issuer, workflow call, Contract Manager (always "0 active contracts") |
| Patch | A change to a real image, switched off by default | Connector OFFB-31 membership check (demo only) |

AI generated the code of the Off-boarding component, nothing else. The data space's governance (onboarding templates, participant types, identity attributes) is configuration that a real data space decides itself; here a setup script stands in for that decision.

## The stacks

| Folder | Compose project | What it is | Start |
|---|---|---|---|
| [`real-stack/full/`](./real-stack/full/README.md) | `simpl-full` | **The complete one.** Authority agent with full IAA (EJBCA, Keycloak, Onboarding, Identity Provider, Tier 1 and Tier 2), all authority UIs with mail, a provider and a consumer agent with their own IAA, the catalogue chain and the data parts (SD tooling, EDC, contract consumption). Off-boarding is the generated component (run 5, or run 7 with `offboarding/run7/switch.sh run7`). About 68 containers, about 20 GiB memory | `cd real-stack/full && ./up.sh`, then `./smoke-phase0.sh` to `./smoke-phase5.sh` |
| [`real-stack/`](./real-stack/README.md) | `simpl-real` | The first, smaller stack: the catalogue chain, provider and consumer side, without IAA (a router stands in for the Tier 1 gateway). Used for the earlier video | `cd real-stack && docker compose -p simpl-real up -d`, then `bash smoke/smoke.sh` |
| [`real-stack/iaa/`](./real-stack/iaa/README.md) | `simpl-iaa` | The real Onboarding backends and Tier 1 gateway only, no UIs; an onboarding runs with curl | see its README |
| [`builds/`](./builds) | | The generated Onboarding and Off-boarding builds used in the earlier video, each with its build log, deviations, traceability and security scan | `bash stack.sh up` in each folder |

The full stack needs OrbStack (or Docker Desktop) with enough memory; check `memory_pressure` before starting it. Users and passwords are in [`real-stack/full/README.md`](./real-stack/full/README.md).

## The videos

**Current: [`real-stack/demo/demo-full.mp4`](./real-stack/demo/demo-full.mp4)**, 12 minutes (11:49), captions at reading speed and a spoken voice-over (Kokoro, a local text-to-speech model, nothing leaves the laptop). Recorded on 11 December 2026 (version 3, after a first viewer's feedback: calmer pace, plain words, the specification thread) on the full stack (`real-stack/full`) with identity and access switched on. One participant's life in a data space, through the real user interfaces:

1. Joining: the governance authority's onboarding templates, an application in the real R4.1 Onboarding UI, the notary's approval, then the provider's agent gets a credential signed by EJBCA.
2. Sharing: the provider publishes a data offering in the SD tooling; a consumer finds it, the two EDC connectors negotiate over mutual TLS and the file lands in the consumer's storage (Garage).
3. Leaving: first one thread from the specifications (requirement OB-R03, story OFFB-6, its acceptance criterion AC2 and the test run 7 wrote from it before any code); then the generated Off-boarding (spec factory run 7) stops the first attempt on exactly that check, while an offering is active; the second attempt revokes the credential and disables the user.
4. The effect: in this take all three Tier 2 gateways refuse the provider within 5 s. A gateway can keep its certificate check (OCSP) answer in a cache, about 30 s by default; in an earlier take the authority's gateway refused only after 65 s. The video says so.

Only Off-boarding is generated. Everything else is the published R4.1 code, unchanged, configuration only. The participant status is a shim, and three services are stubs (Contract Manager count, VC issuer, workflow call). Recorded with `bash demo/record_full.sh` (`demo/record_full.py`).

**Earlier: [`real-stack/demo/demo.mp4`](./real-stack/demo/demo.mp4)**, about 8 minutes, the story of 7 December with a voice-over added: the smaller `simpl-real` stack without identity and access, and the generated Onboarding build. How it is recorded: [`VIDEO.md`](./real-stack/demo/VIDEO.md).

## Other files

- [`NOTICE-TEST-MATERIAL.md`](./NOTICE-TEST-MATERIAL.md): the test certificates, keys and passwords in this folder protect nothing and are for a local test machine only.
- [`real-stack/FULL-STACK-PLAN.md`](./real-stack/FULL-STACK-PLAN.md) and [`FEASIBILITY-REAL-ONBOARDING.md`](./real-stack/FEASIBILITY-REAL-ONBOARDING.md): the studies before the full stack was built.
- `real-stack/full/PHASE-*-LOG.md`: what was done per phase, every deviation with its cause.
- `overrides/`: compose overrides for the catalogue and contract stacks.

A personal experiment, not commissioned by DG Connect or a Simpl contractor.
