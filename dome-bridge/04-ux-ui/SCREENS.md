# DOME Marketplace Bridge: screens (step 4)

Status: draft. Approver: designer. Drafted from the approved steps 1 to 3. Channel: web. Every visible text of a new or changed part has a key in [texts.json](texts.json); the full catalogue is in [TEXTS.md](TEXTS.md). Navigation is in [NAVIGATION.md](NAVIGATION.md), shared patterns P1 to P6 in [PATTERNS.md](PATTERNS.md), wireframes in [wireframes/](wireframes/README.md).

Traces to: DOME-7, DOME-8, DOME-20, DOME-21, DOME-22, DOME-23, DOME-R01, DOME-R02, DOME-R05, DOME-R07, DOME-R09, DOME-R10, DOME-R11, DOME-R12, DOME-R13, DOME-R14, DOME-R15, DOME-R16, DOME-R17, DOME-R23, DOME-R27, BP-DOME.01, BP-DOME.02, BP-DOME.03, BP-DOME.05, BP-DOME.06, BP-DOME.07, BP-DOME.08, BP-DOME.09, BP-DOME.10

| Id | Screen or dialog | Application | New or changed | Priority | Stories |
|---|---|---|---|---|---|
| SC1 | Catalogue search | Catalogue Client Application | changed | P1 | DOME-7, DOME-8 |
| D1 | DOME offering details | Catalogue Client Application | new | P1 | DOME-8 |
| SC2 | DOME discovery configuration | Governance Authority UI | new | P2 | DOME-20 |
| D2 | Confirm removal of the configuration | Governance Authority UI | new | P2 | DOME-20 |
| SC3 | DOME onboarding | Governance Authority UI | new | P2 | DOME-21, DOME-23 |
| D3 | Confirm withdrawal of the request | Governance Authority UI | new | P2 | DOME-21 |
| D4 | Confirm deactivation | Governance Authority UI | new | P2 | DOME-23 |
| SC4 | DOME profile | Governance Authority UI | new | P2 | DOME-22 |

## SC1 Catalogue search (changed)

- Purpose: the Consumer adds the DOME Marketplace to a search and tells DOME offerings apart from data space resources.
- Who sees it: Consumer.
- Reached from: the existing search entry of the Catalogue Client Application.
- Stories: DOME-7, DOME-8.
- Unchanged: the page frame, the quick and advanced search forms, the quality filter, and the data space results with their total and paging (paging either list repeats the last sent search, see Actions).

### Elements

| Element | Text key | New or changed | Notes |
|---|---|---|---|
| Scope control (checkbox, below the search form, for quick and advanced search) | `search.dome.scope` | new | shown only when getSearchScopes lists DOME; not selected at first |
| Section heading, below the data space results | `search.dome.results.title` | new | the section exists only for a search sent with DOME |
| Total | `search.dome.results.count` | new | `total` of the DOME block |
| Result: name (opens D1) | `search.dome.result.open` | new | a button or link with the offering name |
| Result: origin label | `search.dome.origin` | new | text label on every DOME result |
| Result: description | (data from DOME) | new | left out when DOME gives none |
| Result: link to the offering | `search.dome.result.link`, `search.dome.result.link.aria` | new | `href` of the result, new tab (P6) |
| Unsupported criteria notice | `search.dome.notice.unsupported` | new | above the DOME list; `{criteria}` is the comma separated `unsupportedCriteria` |
| Paging of the DOME list | `search.dome.paging.aria`, `search.dome.paging.previous`, `search.dome.paging.previous.aria`, `search.dome.paging.next`, `search.dome.paging.next.aria`, `search.dome.paging.status` | new | shown when total is over 20; 20 per page |

### States

| State | What the Consumer sees | Text keys |
|---|---|---|
| Scopes being read, or getSearchScopes fails | no scope control; the page works as today | |
| Discovery not enabled, or the Bridge not reachable | no scope control (DOME-8/AC2, DOME-7/AC10) | |
| DOME not selected | only the data space results, as today | |
| Loading | progress in the DOME section | `search.dome.results.loading` |
| Success (status OK) | origin labelled list, total, paging | `search.dome.results.title`, `search.dome.results.count` |
| Empty (status OK, total 0) | a short sentence | `search.dome.results.empty` |
| Criteria not applied | the notice above the list or the empty sentence | `search.dome.notice.unsupported` |
| Degraded (status DEGRADED) | data space results, and in the DOME section only the unavailable notice | `search.dome.notice.degraded` |
| Error (status ERROR) | data space results, and the generic DOME error notice | `search.dome.notice.error` |
| Previous or next disabled (first or last page) | the button disabled; the page status gives the reason (P2) | `search.dome.paging.status` |
| 400 scopeNotAvailable (discovery removed since the page was opened) | the control and the DOME section are removed, the search is repeated without DOME, a notice (U6) | `error.scopeNotAvailable` |
| 400 unknownScope | a notice | `error.unknownScope` |
| The search itself fails | the existing error handling of the page | |

### Actions

| Action | Operation | Next |
|---|---|---|
| Open the page | getSearchScopes (I4) | SC1, with or without the scope control |
| Select or clear the scope control | none | takes effect at the next search |
| Search (quick) | quickSearch with `scope` DATA_SPACE and DOME, `domePage` 0, `domeSize` 20 | SC1, both lists |
| Search (advanced) | advancedSearch with the same parameters | SC1, both lists |
| Next or previous page of the DOME list | the last sent search (not the edited form), with its scope and criteria, with the new `domePage`, `domeSize` 20 | only the DOME section changes (U7) |
| Next or previous page of the data space list | the last sent search (not the edited form), with its scope and criteria, with the new `page` | only the data space list changes; the DOME section stays as shown |
| Open a result | none (the data is in the search answer) | D1 |
| View in DOME | link | the offering in DOME, new tab |

## D1 DOME offering details (new)

- Purpose: the Consumer reads the offering information and how to reach the provider.
- Who sees it: Consumer. Reached from: a DOME result on SC1. Stories: DOME-8.

| Element | Text key | Notes |
|---|---|---|
| Title: offering name | (data from DOME) | |
| Origin label | `search.dome.origin` | |
| Description | `domeOffering.description` | section left out when empty |
| Offering information | `domeOffering.properties` | `properties` as name and value pairs, under their field names from the DOME search schema; each value as text, an email address as a mail link, a web address as a link (U5); section left out when empty |
| Provider contact points | `domeOffering.contacts` | `providerContacts`; each value as text, an email address as a mail link, a web address as a link (U5) |
| No contact point | `domeOffering.contacts.none` | empty state |
| Link to the offering | `domeOffering.link`, `domeOffering.link.aria` | `href`, new tab |
| Button: close | `common.action.close` | Escape closes too; focus returns to the result |

States: success only. It has no loading or error state, because it calls no operation.

## SC2 DOME discovery configuration (new)

- Purpose: the Federation Manager enables, views, changes and removes DOME discovery.
- Who sees it: Federation Manager.
- Reached from: GA UI menu `nav.dome`, entry `nav.dome.discovery`.
- Stories: DOME-20.

### Elements

| Element | Text key | Shown | Notes |
|---|---|---|---|
| Title | `discovery.title` | always | |
| Status line | `discovery.status.enabled` or `discovery.status.disabled` | always | |
| Field: environment (choice list) | `discovery.field.environment`, `discovery.field.environment.choose` | always | values from listDomeEnvironments |
| Quick-search attributes (read only) | `discovery.field.quickSearch`, `discovery.field.quickSearch.hint` | enabled | `quickSearchAttributes` |
| Button: enable | `discovery.action.enable` | not enabled | enabled; an environment is checked on sending (P3), with `common.field.required` at the environment field |
| Button: save | `discovery.action.save` | enabled | disabled with `discovery.action.save.unchanged` while the environment is the stored one |
| Button: remove | `discovery.action.remove` | enabled | opens D2 |

### States

| State | What the Federation Manager sees | Text keys |
|---|---|---|
| Loading | progress, no form | `common.loading` |
| Not enabled (getDiscoveryConfiguration 404) | status and the enable form | `discovery.status.disabled` |
| Enabled | status, environment, attributes, save and remove | `discovery.status.enabled` |
| No environment declared (empty list) | a sentence; enable disabled with it as reason | `discovery.environments.none` |
| Enabled just now | success message, configuration shown | `discovery.enabled.done` |
| Saved | success message | `discovery.saved.done` |
| Removed | success message, not enabled state | `discovery.removed.done` |
| Version conflict (412) | notice, current configuration read again (P5) | `error.versionMismatch` |
| Schema cannot be loaded (502) | notice; the configuration stays as it was (not enabled, or enabled with the earlier environment) | `error.schemaNotLoaded` |
| Unknown environment (422) | notice; the list is read again | `error.unknownEnvironment` |
| Other refusals (400, 401, 403, 404, 428, 500, no answer) | P3 | `error.badRequest`, `check.environment`, `error.unauthorized`, `error.forbidden`, `error.notFound`, `error.versionRequired`, `error.internalError`, `error.unavailable`, `common.action.retry` |

### Actions

| Action | Operation | Next |
|---|---|---|
| Open the screen | listDomeEnvironments, getDiscoveryConfiguration | SC2 |
| Enable | putDiscoveryConfiguration without If-Match | SC2, enabled |
| Save | putDiscoveryConfiguration with If-Match | SC2, new environment |
| Remove configuration | none | D2 |

## D2 Confirm removal of the configuration (new)

Pattern P1. Text keys: `discovery.remove.confirm.title`, `discovery.remove.confirm.body`, `common.action.cancel`, `discovery.remove.confirm.action`. Remove calls deleteDiscoveryConfiguration with If-Match; success and errors show on SC2 (U9).

## SC3 DOME onboarding (new)

- Purpose: the Federation Manager requests the onboarding, answers DOME, connects the data space and deactivates the onboarding.
- Who sees it: Federation Manager.
- Reached from: GA UI menu `nav.dome`, entry `nav.dome.onboarding`; back link of SC4.
- Stories: DOME-21, DOME-23.
- The screen is built from getOnboarding; the parts shown depend on the state.

### Parts and their elements

| Part | Elements (text keys) | Shown in state |
|---|---|---|
| Header | `onboarding.title` | always |
| State line | `onboarding.field.state` with `onboarding.state.requested`, `onboarding.state.clarificationRequested`, `onboarding.state.withdrawn`, `onboarding.state.approved`, `onboarding.state.rejected`, `onboarding.state.connected`, `onboarding.state.deactivating`, `onboarding.state.deactivated` | every state |
| Summary | `onboarding.field.displayName`, `onboarding.field.contactEmail`, `onboarding.field.environment`, `onboarding.field.description`, `onboarding.field.website`, `onboarding.field.domeReference` (empty fields left out) | every state |
| Decision note | `onboarding.field.decisionNote` | whenever `decisionNote` is present |
| Request form | `onboarding.request.title`; fields `onboarding.field.environment` (`onboarding.field.environment.choose`), `onboarding.field.displayName`, `onboarding.field.contactEmail`, `onboarding.field.description`, `onboarding.field.website` (last two marked `common.field.optional`); button `onboarding.request.action` | none, Rejected, Withdrawn, Deactivated |
| Prepared request | `onboarding.prepared.request.title`, `onboarding.prepared.hint`, the request fields and values | Requested |
| Decision form | `onboarding.decision.title`, choice `onboarding.decision.field` (`onboarding.decision.approved`, `onboarding.decision.rejected`, `onboarding.decision.clarification`), `onboarding.field.domeReference` and `onboarding.field.note` (optional), button `onboarding.decision.action` | Requested, Clarification requested |
| Clarification notice | `onboarding.clarification.pending` | Clarification requested |
| Correction form | `onboarding.correction.title`, `onboarding.correction.field.message`, `onboarding.correction.field.documentRefs` (optional), button `onboarding.correction.action` | Clarification requested |
| Prepared correction | `onboarding.prepared.correction.title`, `onboarding.prepared.hint`, the message, the references, `onboarding.prepared.preparedAt` | after preparing, while on the screen (U12) |
| Prepared withdrawal | `onboarding.prepared.withdrawal.title`, `onboarding.prepared.hint`, profile, environment, DOME reference; `onboarding.prepared.preparedAt` only directly after withdrawing, while on the screen | Withdrawn (U12) |
| Withdraw button | `onboarding.withdraw.action`; disabled with `onboarding.withdraw.disabled` outside its states (P2) | enabled: Requested, Clarification requested; disabled: Approved |
| Publication connection | `onboarding.connect.title`, `onboarding.connect.field.secret`, `onboarding.connect.field.secret.hint`, button `onboarding.connect.action` (Approved) or `onboarding.connect.replace.action` (Connected, U10). In Connected the secret field is empty, because getOnboarding returns no secret name; Replace credentials needs a name typed again | Approved, Connected |
| Publication schema | `onboarding.field.publicationSchema` | Connected |
| Link to the profile | `onboarding.profile.link` | Approved, Connected |
| Deactivate button | `onboarding.deactivate.action` | Connected, Approved (U11) |
| Deactivation failure notice | `onboarding.deactivation.failed` with `{services}` from `deactivationFailure.remainingOfferings` | Connected with `deactivationFailure` |
| Deactivating text | `onboarding.deactivating.info` | Deactivating |
| Deactivated text | `onboarding.deactivated.info` | Deactivated |
| Secret removal notice | `onboarding.secretRemoval` | Deactivated with `secretRemovalRequired` true |

### States

| State | What the Federation Manager sees | Text keys |
|---|---|---|
| Loading | progress | `common.loading` |
| None (getOnboarding 404) | a sentence and the request form | `onboarding.none` |
| Requested | summary, prepared request, decision form, withdraw | `onboarding.request.done` (just after the request) |
| No environment declared (empty list), where the request form is shown | a sentence; Request onboarding disabled with it as reason | `discovery.environments.none` |
| Clarification requested | pending notice, correction form, decision form, withdraw | `onboarding.clarification.pending`, `onboarding.correction.done` (just after preparing a correction) |
| Withdrawn | prepared withdrawal, request form | `onboarding.withdraw.done` (just after) |
| Approved | connection form, withdraw disabled with reason, deactivate | `onboarding.withdraw.disabled` |
| Rejected | decision note, request form | `onboarding.state.rejected` |
| Connected | summary, schema version, profile link, replace credentials, deactivate | `onboarding.connect.done` (just after connecting), `onboarding.connect.replace.done` |
| Connected, deactivation failed | as Connected, with the notice naming the AI services that could not be withdrawn and may still be published | `onboarding.deactivation.failed`, `error.offeringsStillPublished` (notice heading) |
| Deactivating | read only (P4) | `onboarding.deactivating.info` |
| Deactivated | text, request form | `onboarding.deactivated.info` |
| Deactivated, secret not deleted | also the removal notice | `onboarding.secretRemoval` |
| Decision recorded | success message | `onboarding.decision.done` |
| Connecting | button disabled, progress | `onboarding.connect.pending` |
| Credentials refused (422) | notice; state stays Approved (or Connected with the earlier credentials) | `error.credentialsRefused` |
| No such secret (422) | notice at the secret field | `error.unknownSecretReference` |
| Schema not loaded or DOME error (502), DOME not available (503) | notice; state unchanged | `error.schemaNotLoaded`, `error.domeError`, `error.domeUnavailable` |
| Already requested or wrong state (409) | notice, current state read again | `error.invalidState` |
| Version conflict (412) | notice, current data read again (P5) | `error.versionMismatch` |
| Unknown environment (422) | notice | `error.unknownEnvironment` |
| Failed field checks (400) | P3, at the field | `error.badRequest`, `check.environment`, `check.displayName`, `check.contactEmail`, `check.description`, `check.website`, `check.message`, `check.documentRefs`, `check.decision`, `check.domeReference`, `check.note`, `check.credentialsSecretRef`, `common.field.required` |
| Other errors (401, 403, 404, 428, 500, no answer) | P3 | `error.unauthorized`, `error.forbidden`, `error.notFound`, `error.versionRequired`, `error.internalError`, `error.unavailable`, `common.action.retry` |

### Actions

| Action | Operation | Next |
|---|---|---|
| Open the screen | getOnboarding; listDomeEnvironments where the request form is shown | SC3 |
| Request onboarding | requestOnboarding | SC3 Requested, prepared request |
| Record decision | recordOnboardingDecision with If-Match | SC3 Approved, Rejected or Clarification requested |
| Prepare correction | prepareOnboardingCorrection | SC3, prepared correction |
| Withdraw request | none | D3 |
| Connect, Replace credentials | putPublicationConnection with If-Match | SC3 Connected |
| Change DOME profile | none | SC4 |
| Deactivate onboarding | none | D4 |

## D3 Confirm withdrawal of the request (new)

Pattern P1. Text keys: `onboarding.withdraw.confirm.title`, `onboarding.withdraw.confirm.body`, `common.action.cancel`, `onboarding.withdraw.confirm.action`. Withdraw calls withdrawOnboardingRequest with If-Match; SC3 then shows Withdrawn with the prepared withdrawal (U9).

## D4 Confirm deactivation (new)

Pattern P1. Text keys: `onboarding.deactivate.confirm.title`, `onboarding.deactivate.confirm.body`, `common.action.cancel`, `onboarding.deactivate.confirm.action`. Deactivate calls deactivateOnboarding with If-Match; SC3 then shows Deactivating. Cancel leaves SC3 as it was (DOME-23/AC5).

## SC4 DOME profile (new)

- Purpose: the Federation Manager changes the DOME profile of the data space and records the answer of DOME.
- Who sees it: Federation Manager.
- Reached from: SC3, `onboarding.profile.link`.
- Stories: DOME-22.

### Elements

| Element | Text key | Notes |
|---|---|---|
| Back link | `profile.back` | to SC3 |
| Title | `profile.title` | |
| Current profile (read only) | `profile.current.title`, `onboarding.field.displayName`, `onboarding.field.description`, `onboarding.field.contactEmail`, `onboarding.field.website` | `profile` |
| Change form, filled with the current values | `profile.change.title`, the same four field labels | required: display name and contact email; description and website marked `common.field.optional` |
| Button: save | `profile.action.save` | sends only the changed fields, and null for a cleared description or website (U14); disabled with `profile.action.save.unchanged` |
| Pending change (read only) | `profile.pending.title`, `profile.pending.hint`, the changed fields and values | `profileChange` in state PENDING |
| Answer of DOME | `profile.answer.title`, `profile.answer.note` (optional), buttons `profile.answer.confirmed`, `profile.answer.refused` | only while pending and Connected |

### States

| State | What the Federation Manager sees | Text keys |
|---|---|---|
| Loading | progress | `common.loading` |
| No onboarding (404) | a sentence and the back link | `onboarding.none` |
| Connected, nothing pending | current profile and change form | |
| Change prepared | pending change, current profile still the earlier one | `profile.saved.done`, `profile.pending.title` |
| Change pending, Connected | change form disabled with reason; answer buttons | `profile.pending.disabled` |
| Change pending, not Connected (Deactivating, Deactivated) | the pending change read only, without answer buttons, until a new onboarding is requested (A19); change form disabled with reason | `profile.pending.title`, `profile.notConnected` |
| Confirmed | new values as current | `profile.confirmed.done` |
| Refused (`profileChange` REFUSED) | earlier values as current, the refusal and its note | `profile.refused`, `profile.refused.note` |
| Not connected (for example Approved) | current profile; change form disabled with reason | `profile.notConnected` |
| Failed field checks (400) | P3 | `error.badRequest`, `check.displayName`, `check.description`, `check.contactEmail`, `check.website`, `check.note`, `common.field.required` |
| Version conflict (412), wrong state (409) | notice, current data read again | `error.versionMismatch`, `error.invalidState` |
| Other errors | P3 | `error.unauthorized`, `error.forbidden`, `error.notFound`, `error.versionRequired`, `error.internalError`, `error.unavailable`, `common.action.retry` |

### Actions

| Action | Operation | Next |
|---|---|---|
| Open the screen | getOnboarding | SC4 |
| Save change | patchOnboardingProfile with If-Match | SC4, change pending |
| DOME confirmed the change | recordProfileDecision CONFIRMED with If-Match | SC4, new profile current |
| DOME refused the change | recordProfileDecision REFUSED with If-Match | SC4, refusal shown |

## Criteria mapped to screens

Every UI criterion of step 3, with the screen and element that satisfies it. DOME-7 is an API story: its answers (scopes, DOME block and status) feed SC1.

| Criterion | Screen | Element or state |
|---|---|---|
| DOME-8/AC1 | SC1 | scope control shown, not selected |
| DOME-8/AC2 | SC1 | no scope control when discovery is not enabled |
| DOME-8/AC3 | SC1 | result with `search.dome.origin` and `search.dome.result.link` (new tab) |
| DOME-8/AC4 | SC1 | Degraded state, data space results and `search.dome.notice.degraded` |
| DOME-8/AC5 | SC1 | origin label as text (P6) |
| DOME-8/AC6 | SC1 | scope control as checkbox, space key (P6) |
| DOME-8/AC7 | D1 | offering information, `domeOffering.contacts`, `domeOffering.link` |
| DOME-8/AC8 | SC1 | Error state, `search.dome.notice.error` |
| DOME-8/AC9 | SC1 | `search.dome.notice.unsupported` with colour |
| DOME-8/AC10 | SC1 | next page control of the DOME list, `domePage` 1 and `domeSize` 20 |
| DOME-20/AC1 | SC2 | environment field, enable button, enabled state |
| DOME-20/AC2 | SC2 | enabled state: environment and quick-search attributes |
| DOME-20/AC3 | SC2 | environment field, save button |
| DOME-20/AC4 | SC2, D2 | remove button, confirmation, not enabled state |
| DOME-20/AC5 | SC2 | Version conflict state |
| DOME-20/AC6 | SC2 | Schema cannot be loaded state |
| DOME-21/AC1 | SC3 | request form, state Requested, prepared request |
| DOME-21/AC2 | SC3 | decision form, `onboarding.clarification.pending` |
| DOME-21/AC3 | SC3 | correction form, prepared correction |
| DOME-21/AC4 | SC3, D3 | withdraw button, state Withdrawn, prepared withdrawal |
| DOME-21/AC5 | SC3 | secret field, connect button, state Connected |
| DOME-21/AC6 | SC3 | `error.credentialsRefused`, state stays Approved |
| DOME-21/AC7 | SC3 | withdraw button disabled with reason in Approved |
| DOME-21/AC8 | SC3 | secret field, `onboarding.connect.replace.action`, `onboarding.connect.replace.done` |
| DOME-22/AC1 | SC4 | change form, pending change, earlier display name as current |
| DOME-22/AC2 | SC4 | confirmed button, new display name as current |
| DOME-22/AC3 | SC4 | refused button, `profile.refused` |
| DOME-22/AC4 | SC4 | change form disabled with `profile.pending.disabled` |
| DOME-22/AC5 | SC4 | change form disabled with `profile.notConnected` |
| DOME-23/AC1 | SC3, D4 | deactivate button, confirmation, state Deactivating |
| DOME-23/AC2 | SC3 | state Deactivated |
| DOME-23/AC3 | SC3 | state Connected with `onboarding.deactivation.failed` naming svc-2 |
| DOME-23/AC4 | SC3 | `onboarding.secretRemoval` |
| DOME-23/AC5 | D4 | cancel button, state stays Connected |
| DOME-23/AC6 | SC3, D4 | deactivate button in Approved, confirmation, state Deactivating |
