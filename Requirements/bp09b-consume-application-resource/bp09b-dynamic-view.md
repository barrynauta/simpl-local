<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP09B - Consumer consumes an application resource from a Provider](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp09b-consume-application-resource?ref_type=heads) / Dynamic view
</div>

# BP09B Dynamic View

## Source

> **See also: [Business process overview](business-process.md)** — narrative description of this business process, including actors, prerequisites, outcomes, and the full hierarchy of sub-processes.

---

## Trace

BP09B describes how an Application Consumer requests and consumes an application resource from an Application Provider, either within the same data space or from a federated data space. The application resource may be application code, a hosted application or managed service, or an application deployed on infrastructure selected for the scenario.

The access channel and credentials depend on the scenario: repository access for application code, a service URL or API key for a hosted service, contact information for provisioned infrastructure access, or deployment instructions for an application deployed by the Consumer.

Preconditions
-------------

* **Data space configured:** the Governance Authority has configured the catalogue with the vocabularies and schemas needed for resource descriptions, contract clauses, and foundational components (BP02).
* **Participants onboarded:** the Application Consumer and Application Provider have completed onboarding (BP03A).
* **End user authenticated and authorised:** the End User has the role and permissions required to perform the process (BP03B).
* **Resource description published:** the application resource is published in the application catalogue with its available application-sharing scenarios (BP05B).
* **Resource selected:** the Application Consumer has found and selected the application resource through the catalogue (BP06).
* **Usage contract established:** a valid usage contract governs consumption of the application resource (BP07).
* **Scenario and access channel defined:** the resource description identifies the sharing scenario and the credentials, connection details, endpoint, or deployment instructions required for that scenario.
* **Scenario 3 deployment capability:** the Application Consumer has an application deployer capable of reaching the target execution environment and performing the application deployment instructions. This also applies when the deployment instructions originate from a federated data space.

For federated consumption, federation relationships and identity-attribute mapping must be configured, federated catalogue search must be available, and the application resource must be published and discoverable in the catalogue. A valid cross-data-space usage contract must also be established through BP07.

Application-sharing scenarios
-----------------------------

The request and subsequent flow depend on the application-sharing scenario:

* **Scenario 1: Access to application code.** The Consumer specifies contact information for receiving credentials or connection details, such as a Git access token, and the Provider supplies access to the application code.
* **Scenario 2: Application bundled with infrastructure provisioning.** The Consumer specifies contact information for provisioning notifications and application access information. The Provider provisions infrastructure and deploys the application through BP08.03 and BP08.04, then provides the required credentials and connection details through BP08.05.
* **Scenario 3: Deployment on Infrastructure Provider or local infrastructure.** The Consumer specifies the destination endpoints and credentials where the deployment instructions can be made available. The Provider prepares the instructions, the Consumer completes sensitive variables and runtime parameters, and the Consumer performs the deployment on the target runtime.
* **Scenario 4: Access to a managed service.** The Consumer specifies contact information for receiving credentials or connection details. The Provider supplies the service URL, API key, or equivalent access information.

The scenarios share the request and access-policy verification steps, then follow their applicable access or deployment path.

Dynamic flow
------------

![ACV Dynamic - BP 09B - Consumer receives data processing service over a dataset via an Application.png](media/ACV%20Dynamic%20-%20BP%2009B%20-%20Consumer%20receives%20data%20processing%20service%20over%20a%20dataset%20via%20an%20Application.png)

### Request and catalogue lookup

1. **Request consumption of app asset:** the Application Consumer initiates consumption of the selected application asset from the Catalogue Client Application, based on a local or federated catalogue search result.
2. **Request App:** the Consumer submits the application request through the Catalogue Client Application.
3. **Request Offering:** the Contract Negotiation Adapter receives the request and forwards it to the Provider-side Connector Control Plane to retrieve the offering.
4. **Check local asset catalogue:** the Connector Control Plane checks whether the requested asset is registered in the Provider's Asset Catalogue. The diagram labels the two outcomes **Asset registered in the connector** and **Asset not registered in the connector**.
5. **Return Offering:** when the asset is registered, the Connector retrieves the offering details, including usage and access policies, and returns them to the Consumer through the Contract Negotiation Adapter. This is shown as the diagram's **Return Offering** transition.
6. **Respond with resource not found:** when the asset is not registered, the flow returns a resource-not-found response.
7. **Notify end user resource not found:** the Consumer is notified of the failed catalogue lookup and the failure branch ends.

### Contract and policy evaluation

1. **Request contract negotiation:** after reviewing the offering in the Catalogue Client Application, the Consumer accepts the applicable usage and access policies and enters the contract negotiation flow.
2. **Negotiate contract:** the Contract Negotiation Adapter composes the contract negotiation request and sends it to the Provider-side Connector Control Plane.
3. **Agree to usage contract:** the Consumer and Provider agree to the usage and access policies for the application resource.
4. **Contract agreement complete:** the Connector finalises the contract and sends confirmation so the consumption flow can continue.
5. **Evaluate policy:** the Policy Engine evaluates the request against the predefined policy rules attached to the application resource. The diagram labels the outcomes **Policy check succeeded** and **Policy check failed**.
6. **Notify about violation:** if the policy check fails, the Consumer is notified about the policy violation.
7. **Notify end user about the violation:** the violation notification is delivered to the end user and the failure branch ends.

### Application deployment preparation

1. **Request resource access:** after a successful policy check, the Consumer request the consumption of the application
2. **Trigger app deployment preparation:** the connector triggers the workflow able to send deployment instructions to the Consumer
3. **Create and Configure Workbook:** the deployment workbook is created and configured from those instructions.
4. **Finalize Workbook:** the workbook is finalised with the required configuration and runtime values.
5. **Trigger deployment worfklow:** the Asset Orchestrator sends the consumption command to the Orchestration Plattform to trigger the deployment workflow
6. **Start workflow run:** the orchestration engine starts the deployment workflow for the application.
7. **Create Run Worker:** the execution worker for the run is created.
8. **Prepare Deployment instructions:** workflow is run on the execution worker, it sends the workbook to the consumer and prepare the deployment
9. **Start Deployment:** the automated provisoining service deploys the workbook on the target infrastructure
10. **Send Credentials:** the workflow relays the access information to the consumer

---

## Participants

- [**catalogue-client-application**](https://code.europa.eu/simpl/simpl-open/integration/resource-discovery/search-engine/catalogue-search) — Catalogue Client Application (Consumer's interface for resource selection and policy agreement)
- [**connector**](https://code.europa.eu/simpl/simpl-open/integration/resource-sharing/resource-sharing-runtime/connector) — Connector (contract negotiation control plane on the Provider side; includes Contract Negotiation Adapter)
- [**infrastructure-provisioner**](https://code.europa.eu/simpl/simpl-open/infrastructure/provisioning/infrastructure-provisioning) — Infrastructure Provisioner / Triggering Module (provisions infrastructure and deploys application on command)
- [**simpl-catalogue**](https://code.europa.eu/simpl/simpl-open/integration/resource-discovery/resource-catalogue) — Simpl Catalogue / Asset Catalogue (consulted during asset validation)
- [**Policy-Engine**](https://code.europa.eu/simpl/simpl-open/integration/resource-sharing/resource-sharing-runtime/connector) — Part of the Connector
- [**Infrastructure Orchestrator**](https://code.europa.eu/simpl/simpl-open/data/supporting-data-services/data-orchestration/semaphoreui-deployer-service) — Deployer service
