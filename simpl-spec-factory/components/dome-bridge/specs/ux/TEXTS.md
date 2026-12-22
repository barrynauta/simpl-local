# DOME Marketplace Bridge: text catalogue (step 4)

Status: draft. Approver: designer. Every visible text of the new and changed screens, English only, with the same keys and values as [texts.json](texts.json). Keys ending in `.aria` are accessible names (pattern P6). Words in braces are placeholders.

Traces to: DOME-8, DOME-20, DOME-21, DOME-22, DOME-23

No story or requirement sends an e-mail, so the catalogue has no e-mail text. The problem types `discoveryNotEnabled`, `notOnboarded` and `mappingFailed` never reach a screen: the first becomes the degraded notice (DOME-7/AC16), the other two belong to the publication operations, which have no screen. The texts of the existing search page and of the existing GA UI frame are not repeated here.

## Navigation and common

| Key | Text |
|---|---|
| `nav.dome` | DOME Marketplace |
| `nav.dome.discovery` | DOME discovery |
| `nav.dome.onboarding` | DOME onboarding |
| `common.loading` | Loading |
| `common.action.retry` | Try again |
| `common.action.cancel` | Cancel |
| `common.action.close` | Close |
| `common.field.optional` | Optional |
| `common.field.required` | This field is required. |

## Catalogue search: DOME scope and results (SC1)

| Key | Text |
|---|---|
| `search.dome.scope` | Also search the DOME Marketplace |
| `search.dome.results.title` | DOME Marketplace results |
| `search.dome.results.count` | {total} DOME results |
| `search.dome.results.loading` | Searching the DOME Marketplace |
| `search.dome.results.empty` | No DOME offering matches your search. |
| `search.dome.origin` | From DOME |
| `search.dome.result.open` | {name} |
| `search.dome.result.link` | View in DOME |
| `search.dome.result.link.aria` | View in DOME: {name} (opens in a new tab) |
| `search.dome.notice.degraded` | DOME Marketplace results are not available at the moment. The data space results are shown. |
| `search.dome.notice.error` | Something went wrong with the DOME Marketplace search. The data space results are shown. |
| `search.dome.notice.unsupported` | DOME did not apply these criteria: {criteria}. |
| `search.dome.paging.aria` | Pages of DOME Marketplace results |
| `search.dome.paging.previous` | Previous |
| `search.dome.paging.previous.aria` | Previous page of DOME results |
| `search.dome.paging.next` | Next |
| `search.dome.paging.next.aria` | Next page of DOME results |
| `search.dome.paging.status` | Page {page} of {pages} |

## DOME offering details (D1)

| Key | Text |
|---|---|
| `domeOffering.description` | Description |
| `domeOffering.properties` | Offering information |
| `domeOffering.contacts` | Provider contact points |
| `domeOffering.contacts.none` | DOME gives no contact point for this offering. |
| `domeOffering.link` | View in DOME |
| `domeOffering.link.aria` | View in DOME: {name} (opens in a new tab) |

## DOME discovery configuration (SC2, D2)

| Key | Text |
|---|---|
| `discovery.title` | DOME discovery |
| `discovery.status.disabled` | DOME discovery is not enabled. |
| `discovery.status.enabled` | DOME discovery is enabled. |
| `discovery.field.environment` | DOME environment |
| `discovery.field.environment.choose` | Choose an environment |
| `discovery.field.quickSearch` | Quick-search attributes |
| `discovery.field.quickSearch.hint` | Set at deployment. They cannot be changed here. |
| `discovery.environments.none` | No DOME environment is declared for this deployment. |
| `discovery.action.enable` | Enable DOME discovery |
| `discovery.action.save` | Save |
| `discovery.action.save.unchanged` | Choose another environment to save. |
| `discovery.action.remove` | Remove configuration |
| `discovery.enabled.done` | DOME discovery is enabled. |
| `discovery.saved.done` | The configuration is saved. |
| `discovery.removed.done` | The configuration is removed. |
| `discovery.remove.confirm.title` | Remove the DOME discovery configuration? |
| `discovery.remove.confirm.body` | Consumers will no longer be able to search the DOME Marketplace. |
| `discovery.remove.confirm.action` | Remove |

## DOME onboarding (SC3, D3, D4)

| Key | Text |
|---|---|
| `onboarding.title` | DOME onboarding |
| `onboarding.none` | The data space has not requested onboarding into DOME. |
| `onboarding.field.state` | State |
| `onboarding.field.environment` | DOME environment |
| `onboarding.field.environment.choose` | Choose an environment |
| `onboarding.field.displayName` | Display name |
| `onboarding.field.contactEmail` | Contact email |
| `onboarding.field.description` | Description |
| `onboarding.field.website` | Website |
| `onboarding.field.domeReference` | DOME reference |
| `onboarding.field.note` | Note |
| `onboarding.field.decisionNote` | Note on the DOME decision |
| `onboarding.field.publicationSchema` | DOME publication schema version |
| `onboarding.state.requested` | Requested |
| `onboarding.state.clarificationRequested` | Clarification requested |
| `onboarding.state.withdrawn` | Withdrawn |
| `onboarding.state.approved` | Approved |
| `onboarding.state.rejected` | Rejected |
| `onboarding.state.connected` | Connected |
| `onboarding.state.deactivating` | Deactivating |
| `onboarding.state.deactivated` | Deactivated |
| `onboarding.request.title` | Request onboarding |
| `onboarding.request.action` | Request onboarding |
| `onboarding.request.done` | The request is prepared. Send it to DOME. |
| `onboarding.prepared.request.title` | Prepared request |
| `onboarding.prepared.correction.title` | Prepared correction |
| `onboarding.prepared.withdrawal.title` | Prepared withdrawal |
| `onboarding.prepared.hint` | Simpl-Open does not send this to DOME. Send it through the channel DOME gives. |
| `onboarding.prepared.preparedAt` | Prepared on {preparedAt} |
| `onboarding.decision.title` | Record the DOME decision |
| `onboarding.decision.field` | Decision of DOME |
| `onboarding.decision.approved` | Approved |
| `onboarding.decision.rejected` | Rejected |
| `onboarding.decision.clarification` | Clarification requested |
| `onboarding.decision.action` | Record decision |
| `onboarding.decision.done` | The decision is recorded. |
| `onboarding.clarification.pending` | A clarification is pending. DOME has asked for more information. |
| `onboarding.correction.title` | Answer the clarification |
| `onboarding.correction.field.message` | Message to DOME |
| `onboarding.correction.field.documentRefs` | Document references, one per line |
| `onboarding.correction.action` | Prepare correction |
| `onboarding.correction.done` | The correction is prepared. Send it to DOME. |
| `onboarding.withdraw.action` | Withdraw request |
| `onboarding.withdraw.disabled` | Only a request that is requested or waiting for clarification can be withdrawn. |
| `onboarding.withdraw.confirm.title` | Withdraw the onboarding request? |
| `onboarding.withdraw.confirm.body` | You then send the prepared withdrawal to DOME. You can make a new request later. |
| `onboarding.withdraw.confirm.action` | Withdraw |
| `onboarding.withdraw.done` | The request is withdrawn. Send the prepared withdrawal to DOME. |
| `onboarding.connect.title` | Publication connection |
| `onboarding.connect.field.secret` | Name of the credential secret |
| `onboarding.connect.field.secret.hint` | Store the DOME credentials in the secret store first. Enter only the name of the secret, never the credentials. |
| `onboarding.connect.action` | Connect |
| `onboarding.connect.replace.action` | Replace credentials |
| `onboarding.connect.pending` | Connecting to DOME |
| `onboarding.connect.done` | The data space is connected to DOME. |
| `onboarding.connect.replace.done` | The credentials are replaced. |
| `onboarding.profile.link` | Change DOME profile |
| `onboarding.deactivate.action` | Deactivate onboarding |
| `onboarding.deactivate.confirm.title` | Deactivate the DOME onboarding? |
| `onboarding.deactivate.confirm.body` | Every published offering of the data space is withdrawn from DOME first. Then the onboarding ends. |
| `onboarding.deactivate.confirm.action` | Deactivate |
| `onboarding.deactivating.info` | Offerings are being withdrawn from DOME. This screen updates by itself. |
| `onboarding.deactivated.info` | The onboarding is deactivated. You can request onboarding again. |
| `onboarding.deactivation.failed` | The onboarding is still connected. These offerings could not be withdrawn and may still be published: {services}. |
| `onboarding.secretRemoval` | The credential secret could not be deleted. Remove it by hand from the secret store. |

## DOME profile (SC4)

| Key | Text |
|---|---|
| `profile.title` | DOME profile |
| `profile.back` | Back to DOME onboarding |
| `profile.current.title` | Current profile |
| `profile.change.title` | Change the profile |
| `profile.action.save` | Save change |
| `profile.action.save.unchanged` | Change a field to save. |
| `profile.saved.done` | The change is prepared and pending. Send it to DOME. |
| `profile.pending.title` | Pending change |
| `profile.pending.hint` | Simpl-Open does not send this to DOME. Send it through the channel DOME gives, then record the answer. |
| `profile.pending.disabled` | A change is pending. Record the answer of DOME before you make another change. |
| `profile.notConnected` | The profile can be changed only when the data space is connected to DOME. |
| `profile.answer.title` | Record the answer of DOME |
| `profile.answer.note` | Note |
| `profile.answer.confirmed` | DOME confirmed the change |
| `profile.answer.refused` | DOME refused the change |
| `profile.confirmed.done` | DOME confirmed the change. The new profile is current. |
| `profile.refused` | DOME refused the last change. The earlier profile is still current. |
| `profile.refused.note` | Note: {note} |

## Errors, one per problem type

| Key | Text |
|---|---|
| `error.unavailable` | The service is not available. Try again in a few minutes. |
| `error.badRequest` | Some fields are not correct. Check the marked fields. |
| `error.unauthorized` | Your session has ended. Sign in again. |
| `error.forbidden` | You need the Federation Manager role for this. |
| `error.notFound` | This no longer exists. The current data is shown. |
| `error.versionMismatch` | Someone else changed this since you opened the screen. The current data is shown. Check it and try again. |
| `error.versionRequired` | The change could not be saved. Reload the screen and try again. |
| `error.unknownEnvironment` | This DOME environment is not declared for this deployment. Choose another one. |
| `error.schemaNotLoaded` | The DOME schema could not be loaded, so nothing was changed. Try again later. |
| `error.invalidState` | This is not possible in the current state. The current data is shown. |
| `error.credentialsRefused` | DOME refused the credentials. Check the secret and try again. |
| `error.unknownSecretReference` | There is no secret with this name. |
| `error.domeError` | DOME answered with an error, so nothing was changed. Try again later. |
| `error.domeUnavailable` | DOME is not available, so nothing was changed. Try again later. |
| `error.offeringsStillPublished` | Some offerings could not be withdrawn and may still be published in DOME. |
| `error.internalError` | Something went wrong. Try again later. Reference: {correlationId} |
| `error.unknownScope` | This search scope is not known. Reload the page and search again. |
| `error.scopeNotAvailable` | The DOME Marketplace can no longer be searched in this data space. Only the data space was searched. |

## Failed field checks (invalidParams of error.badRequest)

| Key | Text |
|---|---|
| `check.environment` | Choose a DOME environment. |
| `check.displayName` | Enter a display name of at most 200 characters. |
| `check.contactEmail` | Enter a valid email address. |
| `check.description` | Enter a description of at most 4000 characters. |
| `check.website` | Enter a valid web address. |
| `check.message` | Enter a message of at most 4000 characters. |
| `check.documentRefs` | Check the document references. |
| `check.decision` | Choose the decision of DOME. |
| `check.domeReference` | Check the DOME reference. |
| `check.note` | Enter a note of at most 2000 characters. |
| `check.credentialsSecretRef` | Enter the name of the credential secret. |
