| Object | Upstream | Build | Same id on both sides |
|---|---:|---:|---:|
| participantType | 4 | 4 | 4 |
| onboardingStatus | 5 | 5 | 5 |
| mimeType | 1 | 1 | 1 |
| template | 2 | 2 | 2 |
| request (list row) | 172 | 172 | 172 |
| request (detail) | 172 | 172 | 172 |
| document | 173 | 173 | 173 |
| comment | 4 | 4 | 4 |

| Object | All compared fields equal | Some field differs or is missing |
|---|---:|---:|
| comment | 4 | 0 |
| document (GET by id) | 1 | 172 |
| document in request detail | 1 | 172 |
| mimeType | 1 | 0 |
| onboardingStatus | 5 | 0 |
| participantType | 4 | 0 |
| request detail (without documents and comments) | 0 | 172 |
| request list row | 0 | 172 |
| template | 1 | 1 |

| Object | Field | Same | Differs | Upstream only | Build only | Example (upstream / build) |
|---|---|---:|---:|---:|---:|---|
| comment | `author` | 4 | 0 | 0 | 0 |  |
| comment | `content` | 4 | 0 | 0 | 0 |  |
| comment | `creationTimestamp` | 4 | 0 | 0 | 0 |  |
| comment | `id` | 4 | 0 | 0 | 0 |  |
| comment | `updateTimestamp` | 4 | 0 | 0 | 0 |  |
| document (GET by id) | `_status` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `content` | 106 | 0 | 0 | 0 |  |
| document (GET by id) | `content(sha256)` | 64 | 0 | 0 | 0 |  |
| document (GET by id) | `creationTimestamp` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `description` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.creationTimestamp` | 0 | 0 | 172 | 0 | `2026-12-08T12:58:14.328034+00:00` / `None` |
| document (GET by id) | `documentTemplate.description` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.id` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.mandatory` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.mimeType.description` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.mimeType.id` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.mimeType.value` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.name` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.type` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `documentTemplate.updateTimestamp` | 0 | 0 | 172 | 0 | `2026-12-08T12:58:14.328044+00:00` / `None` |
| document (GET by id) | `filename` | 170 | 0 | 0 | 0 |  |
| document (GET by id) | `filesize` | 170 | 0 | 0 | 0 |  |
| document (GET by id) | `hasContent` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `id` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `mandatory` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `mimeType.description` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `mimeType.id` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `mimeType.value` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions` | 172 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.#count` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].description` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].executionEnd` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].executionStart` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].id` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].name` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].remarks` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].ruleType` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `ruleExecutions.[*].status` | 1 | 0 | 0 | 0 |  |
| document (GET by id) | `type` | 173 | 0 | 0 | 0 |  |
| document (GET by id) | `updateTimestamp` | 173 | 0 | 0 | 0 |  |
| document in request detail | `content` | 0 | 0 | 106 | 0 | `JVBERi0xLjQgZGVtbyBleHRyYWN0` / `None` |
| document in request detail | `content(sha256)` | 0 | 0 | 64 | 0 | `102e1dfd20368c8e5b686c4dfd1fee8843009476533de7c5ea534dd21727` / `None` |
| document in request detail | `creationTimestamp` | 173 | 0 | 0 | 0 |  |
| document in request detail | `description` | 173 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.creationTimestamp` | 0 | 0 | 172 | 0 | `2026-12-08T12:58:14.328034+00:00` / `None` |
| document in request detail | `documentTemplate.description` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.id` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.mandatory` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.mimeType.description` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.mimeType.id` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.mimeType.value` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.name` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.type` | 172 | 0 | 0 | 0 |  |
| document in request detail | `documentTemplate.updateTimestamp` | 0 | 0 | 172 | 0 | `2026-12-08T12:58:14.328044+00:00` / `None` |
| document in request detail | `filename` | 170 | 0 | 0 | 0 |  |
| document in request detail | `filesize` | 170 | 0 | 0 | 0 |  |
| document in request detail | `hasContent` | 173 | 0 | 0 | 0 |  |
| document in request detail | `id` | 173 | 0 | 0 | 0 |  |
| document in request detail | `mandatory` | 173 | 0 | 0 | 0 |  |
| document in request detail | `mimeType.description` | 173 | 0 | 0 | 0 |  |
| document in request detail | `mimeType.id` | 173 | 0 | 0 | 0 |  |
| document in request detail | `mimeType.value` | 173 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions` | 172 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.#count` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].description` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].executionEnd` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].executionStart` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].id` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].name` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].remarks` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].ruleType` | 1 | 0 | 0 | 0 |  |
| document in request detail | `ruleExecutions.[*].status` | 1 | 0 | 0 | 0 |  |
| document in request detail | `type` | 173 | 0 | 0 | 0 |  |
| document in request detail | `updateTimestamp` | 173 | 0 | 0 | 0 |  |
| mimeType | `description` | 1 | 0 | 0 | 0 |  |
| mimeType | `id` | 1 | 0 | 0 | 0 |  |
| mimeType | `value` | 1 | 0 | 0 | 0 |  |
| onboardingStatus | `id` | 5 | 0 | 0 | 0 |  |
| onboardingStatus | `label` | 5 | 0 | 0 | 0 |  |
| onboardingStatus | `value` | 5 | 0 | 0 | 0 |  |
| participantType | `id` | 4 | 0 | 0 | 0 |  |
| participantType | `label` | 4 | 0 | 0 | 0 |  |
| participantType | `value` | 4 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `_identityAttributes.codes` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `applicant.email` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `applicant.firstName` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `applicant.lastName` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `applicant.username` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `contactEmail` | 0 | 0 | 0 | 172 | `None` / `prov.f.1796746399@example.com` |
| request detail (without documents and comments) | `creationTimestamp` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `credentialId` | 13 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `expirationTimeframe` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `expirationTimeframeTimeUnit` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `id` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `identityAttributes.codes` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `lastStatusUpdateTimestamp` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `onboardingTemplate.applicationInstructions` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `organization` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `participantId` | 160 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `participantType.id` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `participantType.label` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `participantType.value` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `rejectionCause` | 1 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `status.id` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `status.label` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `status.value` | 172 | 0 | 0 | 0 |  |
| request detail (without documents and comments) | `updateTimestamp` | 172 | 0 | 0 | 0 |  |
| request list row | `applicant.email` | 172 | 0 | 0 | 0 |  |
| request list row | `applicant.firstName` | 172 | 0 | 0 | 0 |  |
| request list row | `applicant.lastName` | 172 | 0 | 0 | 0 |  |
| request list row | `applicant.username` | 172 | 0 | 0 | 0 |  |
| request list row | `comments` | 170 | 0 | 0 | 0 |  |
| request list row | `comments.#count` | 2 | 0 | 0 | 0 |  |
| request list row | `comments.[*].author` | 4 | 0 | 0 | 0 |  |
| request list row | `comments.[*].content` | 4 | 0 | 0 | 0 |  |
| request list row | `comments.[*].creationTimestamp` | 4 | 0 | 0 | 0 |  |
| request list row | `comments.[*].id` | 4 | 0 | 0 | 0 |  |
| request list row | `comments.[*].updateTimestamp` | 4 | 0 | 0 | 0 |  |
| request list row | `contactEmail` | 0 | 0 | 0 | 172 | `None` / `prov.f.1796746399@example.com` |
| request list row | `creationTimestamp` | 172 | 0 | 0 | 0 |  |
| request list row | `credentialId` | 13 | 0 | 0 | 0 |  |
| request list row | `documents.#count` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].content` | 0 | 0 | 106 | 0 | `JVBERi0xLjQgZGVtbyBleHRyYWN0` / `None` |
| request list row | `documents.[*].content(sha256)` | 0 | 0 | 64 | 0 | `102e1dfd20368c8e5b686c4dfd1fee8843009476533de7c5ea534dd21727` / `None` |
| request list row | `documents.[*].creationTimestamp` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].description` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.creationTimestamp` | 0 | 0 | 172 | 0 | `2026-12-08T12:58:14.328034+00:00` / `None` |
| request list row | `documents.[*].documentTemplate.description` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.id` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.mandatory` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.mimeType.description` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.mimeType.id` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.mimeType.value` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.name` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.type` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].documentTemplate.updateTimestamp` | 0 | 0 | 172 | 0 | `2026-12-08T12:58:14.328044+00:00` / `None` |
| request list row | `documents.[*].filename` | 170 | 0 | 0 | 0 |  |
| request list row | `documents.[*].filesize` | 170 | 0 | 0 | 0 |  |
| request list row | `documents.[*].hasContent` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].id` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].mandatory` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].mimeType.description` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].mimeType.id` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].mimeType.value` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions` | 172 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.#count` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].description` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].executionEnd` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].executionStart` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].id` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].name` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].remarks` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].ruleType` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].ruleExecutions.[*].status` | 1 | 0 | 0 | 0 |  |
| request list row | `documents.[*].type` | 173 | 0 | 0 | 0 |  |
| request list row | `documents.[*].updateTimestamp` | 173 | 0 | 0 | 0 |  |
| request list row | `expirationTimeframe` | 172 | 0 | 0 | 0 |  |
| request list row | `expirationTimeframeTimeUnit` | 172 | 0 | 0 | 0 |  |
| request list row | `id` | 172 | 0 | 0 | 0 |  |
| request list row | `identityAttributes.codes` | 172 | 0 | 0 | 0 |  |
| request list row | `lastStatusUpdateTimestamp` | 172 | 0 | 0 | 0 |  |
| request list row | `onboardingTemplate.applicationInstructions` | 172 | 0 | 0 | 0 |  |
| request list row | `organization` | 172 | 0 | 0 | 0 |  |
| request list row | `participantId` | 160 | 0 | 0 | 0 |  |
| request list row | `participantType.id` | 172 | 0 | 0 | 0 |  |
| request list row | `participantType.label` | 172 | 0 | 0 | 0 |  |
| request list row | `participantType.value` | 172 | 0 | 0 | 0 |  |
| request list row | `rejectionCause` | 1 | 0 | 0 | 0 |  |
| request list row | `status.id` | 172 | 0 | 0 | 0 |  |
| request list row | `status.label` | 172 | 0 | 0 | 0 |  |
| request list row | `status.value` | 172 | 0 | 0 | 0 |  |
| request list row | `updateTimestamp` | 172 | 0 | 0 | 0 |  |
| template | `_identityAttributes.codes` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.#count` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].active` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].creationTimestamp` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].description` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].forApproval` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].id` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].name` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].required` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].ruleType` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.#count` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].active` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].creationTimestamp` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].description` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.creationTimestamp` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.description` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.id` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.mandatory` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.mimeType.description` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.mimeType.id` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.mimeType.value` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.name` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.type` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].documentTemplate.updateTimestamp` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].forApproval` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].id` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].name` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].required` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].ruleType` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].rules` | 0 | 0 | 2 | 0 | `[]` / `None` |
| template | `_validationRules.content.[*].rules.[*].updateTimestamp` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].used` | 0 | 0 | 2 | 0 | `False` / `None` |
| template | `_validationRules.content.[*].rules.[*].validSince` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].validTo` | 2 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].rules.[*].validationUri` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].strategy` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].updateTimestamp` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].used` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].validSince` | 1 | 0 | 0 | 0 |  |
| template | `_validationRules.content.[*].validTo` | 1 | 0 | 0 | 0 |  |
| template | `applicationInstructions` | 2 | 0 | 0 | 0 |  |
| template | `creationTimestamp` | 2 | 0 | 0 | 0 |  |
| template | `description` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.#count` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].creationTimestamp` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].description` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].id` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].mandatory` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].mimeType.description` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].mimeType.id` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].mimeType.value` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].name` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].type` | 2 | 0 | 0 | 0 |  |
| template | `documentTemplates.[*].updateTimestamp` | 2 | 0 | 0 | 0 |  |
| template | `expirationTimeframe` | 2 | 0 | 0 | 0 |  |
| template | `expirationTimeframeTimeUnit` | 2 | 0 | 0 | 0 |  |
| template | `id` | 2 | 0 | 0 | 0 |  |
| template | `identityAttributes.codes` | 2 | 0 | 0 | 0 |  |
| template | `participantType.id` | 2 | 0 | 0 | 0 |  |
| template | `participantType.label` | 2 | 0 | 0 | 0 |  |
| template | `participantType.value` | 2 | 0 | 0 | 0 |  |
| template | `updateTimestamp` | 2 | 0 | 0 | 0 |  |
