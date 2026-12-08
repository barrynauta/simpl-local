<!--
key: SIMPL-6778
type: Story
summary: UI for requesting a resource via the search client
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
affected_release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-5634]
created: 2024-10-30
updated: 2026-12-01
-->

# SIMPL-6778 - UI for requesting a resource via the search client

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-5634](../README.md) (Epic) › SIMPL-6778 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Consumer,

I want to use a UI to request a data resource by selecting a data resource description that was in the list resulting from a search,

so that I can initiate the consumption process

**Process flow:**

1. the consumer is searching for a resource
2. will find the resource
3. clicks "Request resource" button
4. enter an e-mail (for infrastructure offering) or data destination details (for data offering)
5. start requesting for resource - STATUS REQUESTED
6. start contract negotiation
7. triggering a contract with the provider's policies to request access to a resource selected by the consumer
8. consumer gets a contract from provider with the policies
9. consumer clicks accept or decline button
10. once consumer accepts the provider will receive request for data access from consumer
11. provider decides if contract negotiation finalises successfully - status FINALISED or terminates - status TERMINATED
12. once status FINALISED the button "Start data transfer" appears for the consumer
13. consumer clicks the button - status changes to COMPLETED
14. consumer can access the requested data

**AC:**

 \* The search UI (quick and advanced search) need to be extended by having "Request resource" buttons next to SD offerings.

 \* In the UI needs to be a field where the user can enter an E-Mail Address (depending if he requests for infrastructure offering data) or fields for data destination details (for requesting data offering), for now there is no implementation for application offering. These fields are used to specify to which location the data should be downloaded.

 \* A "Request resource" button will trigger the Contract Negotiation Endpoint of the EDC Connector, using the API to request a bundled resource: \[REDACTED\]

 \* The UI should show statuses depending on the state of contract negotiations in which the contract is currently located (REQUESTED, FINALISED, TERMINATED, COMPLETED).

 \* To check the current status there should be a "Refresh status" button, which consumer should press to know about the status change (no automatic status change at the moment).

 \* Another button should also be visible when the contract negotiation ends with the FINALISED status, which will trigger the transfer process. The button should be named "Start data transfer".

 \* After completing the entire process, the consumer should be able to open the transferred data successfully and also to see its content.

 \* The consumer cannot access data to which he did not request access or for which the sharing process ended with the status TERMINATED.

**Link to Figma:**

\[https://www.figma.com/design/Nxlf9XhaENiUZJXsQNEUMh/SIMPL-search-contract-transfer?node-id=0-1&t=YqtLH4KncJc8rZpV-1\]

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-5634 - A consumer submits a data consumption request via UI and API](../README.md) (Epic)

