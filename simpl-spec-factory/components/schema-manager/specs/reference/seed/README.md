# Seed data of the neighbour services

Fixed data the stubs of the Schema Manager's neighbours serve, so every run starts from the same state. Added 13 December 2026, written for this input set (not copied from upstream).

Three kinds of starting data, three rules:

| Kind | Where | Rule |
|---|---|---|
| Neighbour data | here | The stubs serve exactly these files, in the shapes of the contracts in `../published/`. |
| Settings the build and the tests share | `build.yaml` | One value for both sides, so no test is skipped for an unknown setting. |
| The Schema Manager's own store | none | Starts empty (D40). Every scenario creates its own data with unique names, so tests never depend on each other. |

## Vocabulary Manager (D23, D42, D51)

The internal namespace is the Vocabulary Manager's public base URL, `https://authority.example/vocabulary-manager` (the value in the contract's examples). Upstream does the same: schema-manager-be `cdfb297`, `SemanticValidationConfig.java` lines 22 to 26, passes `vocabulary-manager.public-base-url` to the SDK's `SemanticNamespaceSettings`. A term of a local vocabulary is `{base}/content/{vocabularyName}#{term}`.

| File | Served at | Content |
|---|---|---|
| `vocabulary-manager/vocabularies.json` | `POST /v1/vocabularies/searches` | `SeedDataVocabulary` (version 1, ACTIVE) and `SeedLegacyVocabulary` (version 1, DEPRECATED); missing names are left out of `items` |
| `vocabulary-manager/content/<name>.ttl` | `GET /v1/content/{vocabularyName}` | the terms of each vocabulary |
| `vocabulary-manager/external-vocabularies.json` | `POST /v1/external-vocabulary/searches` | one known external vocabulary (DCAT); any other external namespace stays unknown |

What the tests can now count on:
- a term of `SeedDataVocabulary` is accepted;
- a term under `{base}/content/` of a vocabulary not listed here fails with `localReferenceUnavailable` (D22, D23);
- a term of `SeedLegacyVocabulary` is accepted with the warning `deprecatedVocabularyReference` (D51), untested until now;
- a term of an unknown external namespace is accepted with `externalReferenceSkipped`.

## Identity Provider and Authentication Provider (D25, D41)

| File | Served at |
|---|---|
| `identity-provider/participants.json` | `GET /tier1/v2/participants` (pageSize, `items`) |
| `authentication-provider/identity-attributes/<participantId>.json` | `GET /tier1/v2/participants/{participantId}/identityAttributes` |

Three onboarded participants: a data provider, an application provider and a consumer. Taken from run 3, whose stubs passed the engine's stub lint against these contracts.

## Changing the seed

A change here is a change of the input set: note it in `specs/README.md`, and do it between cycles, not during one.
