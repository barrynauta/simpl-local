# Coverage of the Schema Manager API test suite

The tables below come from the feature tags. Rebuild them from `work/` with:

```
cat tools/coverage_head.md > COVERAGE.md
python3 tools/make_coverage.py ../input/ids.json ../input/decisions/decisions.json >> COVERAGE.md
cat tools/coverage_tail.md >> COVERAGE.md
```

Scope notes:

- A scenario counts for a criterion when it has the tag `@AC_<story>_<ACn>`.
- `@ui` scenarios run in a browser with `./run.sh ui` (step 60, Playwright for Python). See the section "UI scenarios" at the end.
- `@a11y` scenarios (4, one per main page) run an axe check against WCAG 2.1 A and AA.
- Two scenarios are `@wip` (health and expired token). See questions Q1 and Q2.
- `@store_down` scenarios run only in `./run.sh store-down`, against a second backend whose store is stopped.
- The mapping of unnamed AC numbers to story text follows the order of the scenarios in each story. Where a heading was empty, the mapping is noted in the AC mapping section at the end.

## Acceptance criteria
183 live criteria have a scenario, 23 have none.


| AC | Story | Scenarios (feature:scenario) | Not covered because |
|---|---|---|---|
| SIMPL-13343/AC1 | Governance Authority - retrieving a list of all schemas meta | schema_list:The list is paginated with page 1 and 20 items by default and has the schema fields; schema_list:A schema admin reads the list too |  |
| SIMPL-13343/AC2 | Governance Authority - retrieving a list of all schemas meta | schema_list:Filtering on status and resource type returns only matching schemas; schema_list:Filtering on status REVOKED lists a revoked schema; schema_list:A resource type filter that breaks the pattern is rejected |  |
| SIMPL-13343/AC3 | Governance Authority - retrieving a list of all schemas meta | schema_list:Without a token the list is refused; schema_list:With a tampered token the list is refused |  |
| SIMPL-13343/AC4 | Governance Authority - retrieving a list of all schemas meta | schema_list:Without a schema role the list is forbidden |  |
| SIMPL-13343/AC5 | Governance Authority - retrieving a list of all schemas meta | schema_list:An invalid status value is rejected with a problem |  |
| SIMPL-13345/AC1 | Governance Authority - retrieving metadata for all versions  | schema_versions:List the versions of a resource description schema without a schema type |  |
| SIMPL-13345/AC2 | Governance Authority - retrieving metadata for all versions  | schema_versions:A schema name with illegal characters is rejected on the versions list |  |
| SIMPL-13345/AC3 | Governance Authority - retrieving metadata for all versions  | schema_versions:The versions of a schema that does not exist are not found |  |
| SIMPL-13346/AC1 | Governance Authority - retrieving metadata for all versions  | ui_schema_list:The versions page lists each version |  |
| SIMPL-13347/AC1 | Governance Authority - retrieving the contents of the latest | schema_content:The latest content of a resource description schema without a schema type |  |
| SIMPL-13347/AC2 | Governance Authority - retrieving the contents of the latest | schema_content:The latest content of a schema that does not exist is not found |  |
| SIMPL-13353/AC1 | Governance Authority - providing details of a new schema via | schema_create:Create a resource description schema without a schema type |  |
| SIMPL-13353/AC2 | Governance Authority - providing details of a new schema via | schema_create:A resource description schema with an existing name is rejected and nothing changes |  |
| SIMPL-13353/AC3 | Governance Authority - providing details of a new schema via | schema_validation:A schema with a syntax error is rejected and not created |  |
| SIMPL-13355/AC1 | Governance Authority - providing details of a new schema via | ui_schema_create:Create a resource description schema through the form |  |
| SIMPL-13355/AC2 | Governance Authority - providing details of a new schema via | ui_schema_create:An existing name keeps the user on the form with a message; ui_schema_create:An invalid file keeps the user on the form with the title and one line per description |  |
| SIMPL-13357/AC1 | Governance Authority - providing details of a new version of | schema_versions:A new version of a published resource description schema without a schema type |  |
| SIMPL-13357/AC2 | Governance Authority - providing details of a new version of | schema_versions:A new version of a resource description schema that does not exist |  |
| SIMPL-13357/AC3 | Governance Authority - providing details of a new version of |  | Withdrawn by D3 (409 for an existing SemVer version; clients never send a version). |
| SIMPL-13357/AC4 | Governance Authority - providing details of a new version of | schema_versions:A new version with an invalid SHACL file is rejected and nothing changes |  |
| SIMPL-13357/AC5 | Governance Authority - providing details of a new version of | schema_versions:A new version without a changelog is rejected |  |
| SIMPL-13357/AC6 | Governance Authority - providing details of a new version of |  | Internal failure. D37: component tests only, with an injected store fault. |
| SIMPL-13358/AC1 | Governance Authority - providing details of a new version of | ui_schema_create:Create a new version of a resource description schema |  |
| SIMPL-13358/AC2 | Governance Authority - providing details of a new version of | ui_schema_create:Front-end validation of the new version form |  |
| SIMPL-13358/AC3 | Governance Authority - providing details of a new version of | ui_schema_create:An API error keeps the user on the new version form |  |
| SIMPL-13360/AC1 | Governance Authority - revoking a schema via API | schema_revoke:Revoke a published resource description schema |  |
| SIMPL-13360/AC2 | Governance Authority - revoking a schema via API | schema_revoke:Revoking a schema that does not exist |  |
| SIMPL-13360/AC3 | Governance Authority - revoking a schema via API | schema_revoke:Revoking without the schema admin role is forbidden and nothing changes |  |
| SIMPL-13360/AC4 | Governance Authority - revoking a schema via API | schema_revoke:A status other than REVOKED is rejected and nothing changes |  |
| SIMPL-13361/AC1 | [UI] Governance Authority revoking a schema via UI | ui_schema_actions:Revoke a published schema after confirming |  |
| SIMPL-13361/AC2 | [UI] Governance Authority revoking a schema via UI | ui_schema_actions:A failed revoke shows the error detail and changes nothing |  |
| SIMPL-13361/AC3 | [UI] Governance Authority revoking a schema via UI | ui_schema_actions:A failed revoke shows the error detail and changes nothing |  |
| SIMPL-13361/AC4 | [UI] Governance Authority revoking a schema via UI | ui_schema_actions:A failed revoke shows the error detail and changes nothing |  |
| SIMPL-13361/AC5 | [UI] Governance Authority revoking a schema via UI | ui_schema_actions:A failed revoke shows the error detail and changes nothing |  |
| SIMPL-13361/AC6 | [UI] Governance Authority revoking a schema via UI | ui_schema_actions:A failed revoke shows the error detail and changes nothing |  |
| SIMPL-13364/AC3 | Governance Authority - retrieving details of a schema versio | schema_content:The content of one version without schema type and resource type |  |
| SIMPL-13364/AC1 | Governance Authority - retrieving details of a schema versio | schema_content:A version that does not exist is not found, whatever its form |  |
| SIMPL-13364/AC2 | Governance Authority - retrieving details of a schema versio | schema_content:A version of a schema that does not exist is not found |  |
| SIMPL-13365/AC1 | Governance Authority - retrieving details of a schema versio |  | Not built upstream, out of scope (D1). |
| SIMPL-13365/AC2 | Governance Authority - retrieving details of a schema versio |  | Not built upstream, out of scope (D1). |
| SIMPL-14354/AC1 | Governance Authority - retaining revoked schema for referenc | schema_content:A revoked resource description schema stays readable through the four reads |  |
| SIMPL-14701/AC1 | Governance Authority - retaining revoked schema for referenc |  | Catalogue outcome, other component (D18, D2). The UI retention read is covered by the API retention scenarios. |
| SIMPL-14703/AC1 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A valid resource description schema is created without validation error |  |
| SIMPL-14703/AC2 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A valid new version is created without validation error |  |
| SIMPL-14703/AC3 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A schema with a syntax error is rejected and not created; schema_validation:A resource description schema without a default property is rejected |  |
| SIMPL-14703/AC4 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A new version with a syntax error is rejected and the schema is unchanged; schema_validation:A new version without a default property is rejected and the schema is unchanged |  |
| SIMPL-14709/AC1 | Governance Authority - notifying Providers about when publis | provider_notifications:A new published resource description schema is announced to every Provider |  |
| SIMPL-14709/AC2 | Governance Authority - notifying Providers about when publis | provider_notifications:A failed create sends no e-mail |  |
| SIMPL-14712/AC1 | Governance Authority - notifying Providers about schema chan | provider_notifications:A new version is announced with its changelog |  |
| SIMPL-14712/AC2 | Governance Authority - notifying Providers about schema chan | provider_notifications:A failed new version sends no version e-mail |  |
| SIMPL-14712/AC3 | Governance Authority - notifying Providers about schema chan | provider_notifications:A new version without the schema admin role is forbidden and sends no e-mail |  |
| SIMPL-14791/AC1 | Governance Authority - notifying Providers about schema chan | provider_notifications:A revoked schema is announced to every Provider |  |
| SIMPL-14791/AC2 | Governance Authority - notifying Providers about schema chan | provider_notifications:A revoke that fails because the schema is already revoked sends no e-mail |  |
| SIMPL-14795/AC1 | [API] Governance Authority - receiving an error message when | schema_validation:A schema with a syntax error is rejected and not created; schema_validation:A new version with a syntax error is rejected and the schema is unchanged |  |
| SIMPL-14795/AC2 | [API] Governance Authority - receiving an error message when | schema_validation:A valid resource description schema is created without validation error |  |
| SIMPL-14796/AC1 | [API] Governance Authority - receiving an error message abou | schema_validation:A resource description schema without a default property is rejected |  |
| SIMPL-14796/AC2 | [API] Governance Authority - receiving an error message abou | schema_validation:A valid resource description schema is created without validation error |  |
| SIMPL-14797/AC1 | [API] Governance Authority - receiving an error message abou | schema_validation:A schema with an unknown internal vocabulary term fails semantic validation |  |
| SIMPL-14797/AC2 | [API] Governance Authority - receiving an error message abou | schema_validation:A new version with an unknown internal vocabulary term fails and the schema is unchanged |  |
| SIMPL-14797/AC3 | [API] Governance Authority - receiving an error message abou | schema_validation:A valid resource description schema is created without validation error |  |
| SIMPL-14797/AC4 | [API] Governance Authority - receiving an error message abou | schema_validation:A valid new version is created without validation error |  |
| SIMPL-15837/AC1 | Governance Authority - retrieving a list of all schemas meta | ui_schema_list:The schema list shows one row per schema with its key columns |  |
| SIMPL-15837/AC2 | Governance Authority - retrieving a list of all schemas meta | ui_schema_list:Filtering the list re-calls the API with the filter values |  |
| SIMPL-15837/AC3 | Governance Authority - retrieving a list of all schemas meta | ui_schema_list:Clicking a schema name opens its details page with all versions |  |
| SIMPL-15837/AC4 | Governance Authority - retrieving a list of all schemas meta | ui_schema_list:A failed list load shows an error and no table; ui_schema_list:A user without a schema role does not see the list; ui_schema_list:An expired session sends the user to the login |  |
| SIMPL-15837/AC5 | Governance Authority - retrieving a list of all schemas meta | ui_schema_list:A filter with no match shows the headers, an empty body and a no-results message |  |
| SIMPL-17066/AC1 | Resource Description Schema Management Access Control - Tier | schema_create:Create a resource description schema without a schema type |  |
| SIMPL-17066/AC2 | Resource Description Schema Management Access Control - Tier | schema_versions:A new version of a published resource description schema without a schema type |  |
| SIMPL-17066/AC3 | Resource Description Schema Management Access Control - Tier | schema_revoke:Revoke a published resource description schema |  |
| SIMPL-17066/AC4 | Resource Description Schema Management Access Control - Tier | schema_create:Create the federated search schema when none is published |  |
| SIMPL-17066/AC5 | Resource Description Schema Management Access Control - Tier | access_control:Both roles may read the schema list and the schema content |  |
| SIMPL-17066/AC6 | Resource Description Schema Management Access Control - Tier | access_control:Both roles may read the versions list; schema_versions:List the versions of a resource description schema without a schema type |  |
| SIMPL-17066/AC7 | Resource Description Schema Management Access Control - Tier | access_control:Creating a schema without the schema admin role is forbidden and nothing is stored; access_control:Creating a federated search schema without the schema admin role is forbidden |  |
| SIMPL-17066/AC8 | Resource Description Schema Management Access Control - Tier | access_control:Creating a version without the schema admin role is forbidden and nothing changes |  |
| SIMPL-17066/AC9 | Resource Description Schema Management Access Control - Tier | schema_revoke:Revoking without the schema admin role is forbidden and nothing changes |  |
| SIMPL-17066/AC10 | Resource Description Schema Management Access Control - Tier | access_control:Creating a schema without the schema admin role is forbidden and nothing is stored |  |
| SIMPL-17066/AC11 | Resource Description Schema Management Access Control - Tier | access_control:Without a schema role the schema details cannot be read |  |
| SIMPL-17066/AC12 | Resource Description Schema Management Access Control - Tier | access_control:Without a schema role the versions list cannot be read |  |
| SIMPL-19992/AC1 | API for Subscription Management of Publishing Events | webhooks:A participant subscribes to both event types |  |
| SIMPL-19992/AC2 | API for Subscription Management of Publishing Events | webhooks:The schema admin lists the subscriptions |  |
| SIMPL-19992/AC3 | API for Subscription Management of Publishing Events | webhooks:The schema admin deletes a subscription |  |
| SIMPL-19992/AC4 | API for Subscription Management of Publishing Events | webhooks:A target URL that is not an absolute http or https URL is rejected; webhooks:A subscription without events is rejected; webhooks:An empty or duplicated event list is rejected; webhooks:An unknown event type is not acceptable |  |
| SIMPL-19992/AC5 | API for Subscription Management of Publishing Events | webhooks:Deleting a subscription that does not exist |  |
| SIMPL-20067/AC1 | [UI] Governance Authority retrieving the contents of latest  | ui_schema_actions:Download the latest content of a schema |  |
| SIMPL-20067/AC2 | [UI] Governance Authority retrieving the contents of latest  | ui_schema_actions:A failed download shows the problem detail |  |
| SIMPL-20528/AC1 | Governance Authority automatically assigning an initial vers | schema_create:Create a resource description schema without a schema type |  |
| SIMPL-20528/AC2 | Governance Authority automatically assigning an initial vers |  | Internal failure. D37: component tests only. |
| SIMPL-20529/AC1 | [API] Governance Authority -  change the status of a schema  |  | Publish through PATCH withdrawn (D9). |
| SIMPL-20529/AC2 | [API] Governance Authority -  change the status of a schema  | schema_revoke:Revoke a published resource description schema |  |
| SIMPL-20529/AC3 | [API] Governance Authority -  change the status of a schema  | schema_revoke:A status other than REVOKED is rejected and nothing changes; schema_revoke:PUBLISHED on a revoked schema is a bad request, not a conflict |  |
| SIMPL-20529/AC4 | [API] Governance Authority -  change the status of a schema  | schema_revoke:Revoking without the schema admin role is forbidden and nothing changes |  |
| SIMPL-20529/AC5 | [API] Governance Authority -  change the status of a schema  | schema_revoke:Revoking a schema that does not exist |  |
| SIMPL-20529/AC6 | [API] Governance Authority -  change the status of a schema  | schema_revoke:An Accept header other than JSON or problem JSON gets 406 and nothing changes |  |
| SIMPL-20529/AC7 | [API] Governance Authority -  change the status of a schema  | schema_revoke:Revoking a schema that is already revoked is a conflict |  |
| SIMPL-20529/AC8 | [API] Governance Authority -  change the status of a schema  |  | Publish through PATCH withdrawn (D9). |
| SIMPL-20529/AC9 | [API] Governance Authority -  change the status of a schema  |  | Internal failure. D37: component tests only. |
| SIMPL-20530/AC1 | [UI] Governance Authority changes the status of a schema via | ui_schema_actions:Revoke a published schema after confirming |  |
| SIMPL-20530/AC2 | [UI] Governance Authority changes the status of a schema via |  | UI publish scenario withdrawn (D9, no Publish button). |
| SIMPL-20530/AC3 | [UI] Governance Authority changes the status of a schema via |  | UI publish scenario withdrawn (D9). |
| SIMPL-20530/AC4 | [UI] Governance Authority changes the status of a schema via |  | UI publish scenario withdrawn (D9). |
| SIMPL-20534/AC1 | Governance Authority automatically assigning the next versio | schema_versions:A new version of a published resource description schema without a schema type; schema_versions:Each new version is the highest existing version plus 1 |  |
| SIMPL-20534/AC2 | Governance Authority automatically assigning the next versio |  | Internal failure. D37: component tests only. |
| SIMPL-20686/AC1 | Automatic status assignment when creating schemas by resourc | schema_create:The first resource description schema of a resource type is published |  |
| SIMPL-20686/AC2 | Automatic status assignment when creating schemas by resourc | schema_create:A new schema of a resource type that has a published schema is stored as revoked |  |
| SIMPL-20686/AC3 | Automatic status assignment when creating schemas by resourc | schema_create:A new schema is published when only revoked schemas of its resource type exist |  |
| SIMPL-20770/AC1 | [UI] Remove version number field from Create Schema Version  | ui_schema_create:The new version form has no version field |  |
| SIMPL-20770/AC2 | [UI] Remove version number field from Create Schema Version  | ui_schema_create:Create a new version of a resource description schema |  |
| SIMPL-20770/AC3 | [UI] Remove version number field from Create Schema Version  | ui_schema_create:An API error keeps the user on the new version form |  |
| SIMPL-22407/AC1 | [API] Governance Authority - validating a schema’s semantics | schema_validation:A valid resource description schema is created without validation error; schema_validation:An external vocabulary term gives a warning, not an error |  |
| SIMPL-22407/AC2 | [API] Governance Authority - validating a schema’s semantics | schema_validation:A valid new version is created without validation error; schema_validation:An external vocabulary term in a new version gives a warning, not an error |  |
| SIMPL-22407/AC3 | [API] Governance Authority - validating a schema’s semantics | schema_validation:A schema with an unknown internal vocabulary term fails semantic validation |  |
| SIMPL-22407/AC4 | [API] Governance Authority - validating a schema’s semantics | schema_validation:A new version with an unknown internal vocabulary term fails and the schema is unchanged |  |
| SIMPL-24172/AC1 | [UI] Governance Authority - displaying an error message when | ui_schema_actions:A syntax error in a new schema is shown in the form |  |
| SIMPL-24172/AC2 | [UI] Governance Authority - displaying an error message when | ui_schema_actions:A syntax error in a new version is shown in the form |  |
| SIMPL-24172/AC3 | [UI] Governance Authority - displaying an error message when | ui_schema_actions:A valid new schema shows no validation error |  |
| SIMPL-24172/AC4 | [UI] Governance Authority - displaying an error message when | ui_schema_actions:A valid new version shows no validation error |  |
| SIMPL-24173/AC1 | [UI] Governance Authority - receiving a notification about s | ui_schema_actions:A missing default property is shown in the form |  |
| SIMPL-24173/AC2 | [UI] Governance Authority - receiving a notification about s | ui_schema_actions:A valid new schema shows no validation error |  |
| SIMPL-24174/AC1 | [UI] Governance Authority - semantic validation message afte | ui_schema_actions:A semantic error in a new schema is shown with one line per issue |  |
| SIMPL-24174/AC2 | [UI] Governance Authority - semantic validation message afte | ui_schema_actions:A semantic error in a new version is shown with one line per issue |  |
| SIMPL-24174/AC3 | [UI] Governance Authority - semantic validation message afte | ui_schema_actions:A valid new schema shows no validation error |  |
| SIMPL-24174/AC4 | [UI] Governance Authority - semantic validation message afte | ui_schema_actions:A valid new version shows no validation error |  |
| SIMPL-24175/AC1 | Resource Description Schema Management Access Control - Tier | webhooks:A participant subscribes to both event types |  |
| SIMPL-24175/AC2 | Resource Description Schema Management Access Control - Tier | webhooks:A subscription without valid credentials is not handled |  |
| SIMPL-24175/AC3 | Resource Description Schema Management Access Control - Tier | webhooks:A subscription without authentication is not handled |  |
| SIMPL-26105/AC1 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A valid resource description schema is created without validation error |  |
| SIMPL-26105/AC2 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A valid new version is created without validation error |  |
| SIMPL-26105/AC3 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A schema with a syntax error is rejected and not created; schema_validation:A resource description schema without the UUID or Version default property is rejected |  |
| SIMPL-26105/AC4 | Governance Authority - validating a schema’s syntax and ensu | schema_validation:A new version with a syntax error is rejected and the schema is unchanged; schema_validation:A new version without a default property is rejected and the schema is unchanged |  |
| SIMPL-28815/AC1 | A Provider adds a billing schema to a new resource descripti |  | Out of scope (D2): billing clause in the resource description wizard, another component. |
| SIMPL-28815/AC2 | A Provider adds a billing schema to a new resource descripti |  | Out of scope (D2). |
| SIMPL-28815/AC3 | A Provider adds a billing schema to a new resource descripti |  | Out of scope (D2). |
| SIMPL-28815/AC4 | A Provider adds a billing schema to a new resource descripti |  | Out of scope (D2). |
| SIMPL-28815/AC5 | A Provider adds a billing schema to a new resource descripti |  | Out of scope (D2). |
| SIMPL-28815/AC6 | A Provider adds a billing schema to a new resource descripti |  | Out of scope (D2). |
| SIMPL-31098/AC1 | Governance Authority - publishing a validated federated sear | schema_create:Create the federated search schema when none is published |  |
| SIMPL-31098/AC2 | Governance Authority - publishing a validated federated sear |  | Publish of a revoked search schema withdrawn (D9). |
| SIMPL-31098/AC3 | Governance Authority - publishing a validated federated sear | schema_create:A second federated search schema is rejected while one is published |  |
| SIMPL-32258/AC1 | Governance Authority - retrieving list of schemas via API [E | schema_list:The list is paginated with page 1 and 20 items by default and has the schema fields; schema_list:Without a schema type filter only resource description schemas are listed |  |
| SIMPL-32258/AC2 | Governance Authority - retrieving list of schemas via API [E | schema_list:Filtering on schema type SEARCH returns only federated search schemas, without resource type |  |
| SIMPL-32258/AC3 | Governance Authority - retrieving list of schemas via API [E | schema_list:Filtering on status and resource type returns only matching schemas |  |
| SIMPL-32258/AC4 | Governance Authority - retrieving list of schemas via API [E | schema_list:Without a token the list is refused |  |
| SIMPL-32258/AC5 | Governance Authority - retrieving list of schemas via API [E | schema_list:Without a schema role the list is forbidden |  |
| SIMPL-32258/AC6 | Governance Authority - retrieving list of schemas via API [E | schema_list:An invalid status value is rejected with a problem |  |
| SIMPL-32436/AC1 | Governance Authority - retaining revoked schema for resource |  | Catalogue and federated search outcome, other components (D18, D2). |
| SIMPL-32436/AC2 | Governance Authority - retaining revoked schema for resource |  | Catalogue and federated search outcome, other components (D18, D2). |
| SIMPL-32786/AC1 | ENHANCE - Governance Authority - retrieving metadata for all | schema_versions:List the versions of a resource description schema without a schema type |  |
| SIMPL-32786/AC2 | ENHANCE - Governance Authority - retrieving metadata for all | schema_versions:List the versions of a federated search schema |  |
| SIMPL-32786/AC3 | ENHANCE - Governance Authority - retrieving metadata for all | schema_versions:A schema name with illegal characters is rejected on the versions list |  |
| SIMPL-32786/AC4 | ENHANCE - Governance Authority - retrieving metadata for all | schema_versions:The versions of a schema that does not exist are not found |  |
| SIMPL-32787/AC1 | [ENHANCE][UI] - Governance Authority - retrieving metadata f | ui_schema_list:The versions page lists each version |  |
| SIMPL-32788/AC1 | [ENHANCE] - Governance Authority - retrieving the contents o | schema_content:The latest content of a resource description schema without a schema type |  |
| SIMPL-32788/AC2 | [ENHANCE] - Governance Authority - retrieving the contents o | schema_content:The latest content of a resource description schema with schema type RESOURCE |  |
| SIMPL-32788/AC3 | [ENHANCE] - Governance Authority - retrieving the contents o | schema_content:The latest content of a federated search schema |  |
| SIMPL-32788/AC4 | [ENHANCE] - Governance Authority - retrieving the contents o | schema_content:The latest content of a schema that does not exist is not found |  |
| SIMPL-32790/AC1 | [ENHANCE][UI] - Governance Authority - retrieving a list of  | ui_schema_list:The schema list shows one row per schema with its key columns |  |
| SIMPL-32790/AC2 | [ENHANCE][UI] - Governance Authority - retrieving a list of  | ui_schema_list:Filtering the list re-calls the API with the filter values; ui_schema_list:Choosing schema type SEARCH clears and disables the resource type filter |  |
| SIMPL-32790/AC3 | [ENHANCE][UI] - Governance Authority - retrieving a list of  | ui_schema_list:Clicking a schema name opens its details page with all versions |  |
| SIMPL-32790/AC4 | [ENHANCE][UI] - Governance Authority - retrieving a list of  | ui_schema_list:A failed list load shows an error and no table; ui_schema_list:A user without a schema role does not see the list; ui_schema_list:An expired session sends the user to the login |  |
| SIMPL-32790/AC5 | [ENHANCE][UI] - Governance Authority - retrieving a list of  | ui_schema_list:A filter with no match shows the headers, an empty body and a no-results message |  |
| SIMPL-32798/AC3 | [ENHANCE] - Governance Authority - retrieving details of a s | schema_content:The content of one version without schema type and resource type |  |
| SIMPL-32798/AC4 | [ENHANCE] - Governance Authority - retrieving details of a s | schema_content:The content of one version of a federated search schema; schema_content:The content of one version with schema type RESOURCE and a resource type that is ignored |  |
| SIMPL-32798/AC1 | [ENHANCE] - Governance Authority - retrieving details of a s | schema_content:A version that does not exist is not found, whatever its form |  |
| SIMPL-32798/AC2 | [ENHANCE] - Governance Authority - retrieving details of a s | schema_content:A version of a schema that does not exist is not found |  |
| SIMPL-32800/AC1 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:Create a resource description schema through the form |  |
| SIMPL-32800/AC2 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:Create the federated search schema through the form |  |
| SIMPL-32800/AC3 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:An existing name keeps the user on the form with a message |  |
| SIMPL-32800/AC4 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:An existing federated search schema name keeps the user on the form |  |
| SIMPL-32800/AC5 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:A published federated search schema keeps the user on the form |  |
| SIMPL-32801/AC1 | [ENHANCE] - Automatic status assignment when creating schema | schema_create:The first resource description schema of a resource type is published |  |
| SIMPL-32801/AC2 | [ENHANCE] - Automatic status assignment when creating schema | schema_create:A new schema of a resource type that has a published schema is stored as revoked |  |
| SIMPL-32801/AC3 | [ENHANCE] - Automatic status assignment when creating schema | schema_create:A new schema is published when only revoked schemas of its resource type exist |  |
| SIMPL-32801/AC4 | [ENHANCE] - Automatic status assignment when creating schema | schema_create:Create the federated search schema when none is published |  |
| SIMPL-32801/AC5 | [ENHANCE] - Automatic status assignment when creating schema | schema_create:A federated search schema is published when only revoked federated search schemas exist |  |
| SIMPL-32801/AC6 | [ENHANCE] - Automatic status assignment when creating schema | schema_create:A second federated search schema is rejected while one is published |  |
| SIMPL-32802/AC1 | [ENHANCE] - Governance Authority - providing details of a ne | schema_create:Create a resource description schema without a schema type; schema_create:The first resource description schema of a resource type is published |  |
| SIMPL-32802/AC2 | [ENHANCE] - Governance Authority - providing details of a ne | schema_create:Create the federated search schema when none is published |  |
| SIMPL-32802/AC3 | [ENHANCE] - Governance Authority - providing details of a ne | schema_create:A federated search schema with a resource type is rejected and not created |  |
| SIMPL-32802/AC4 | [ENHANCE] - Governance Authority - providing details of a ne | schema_create:A resource description schema with an existing name is rejected and nothing changes |  |
| SIMPL-32802/AC5 | [ENHANCE] - Governance Authority - providing details of a ne | schema_create:A federated search schema with the name of an existing federated search schema is rejected |  |
| SIMPL-32802/AC6 | [ENHANCE] - Governance Authority - providing details of a ne | schema_create:A second federated search schema is rejected while one is published |  |
| SIMPL-32802/AC7 | [ENHANCE] - Governance Authority - providing details of a ne | schema_validation:A schema with a syntax error is rejected and not created |  |
| SIMPL-32807/AC1 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new version of a published resource description schema without a schema type |  |
| SIMPL-32807/AC2 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new version of a resource description schema with schema type RESOURCE |  |
| SIMPL-32807/AC3 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new version of the published federated search schema |  |
| SIMPL-32807/AC4 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new version of a resource description schema that does not exist |  |
| SIMPL-32807/AC5 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new version of a federated search schema that does not exist |  |
| SIMPL-32807/AC6 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new federated search version for a name that exists only as resource description schema |  |
| SIMPL-32807/AC7 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new version with an invalid SHACL file is rejected and nothing changes |  |
| SIMPL-32807/AC8 | [ENHANCE] - Governance Authority - providing details of a ne | schema_versions:A new version without a changelog is rejected |  |
| SIMPL-32807/AC9 | [ENHANCE] - Governance Authority - providing details of a ne |  | Internal failure. D37: component tests only. |
| SIMPL-32808/AC1 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:Create a new version of a resource description schema |  |
| SIMPL-32808/AC2 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:The new version form has no schema type selection box |  |
| SIMPL-32808/AC3 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:Create a new version of the federated search schema |  |
| SIMPL-32808/AC4 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:Front-end validation of the new version form |  |
| SIMPL-32808/AC5 | [ENHANCE][UI] - Governance Authority - providing details of  | ui_schema_create:An API error keeps the user on the new version form |  |
| SIMPL-33537/AC1 | [API Implementation] - API to manage federated Search Schema | schema_create:Create the federated search schema when none is published; schema_versions:A new version of the published federated search schema; schema_versions:A new version re-publishes a revoked federated search schema when none is published |  |
| SIMPL-33537/AC2 | [API Implementation] - API to manage federated Search Schema | schema_create:A second federated search schema is rejected while one is published |  |
| SIMPL-33537/AC3 | [API Implementation] - API to manage federated Search Schema | schema_create:A federated search schema with a resource type is rejected and not created; schema_list:Filtering on schema type SEARCH returns only federated search schemas, without resource type; schema_list:A resource type filter together with schema type SEARCH is rejected |  |
| SIMPL-33537/AC4 | [API Implementation] - API to manage federated Search Schema | schema_content:The latest content of a federated search schema; schema_content:The content of one version of a federated search schema; schema_versions:List the versions of a federated search schema |  |
| SIMPL-33537/AC5 | [API Implementation] - API to manage federated Search Schema | schema_content:A revoked federated search schema stays readable; schema_create:A federated search schema is published when only revoked federated search schemas exist; schema_revoke:Revoke the federated search schema, then a new one can be published |  |
| SIMPL-33694/AC1 | Governance Authority notifies Providers about schema changes | provider_notifications:A new published resource description schema is announced to every Provider |  |
| SIMPL-33694/AC2 | Governance Authority notifies Providers about schema changes | provider_notifications:A new version is announced with its changelog |  |
| SIMPL-33694/AC3 | Governance Authority notifies Providers about schema changes | provider_notifications:A revoked schema is announced to every Provider |  |
| SIMPL-33694/AC4 | Governance Authority notifies Providers about schema changes | provider_notifications:A failed create sends no e-mail; provider_notifications:A failed new version sends no version e-mail; provider_notifications:A revoke that fails because the schema is already revoked sends no e-mail; provider_notifications:A forbidden revoke sends no e-mail |  |
| SIMPL-33694/AC5 | Governance Authority notifies Providers about schema changes | provider_notifications:Federated search schema changes send no provider e-mail |  |

## Decisions

| Decision | Topic | Scenarios | Not covered because |
|---|---|---|---|
| D1 | Older stories versus [ENHANCE] and SIMPL-33537 stories |  | Rule for reading the specs (which story wins). Applied through the AC mapping, not a behaviour of its own. |
| D2 | Scope of the build |  | Scope rule. It removes operations and stories; nothing to call. |
| D3 | Version identifier | 7: schema_create:Create a resource description schema without a schema type; schema_create:A version sent by the client is ignored on create; schema_versions:A new version of a published resource description schema without a schema type; and 4 more |  |
| D4 | Schema identity key and addressing | 22: schema_content:The resource type is not a parameter of the latest content read; schema_content:A resource description schema is not found as federated search schema; schema_content:The content of one version with schema type RESOURCE and a resource type that is ignored; and 19 more |  |
| D5 | One name for the schema identity | 3: schema_create:Create a resource description schema without a schema type; schema_create:A name that breaks the pattern is rejected and nothing is stored; ui_schema_create:Create a resource description schema through the form |  |
| D6 | Resource type values | 8: schema_create:An unknown resource type is rejected on create; schema_create:A known resource type is matched case-insensitively and stored as sent; schema_list:Filtering on status and resource type returns only matching schemas; and 5 more |  |
| D7 | Status of a new RESOURCE schema | 7: provider_notifications:A new schema stored as revoked gets the published e-mail and then the revoked e-mail; schema_create:The first resource description schema of a resource type is published; schema_create:A new schema of a resource type that has a published schema is stored as revoked; and 4 more |  |
| D8 | Only one published federated search schema | 11: schema_create:Create the federated search schema when none is published; schema_create:A federated search schema is published when only revoked federated search schemas exist; schema_create:A second federated search schema is rejected while one is published; and 8 more |  |
| D9 | No publication through PATCH | 6: access_control:Creating a schema without the schema admin role is forbidden and nothing is stored; schema_revoke:Revoke a published resource description schema; schema_revoke:A status other than REVOKED is rejected and nothing changes; and 3 more |  |
| D10 | Revoking a schema that is already revoked | 3: provider_notifications:A revoke that fails because the schema is already revoked sends no e-mail; schema_events:Revoking a schema that is already revoked sends no event; schema_revoke:Revoking a schema that is already revoked is a conflict |  |
| D11 | Status of a version | 8: schema_events:A new version of a published schema sends SchemaPublished; schema_versions:A new version of a published resource description schema without a schema type; schema_versions:A new version of a resource description schema with schema type RESOURCE; and 5 more |  |
| D12 | New version of a revoked schema | 7: provider_notifications:A new version of a revoked schema still gets the version e-mail; schema_events:A new version that re-publishes a revoked schema sends a schema event; schema_events:A new version of a schema that stays revoked sends SchemaRevoked; and 4 more |  |
| D13 | Lifecycle of a schema in one table | 9: schema_create:The first resource description schema of a resource type is published; schema_create:A new schema of a resource type that has a published schema is stored as revoked; schema_create:A new schema is published when only revoked schemas of its resource type exist; and 6 more |  |
| D14 | New-version request and target schema | 16: schema_versions:A new version of a published resource description schema without a schema type; schema_versions:A new version of a resource description schema with schema type RESOURCE; schema_versions:A new version of the published federated search schema; and 13 more |  |
| D15 | Create request and Location header | 11: schema_content:The latest content of a resource description schema without a schema type; schema_content:The content of one version without schema type and resource type; schema_create:Create a resource description schema without a schema type; and 8 more |  |
| D16 | Latest content endpoint GET /schemas/{schemaName} | 8: schema_content:The latest content of a resource description schema without a schema type; schema_content:The latest content of a resource description schema with schema type RESOURCE; schema_content:The latest content of a federated search schema; and 5 more |  |
| D17 | Version content endpoint and revoked versions | 7: schema_content:The content of one version without schema type and resource type; schema_content:The content of one version of a federated search schema; schema_content:The content of one version with schema type RESOURCE and a resource type that is ignored; and 4 more |  |
| D18 | Retention of revoked schemas: what is tested here | 3: schema_content:A revoked resource description schema stays readable through the four reads; schema_content:A revoked federated search schema stays readable; schema_list:Filtering on status REVOKED lists a revoked schema |  |
| D19 | Default properties: check, not enrich | 8: schema_validation:A valid resource description schema is created without validation error; schema_validation:A valid new version is created without validation error; schema_validation:A resource description schema without a default property is rejected; and 5 more |  |
| D20 | Validation rules for SEARCH schemas | 3: schema_validation:A federated search schema with a syntax error is rejected; schema_validation:A federated search schema without any shape is rejected; schema_validation:A federated search schema needs no default properties |  |
| D21 | Stored and returned content | 5: schema_content:The latest content of a resource description schema without a schema type; schema_content:The latest content of a resource description schema with schema type RESOURCE; schema_content:The latest content of a federated search schema; and 2 more |  |
| D22 | Validation errors: status, detail and issues | 17: schema_create:A file that is not a .ttl file is rejected; schema_create:The file extension is checked before the name conflict; schema_events:A rejected create sends no event; and 14 more |  |
| D23 | Semantic validation: errors and warnings | 6: schema_validation:A schema with an unknown internal vocabulary term fails semantic validation; schema_validation:A new version with an unknown internal vocabulary term fails and the schema is unchanged; schema_validation:An external vocabulary term gives a warning, not an error; and 3 more |  |
| D24 | Webhook events: triggers, payload, delivery | 16: schema_events:Creating a published resource description schema sends SchemaPublished; schema_events:Creating a schema that is stored as revoked sends SchemaRevoked; schema_events:A new version of a published schema sends SchemaPublished; and 13 more |  |
| D25 | Provider notifications by e-mail | 11: provider_notifications:A new published resource description schema is announced to every Provider; provider_notifications:A new schema stored as revoked gets the published e-mail and then the revoked e-mail; provider_notifications:A new version is announced with its changelog; and 8 more |  |
| D26 | Authentication and authorisation responses | 24: access_control:Without a schema role the schema details cannot be read; access_control:Without a schema role the versions list cannot be read; access_control:Reads without a valid token are refused; and 21 more |  |
| D27 | Role names and role matrix | 15: access_control:Both roles may read the schema list and the schema content; access_control:Both roles may read the versions list; access_control:Without a schema role the schema details cannot be read; and 12 more |  |
| D28 | Access to webhook operations | 9: webhooks:A participant subscribes to both event types; webhooks:The schema admin lists the subscriptions; webhooks:The schema admin deletes a subscription; and 6 more |  |
| D29 | Webhook subscription rules | 15: schema_events:A subscriber gets only the event types it subscribed to; schema_events:A deleted subscription receives no more events; webhooks:A participant subscribes to both event types; and 12 more |  |
| D30 | Fields of the schema list and the versions list | 9: schema_list:The list is paginated with page 1 and 20 items by default and has the schema fields; schema_list:A schema admin reads the list too; schema_list:Filtering on schema type SEARCH returns only federated search schemas, without resource type; and 6 more |  |
| D31 | Ordering, paging and sorting | 12: schema_list:The list is paginated with page 1 and 20 items by default and has the schema fields; schema_list:A page or page size below 1 is rejected; schema_list:A page beyond the last page is an empty list; and 9 more |  |
| D32 | UI: errors, messages and navigation | 20: ui_schema_actions:A failed revoke shows the error detail and changes nothing; ui_schema_actions:A syntax error in a new schema is shown in the form; ui_schema_actions:A syntax error in a new version is shown in the form; and 17 more |  |
| D33 | UI: revoking a schema | 3: ui_schema_actions:Revoke a published schema after confirming; ui_schema_actions:Cancel in the revoke popup does nothing; ui_schema_actions:Revoke shows only for published schemas and there is no Publish button |  |
| D34 | UI: schema type and resource type filters | 4: ui_schema_create:Create a resource description schema through the form; ui_schema_create:Create the federated search schema through the form; ui_schema_list:Filtering the list re-calls the API with the filter values; and 1 more |  |
| D35 | UI: downloads and story scope | 3: ui_schema_actions:Download the latest content of a schema; ui_schema_actions:Download one version of a schema; ui_schema_actions:A failed download shows the problem detail |  |
| D36 | Terms for schema, schema types, actors and update | 1: ui_schema_list:The schema list shows one row per schema with its key columns |  |
| D37 | Criteria that need an internal failure |  | Internal-failure criteria are component tests only (D37). The store-down mode checks a 5xx problem end to end under D44 instead. |
| D38 | Environment: base URL and ports | 1: operations:The service reports liveness and readiness |  |
| D39 | Environment: identity provider and test users |  | Environment (identity provider, test users). Used by the harness (config.py, client.py), not a behaviour. |
| D40 | Environment: store and test isolation |  | Environment (store, isolation). Followed by the harness: unique run id per scenario, no reset. See contradiction C3. |
| D41 | Environment: mail stub |  | Environment (mail stub). Followed by stubs/ and smtest/mail.py. See contradiction C4. |
| D42 | Environment: vocabulary registry stub | 1: schema_validation:A schema with an unknown internal vocabulary term fails semantic validation |  |
| D43 | Environment: webhook receiver | 4: schema_events:A failing subscriber gets 3 attempts and the API answer does not change; schema_events:Delivery stops at the first success; schema_events:A subscriber that does not answer within the read timeout does not change the API answer; and 1 more |  |
| D44 | Build contract: decisions over the frozen OpenAPI | 8: schema_content:An Accept header the version read cannot satisfy gets 406; schema_list:An Accept header the list cannot satisfy gets 406; schema_list:The list answer varies on Accept; and 5 more |  |
| D45 | Security scheme of the OpenAPI versus D26 to D28 | 1: access_control:No OAuth2 scope is needed: the role alone allows the write |  |
| D47 | One not-found problem type | 10: schema_content:The latest content of a schema that does not exist is not found; schema_content:A resource description schema is not found as federated search schema; schema_content:A version that does not exist is not found, whatever its form; and 7 more |  |
| D48 | Value rules for resourceType and version | 12: schema_content:A version that does not exist is not found, whatever its form; schema_content:A schema name that breaks the pattern is rejected before the lookup; schema_create:A federated search schema with a resource type is rejected and not created; and 9 more |  |
| D49 | Decisions over the BP02C process text |  | Reading rule for BP02C. Its outcomes are the D7, D8 and D13 scenarios. |
| D51 | Vocabulary Manager slow or down, and deprecated vocabularies |  | Deprecated vocabulary warning needs a deprecated vocabulary in the Vocabulary Manager stub. The build profile gives no way to register one. Question Q3. |
| D52 | Read path for the Provider hand-over (BP05B) |  | Read path through the Tier 2 gateway and the catalogue, out of scope (D2). The reconcile read it names is the plain GET /schemas, covered under D30. |
| D53 | Replacing a published schema, and revoking the last one | 6: schema_create:A new schema is published when only revoked schemas of its resource type exist; schema_create:The name of a revoked schema cannot be reused; schema_create:A federated search schema is published when only revoked federated search schemas exist; and 3 more |  |
| D54 | Concurrent writes in one scope | 4: schema_create:Parallel creates of different names in one empty scope publish exactly one; schema_create:Parallel creates of the same name give one 201 and conflicts for the rest; schema_create:Parallel creates of federated search schemas publish exactly one; and 1 more |  |
| D55 | Order of checks on schema writes | 15: access_control:The role is checked before the request is validated; schema_create:An Accept header the create cannot satisfy gets 406 and nothing is stored; schema_create:A file that is not a .ttl file is rejected; and 12 more |  |

## Rule tags used

| Rule | Scenarios |
|---|---|
| API-36 | 2 |
| API-37 | 4 |
| API-38 | 4 |
| API-39 | 1 |
| API-44 | 5 |
| API-46 | 11 |
| ARCH-32 | 3 |
| BLG-col-filter | 1 |
| BLG-col-paging | 5 |
| BLG-col-sort | 1 |
| BLG-err-problem | 25 |
| MACH-08 | 1 |
| NFR-04 | 2 |
| NFR-07 | 1 |
| OWASP-02 | 10 |
| OWASP-08 | 11 |
| OWT-A02 | 1 |
| OWT-A05 | 2 |
| OWT-A10 | 2 |
| SEC-05 | 8 |
| a11y | 4 |

## Counts

Scenarios (outline rows counted one by one): 294.

| Feature | Scenarios |
|---|---|
| access_control | 27 |
| operations | 2 |
| provider_notifications | 11 |
| schema_content | 20 |
| schema_create | 37 |
| schema_events | 16 |
| schema_list | 25 |
| schema_revoke | 20 |
| schema_validation | 19 |
| schema_versions | 39 |
| store_down | 7 |
| ui_accessibility | 4 |
| ui_schema_actions | 18 |
| ui_schema_create | 15 |
| ui_schema_list | 9 |
| webhooks | 25 |

| Tag kind | Scenarios |
|---|---|
| AC | 161 |
| decision | 286 |
| needs_internal_vocabulary | 5 |
| negative | 179 |
| serial | 78 |
| slow | 2 |
| store_down | 7 |
| ui | 46 |
| wip | 2 |

## Quality targets (Q decisions)

There are no Q decisions in `input/decisions/decisions.json`. So there is no load test and no `load/` folder. `./run.sh load` writes `reports/load.json` with status `skipped` and exits 0.

NFR-13 (performance targets need a measured baseline) is why nothing is invented here: without a Q decision there is no agreed number to check. The functional NFR tags that do have scenarios are NFR-04 (2 scenarios) and NFR-07 (1, `@wip`).

## Regression scenarios

`input/regressions/REGRESSIONS.md` has no entry ("No build bug yet") and `input/regressions/features/` has no feature file. No regression scenario is included.

The register's "Not taken" section mentions a rule "covered by the two `@D64 @pso-source` scenarios". D64 is not in the current decisions. That behaviour (a RESOURCE schema needs a resource type) is now D4 and is covered by schema_create.feature "A resource description schema without a resource type is rejected" (`@D4`).

## Assumptions

- A1. The default properties check (D19) needs a valid resource description schema. The specs give the five offering links and three default properties, but not every namespace. The fixtures use `http://w3id.org/gaia-x/validation#`, `http://w3id.org/gaia-x/simpl#`, `http://schema.org/` and Dublin Core terms. If the build uses other IRIs, put corrected fixtures in a folder and set `FIXTURES_DIR`.
- A2. Which namespaces the SDK treats as internal or external is not specified (D23). The semantic error scenarios (`localReferenceUnavailable`) carry `@needs_internal_vocabulary` and run only when `INTERNAL_VOCABULARY_BASE` gives the build's value; otherwise they are skipped with "environment not configured". The external warning scenarios always check 201 and the stored state, and check the code `externalReferenceSkipped` only when `EXTERNAL_VOCABULARY_BASE` is set. A run starts with a fixture precheck: if the build rejects `resource-valid.ttl`, the run stops with one clear message (A1).
- A3. Provider e-mails are read from Mailpit (`MAIL_API_URL`, port 8295), the mail sink named in `build.yaml`. If the build uses the Apprise stub of D41 instead, set `APPRISE_JOURNAL_URL` and the same steps read the stub journal.
- A4. SIMPL-19992/AC4 is read as the negative subscription rules (bad URL, empty or unknown events) and AC5 as delete of an unknown id (404).
- A6. Provider e-mail recipients are checked against the canned stubs: exactly data.provider@ and app.provider@, never consumer@ or disabled.provider@ (D25, D41). If the stack uses other stub data, set `PROVIDER_EMAILS` and `NON_PROVIDER_EMAILS`.
- A7. Version order (D31): the tests check only that versions 10 and 11 come before 2 to 9. Where version 1 sits depends on the form of the version subject URI (D15 path form or the glossary form with a query string), which is open.
- A5. D6 allows only three resource types, so scenarios cannot each own a resource type (D40). Scenarios that need a PUBLISHED schema first revoke every PUBLISHED schema of their scope. D53 allows this. These scenarios carry `@serial` and must not run in parallel.

## Questions

- Q1. No health URL. NFR-07 and MACH-08 need a health or readiness endpoint, but the build profile gives none. The scenario is `@wip`. Set `HEALTH_URL` to run it.
- Q2. No short-lived token. An expired token test (401) needs a client whose tokens live a few seconds. The build profile gives none. The scenario is `@wip`. Set `SHORT_TOKEN_CLIENT` and `SHORT_TOKEN_LIFESPAN_SECONDS` to run it.
- Q3. Vocabulary Manager stub. D42 names a stub, but the build profile gives no way to register a vocabulary or mark it deprecated. D51 (deprecated vocabulary warning) is therefore not tested. External references are tested with an unknown external IRI (warning `externalReferenceSkipped`).
- Q4. The build profile does not give the base URLs of the Identity Provider, Authentication Provider and Apprise stubs. `stubs/stub_server.py` serves the first two plus an Apprise recorder on port 8297; the stack must point at it.
- Q5. D24 says a subscription is deleted after 10 failed deliveries. It is not clear whether one event with 3 failed attempts counts as 1 or 3 failures. The test sends 10 events (10 new versions of a schema that stays REVOKED) to a receiver that always answers 500, and checks only that the subscription is gone at the end. That holds under both readings. It is `@slow`.

- Q6. A new version that republishes a REVOKED schema: is the event SchemaPublished (D12, D24 first sentence), SchemaRevoked (D24 text on REVOKED schemas), or both?
- Q7. With the store unreachable, must the API answer 500 InternalServerErrorResponse end to end, or is any 5xx problem enough? D37 keeps the 500 to component tests; the store-down mode accepts any 5xx problem.
- Q8. SIMPL-32790 asks for a "Creation Date" column, but D30 makes `created` in GET /schemas optional. The UI scenario asks for the column only when the API returns `created`.

## Gaps the suite does not cover

- D24 "a later success resets the failure count": it needs 9 failed events, one success and more failures, about 30 extra events with backoff. Not added; it would be another `@slow` scenario of several minutes.
- D29 URL normalisation: the rules are not given (C10). The receiver URL the tests use is already in normal form (lower-case host, explicit port, no dot segments), so the echoed `targetUrl` check does not depend on them.
- D8 "title and description are required for SEARCH": covered for RESOURCE only (schema_create, missing required field). The same multipart check applies; a SEARCH row is cheap to add later.
- D22 stage 1, a non-text media type: the suite checks a file with a wrong extension (`schema.txt`) and a syntax error, not a binary upload with a `.ttl` name.
- D53 "no warning in the API": the revoke-last-published scenarios check 200 and the empty scope, not the absence of a warning field, because the response schema has no warning field to be absent.

## Contradictions and unclear decisions

- C1. The glossary lifecycle table says a RESOURCE schema stored as REVOKED at create raises no event and no e-mail. D7 and D24 say it raises SchemaRevoked and D25 sends the revoked e-mail. The tests follow the decisions.
- C2. The glossary says PATCH on a REVOKED schema answers 200. D10 says 409 `Schema is already in status REVOKED`. The tests follow D10.
- C3. D40 and `build.yaml` say each scenario uses its own resource type. D6 and D48 allow only Data, Application and Infrastructure. See A5.
- C4. `build.yaml` names Mailpit (SMTP). D41 names an Apprise HTTP stub. See A3.
- C5. D38 gives ports 8080 and 4200. The build profile gives 8296 and 4533. The defaults follow the build profile.
- C6. The glossary still refers to D46 (allow list) and D50 (outbox). Both are dropped. Nothing tests them.
- C7. D24 says a new version on a REVOKED schema raises SchemaRevoked. D12 says such a version republishes the schema when its scope is free, and D24's first sentence sends SchemaPublished when a version is stored and the schema is PUBLISHED. When the schema stays REVOKED the tests expect SchemaRevoked. When it is republished they check only the status change and that a SchemaPublished or SchemaRevoked event arrives (Q6).
- C8. D25 lists "Event occurrence date" and "Follow-up actions" lines. It is not clear whether both apply to the new schema e-mail. The tests check them only for the new version e-mail.
- C9. D54 says of two concurrent new versions "one gets 409" and also "as if it arrived after the other". The test checks only the invariant: distinct version numbers and a consistent list.
- C10. D29 says the subscription id is derived from URL and events, but does not say how URLs are normalised. The tests use exactly the same URL text.

## AC mapping for unnamed criteria

- SIMPL-13343: AC3 401, AC4 403, AC5 400. SIMPL-32258: AC4 401, AC5 403, AC6 400.
- SIMPL-13364 and SIMPL-32798: AC1 version not found, AC2 schema not found, AC3 positive, AC4 second positive (32798).
- SIMPL-20529: AC2 revoke, AC3 400, AC4 403, AC5 404, AC6 406, AC7 409.
- SIMPL-13361: AC1 positive, AC2 403, AC3 400, AC4 404, AC5 406. AC6 is a 500 (D37, component tests).
- SIMPL-17066: AC1 to AC6 positive, AC7 to AC12 negative.

## UI scenarios (step 60)

`./run.sh ui` runs the 46 `@ui` scenarios of `ui_schema_list`, `ui_schema_create`, `ui_schema_actions` and `ui_accessibility` against `UI_URL` (default `http://localhost:4533`). It writes `reports/ui.json` (behave JSON), `reports/a11y.json` (axe violations per page) and a screenshot per failed scenario in `reports/ui-screenshots/`. The browser starts once per run; every scenario gets a new, empty browser context (no stored cookies, storage or sessions) and logs in through the identity provider form with a D39 user.

No scenario is `@manual`. Two scenarios (`@needs_internal_vocabulary`, semantic errors in the form) are skipped with "environment not configured" unless `INTERNAL_VOCABULARY_BASE` is set (A2, Q3).

How elements are found:

- Texts, labels and column names come from the stories and decisions only (D26, D32, D33, D35, D36, SIMPL-15837, SIMPL-32790, SIMPL-13346, SIMPL-32787, SIMPL-32800, SIMPL-32808, SIMPL-13361, SIMPL-20067). They are matched without case, spaces and a trailing `*`. Where a story and a decision use two words for one control, both count ("Create New Schema" or "New schema", "Create New Version" or "New version", "confirm" or "Revoke" in the popup, RESOURCE or "resource description schema" (D36), "Latest Change" or "changelog" (SIMPL-13346)).
- No test id, CSS class, route or element id of the build is used. Generic HTML is used where no text applies: the form's submit button, the file input, table rows and column headers, dialog roles.
- API calls are read from the browser's network log. Error answers (403, 400, 404, 406, 500 on PATCH, 500 on GET) are stubbed in the browser for that scenario only.
- Every text check waits for the text with a timeout (`UI_TIMEOUT_MS`, default 20 s). No dialog or message is read once at the moment it appears.

Assumptions:

- A-UI-1. UI scenarios name their schemas `A` + a number that goes down with time (`smtest.world.ui_name`). GET /schemas orders by name (D31), so the newest UI schema is on the first page of the list without paging or filtering.
- A-UI-2. "The user is on the details page of X" (a Given) opens the page with the schema name when it is a link, else with a row action named "Versions", "Details", "View" or "Open" (the "versions page" of SIMPL-13346). The scenario "Clicking a schema name opens its details page" checks the name itself and accepts no fallback.
- A-UI-3. An expired session is simulated: the identity provider cookies are removed, a token refresh is refused, and the API answers 401 "Token expired". The UI must then send the user to the identity provider login.
- A-UI-4. "A filter with no match" uses status PUBLISHED with resource type Infrastructure, after the scenario revokes every PUBLISHED Infrastructure schema through the API (allowed by D53, as the API scenarios do).
- A-UI-5. "Inline message next to a field": the control is `aria-invalid` with a described-by text, or the smallest element around the control holds a text such as "required", "please", "must" or "missing".
- A-UI-6. A sort control works when a click on the column header reverses the order of the rows on the page, or sets `aria-sort`, and no request with a sort parameter goes to the API (D31).

Last result (13 Dec 2026, two runs, same result both times): 46 scenarios: 37 pass, 7 fail, 2 skipped.

| Scenario | Class | What differs |
|---|---|---|
| ui_schema_list: The schema list shows one row per schema with its key columns | build differs from spec | No "Latest Version" column (the build shows "Version"). Also no "Creation Date" column although GET /schemas returns `created` (Q8). |
| ui_schema_list: Clicking a schema name opens its details page with all versions | build differs from spec | The schema name is plain text, not a link (SIMPL-15837/AC3, SIMPL-32790/AC3). |
| ui_schema_list: A filter with no match shows the headers, an empty body and a no-results message | build differs from spec | On "0 of 0" two pagination buttons (next and last page) stay enabled (SIMPL-15837/AC5). |
| ui_schema_list: The versions page lists each version | build differs from spec | The versions table has no SchemaType and no Resource Type column (SIMPL-32787/AC1). |
| ui_schema_create: Front-end validation of the new version form (uploads no file) | build differs from spec | No inline message next to the file field when no file is chosen; the submit button is disabled (SIMPL-32808/AC4, D32). |
| ui_accessibility: schema list page | accessibility finding | `button-name` (critical): the 4 icon-only pagination buttons have no accessible name. |
| ui_accessibility: schema details page | accessibility finding | `button-name` (critical): the same 4 pagination buttons of the versions table. |

The create form and the new version form have no WCAG 2.1 AA violation. Test-writer bugs found and fixed during the runs: the multipart body of an upload was not in the request event (now read by a pass-through route), and the list answer was read after a page reload (now the latest answer is read).

Questions:

- Q-UI-1. D33 says the success message after a revoke is "Success" / "Schema status changed"; SIMPL-13361 says 'Schema "{name}" revoked successfully.'. The suite follows D33.
- Q-UI-2. No decision sets an accessibility level. The `@a11y` scenarios use WCAG 2.1 AA from the step 60 brief; their failures are findings, not spec differences.
