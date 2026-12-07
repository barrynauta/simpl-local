# Phase C log: the real stack reads its identity from simpl-iaa

Date 7 December 2026. Time spent: about 1 hour 15 minutes. Far under the 8 hour budget.

## What was built

- `glue/registry.py`: switch `REGISTRY_SOURCE` (default `factory`, the old behaviour). With `iaa` the registry gets a notary token (m.t) from the gateway, checks the participant at the real Identity Provider, reads the identity attributes from the real Security Attributes Provider and maps them to the AgentIdentityAttribute shape. The status gate (ACTIVE or not) still comes from the Off-boarding stub, because the real Identity Provider has no status. `/admin/stats` shows the source.
- `docker-compose.yml` (real-stack): registry gets `REGISTRY_SOURCE: ${REGISTRY_SOURCE:-factory}`. Only the registry container needs the switch.
- `demo/run-story-iaa.py` and `demo/run-story-iaa.sh`: copy of the story with act 1 replaced by a scripted onboarding through the gateway (two organisations), then the same acts 2 and 3. The glue programs the Off-boarding stubs for the new participant ids. The story writes `.env` with `REGISTRY_SOURCE=iaa`, as the default story does for its ids. Output: `demo/last-story-iaa.txt`.
- `run-story.sh`, `run-story.py` and `record.py` are unchanged.

## Problems in order

1. The real Onboarding allows one procedure template per participant type. The CONSUMER template from seed.sh is reused, one APPLICATION_PROVIDER template is created. So the provider gets APP_PROVIDER and CONSUMER, the consumer gets CONSUMER and DATA_SEARCHER (the seeded template). Expected codes in the story follow the template.
2. The real SAP code for the provider attribute is `APP_PROVIDER`, the factory used `APPLICATION_PROVIDER`.
3. A PUT answering 204 gets 406 from the gateway when `Accept: application/json` is sent. Header dropped for the gateway calls.
4. First run died on the template step (two fixes above). Second run: STORY PASSED.

## Result

`bash demo/run-story-iaa.sh`: 57 checks, 0 failed, STORY PASSED, 61 seconds. Onboarding by script against the real IAA, then publish, search, negotiate (also the gated offering), transfer COMPLETED, Off-boarding attempt 1 STOPPED, wind-down, attempt 2 COMPLETED, OFFB-31 refusals in the connector. Registry log shows `source: iaa`, participant status OFFBOARDED for the provider at the end.

Memory at the end of the story (docker stats): simpl-real 5.5 GiB, simpl-iaa 3.4 GiB, demo-offboarding 1.4 GiB, total 10.3 GiB. demo-onboarding is not needed for this variant.

## Default run (switch off): what broke and what did not

The `.env` was removed afterwards and the real-stack containers recreated, so the registry runs with `REGISTRY_SOURCE=factory` again.

- `bash smoke/smoke.sh` does NOT end ALL CHECKS PASSED on this machine, with or without my change. It fails in section (c): the smoke picks the LAST EDC asset, and earlier stories left a gated offering there (policy prefix `edc:`), which the consumption path cannot negotiate (the known 400 finding). The smoke itself prints that a clean baseline needs `demo/clean-start.sh`, which downs simpl-real, demo-onboarding and demo-offboarding as a whole. The rules forbid that. The same failure showed in a run before any of my restarts. Sections up to (b) pass (38 passes).
- `bash demo/run-story.sh` also fails here (73 checks, 6 failed), and not because of this work. `run-story.py` at HEAD contains the whole act 3 twice (lines about 502 and 613). The second copy tries to off-board the already OFFBOARDED provider and gets 409. The earlier committed `last-story.txt` (56 checks, STORY PASSED) came from a version without the duplicate. I did not change run-story.py, as instructed. I restored the previous `last-story.txt`.

## New deviations and findings

README row 17. The real Identity Provider has no participant status, so status stays with the Off-boarding stub.
