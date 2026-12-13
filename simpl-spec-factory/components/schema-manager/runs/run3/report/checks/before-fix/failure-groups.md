## Failure groups (13 failed scenarios, 11 distinct causes)

Grouped by the normalised message of the first failed step (pipeline/failure_groups.py). Scenarios in one group most likely share one cause: look for that cause first, in the build or the stack, before fixing scenarios one by one.

1. **2 scenarios**: `<- 415 application/problem+json;charset=UTF-<n> {"type":"urn:problem-type:simpl:unsupportedMediaType","href":"https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/415","title":"Unsupported Media Type","status":415,"detail":"Server refused to accept the request because the message content`
   - failed step: Then the response is a problem with status 400 (2)
   - in 2 features, for example: A missing required field is rejected and nothing is stored -- @1.4 one required field missing each time; A new version without a file is rejected
2. **2 scenarios**: `button-name (critical, <n> nodes): Buttons must have discernible text`
   - failed step: Then it reports no WCAG 2.1 AA violations (2)
   - in 1 features, for example: The schema list page has no WCAG 2.1 AA violations; The schema details page has no WCAG 2.1 AA violations
3. **1 scenarios**: `Assertion Failed: 'SIMPL New Schema Published' for Sm55F0480029A went to ['provider-one@simpl.local', 'provider-two@simpl.local'], expected exactly ['app.provider@example.org', 'data.provider@example.org'] (D25)`
   - failed step: And the provider e-mail "SIMPL New Schema Published" naming "A" went to exactly the Providers (1)
   - in 1 features, for example: A new published resource description schema is announced to every Provider
4. **1 scenarios**: `Assertion Failed: 'SIMPL New Schema Version Published' for Sm55F0480032A went to ['provider-one@simpl.local', 'provider-two@simpl.local'], expected exactly ['app.provider@example.org', 'data.provider@example.org'] (D25)`
   - failed step: And the provider e-mail "SIMPL New Schema Version Published" naming "A" went to exactly the Providers (1)
   - in 1 features, for example: A new version is announced with its changelog
5. **1 scenarios**: `Assertion Failed: 'SIMPL Schema Revoked' for Sm55F0480035A went to ['provider-one@simpl.local', 'provider-two@simpl.local'], expected exactly ['app.provider@example.org', 'data.provider@example.org'] (D25)`
   - failed step: And the provider e-mail "SIMPL Schema Revoked" naming "A" went to exactly the Providers (1)
   - in 1 features, for example: A revoked schema is announced to every Provider
6. **1 scenarios**: `<- 200 application/json {"page":<n>,"totalPages":<n>,"total":379,"pageSize":100,"next":"/schemas?page=<n>&pageSize=100","metadata":[{"name":"A82028321996241A","title":"Title of A82028321996241A","description":"Description of A82028321996241A","resourceType":"Data","schemaType":"RESOURCE","version":"<n>","ch`
   - failed step: And "Alpha" is listed before "Zeta" (1)
   - in 1 features, for example: The list is ordered by name ascending
7. **1 scenarios**: `Assertion Failed: no inline message next to the file field`
   - failed step: Then the form shows an inline message next to the file field (1)
   - in 1 features, for example: Front-end validation of the new version form -- @1.2 
8. **1 scenarios**: `Assertion Failed: columns missing: ['Latest Version']; the table shows ['Schema name', 'Title', 'Description', 'Resource type', 'Schema type', 'Version', 'Changelog', 'Status', 'Actions']`
   - failed step: And the table shows the columns "Schema Name, Title, Description, SchemaType, Resource Type, Latest Version, Status" (1)
   - in 1 features, for example: The schema list shows one row per schema with its key columns
9. **1 scenarios**: `Assertion Failed: the schema name A82028318150232A in the list is not a link or button (SIMPL-<n>/AC3: click on the name)`
   - failed step: When the user clicks the name of "A" (1)
   - in 1 features, for example: Clicking a schema name opens its details page with all versions
10. **1 scenarios**: `Assertion Failed: <n> pagination buttons are visible and enabled on an empty result: ['(no name)', '(no name)']`
   - failed step: And the pagination controls are disabled or hidden (1)
   - in 1 features, for example: A filter with no match shows the headers, an empty body and a no-results message
11. **1 scenarios**: `Assertion Failed: columns missing: ['SchemaType', 'Resource Type']; the table shows ['Version', 'Changelog', 'Creation date', 'Actions']`
   - failed step: And the versions table shows the columns "Version, SchemaType, Resource Type, Creation Date, Latest Change" (1)
   - in 1 features, for example: The versions page lists each version
