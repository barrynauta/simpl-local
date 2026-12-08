<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP09A - Consumer consumes a data resource](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp09a-consume-data-resource?ref_type=heads) / Dynamic view
</div>

# BP09A Dynamic View

## Source

> **See also: [Business process overview](business-process.md)** — narrative description of this business process, including actors, prerequisites, outcomes, and the full hierarchy of sub-processes.

---

## Trace

This section describes the capabilities falling behind the scope of the current release and will be enhanced at a later time. In particular it includes only the direct data download capability for data sharing.

The Data Provider is open to offering straightforward access to the dataset for the consumer. This access can be facilitated through a direct download, making the process simple and efficient. To ensure proper governance, a formal contract will be established between both parties. Since the data is downloaded, Simpl no longer has control over its usage, and therefore this contract will define and enforce legally binding usage policies as well as access policies. These measures will provide clarity and security for both the Data Provider and the consumer, safeguarding proper usage of the data.

**Preconditions:**

* Data Provider has registered the resource at the Connector;
* Data Provider has created the SD for the resource (meta data description) and uploaded the SD to the data catalogue;
* Consumer has logged in through their agent;
* Consumer found the needed dataset using the searching capabilities on the Data Catalogue;
* If the contract doesn't exist, Consumer and Provider must establish a Contract on the requested resource (BP7 - see relative architecture for further details);
* Consumer has available and compatible storage.

**Assumptions for the current release:**

* The existence of the contract is not checked.

The view shows the dynamic application view of consuming a data resource by directly being given access to the dataset. It outlines the key functional components involved in the process of consuming a data resource.

The consumer initiates a request for the resource previously found in the catalogue, for which a contract has already been established. This request is sent to the provider through the connector. Upon receiving the request, the provider verifies the policies to ensure that the consumer has the necessary permissions to perform the requested action. The policies that are checked are only those that can technically be enforced. For all others, since the dataset is downloaded, the contract enforces the legally binding usage policies. Once the policies are confirmed, the transaction takes place between the two data orchestrator components, which, at the moment, are implemented as extensions of the EDC connector. These orchestrator components handle the interface between the connector and the actual source on the provider side and sink on the consumer side of the data.

![ACV Dynamic - BP 09A - Consumer consumes a data resource from the provider.jpg](media/ACV%20Dynamic%20-%20BP%2009A%20-%20Consumer%20consumes%20a%20data%20resource%20from%20the%20provider.jpg)

1. **Dataset Selection by the Consumer**:

   * The process begins in the *Catalogue Client Application* on the consumer side, where the consumer selects a dataset of interest. This action initiates a *"Request Consumption of Data Asset"* message, which is sent to the *Contract Negotiation Adapter*.
   * This message signals the consumer’s intent to access the resource and moves the negotiation process forward.
2. **Creation of Request Bundle**:

   * The *Contract Negotiation Adapter* takes the consumer’s request and compiles a *Request Bundle*.
   * This bundle includes information about the selected dataset and any initial parameters needed to facilitate negotiation. It is forwarded to the consumer’s *Connector (Control Plane)* for further processing.
3. **Requesting an Offering from the Provider**:

   * The consumer’s *Connector (Control Plane)* sends a *Request Offering* message to the provider’s *Connector (Control Plane)*.
   * This step involves querying the provider’s system to locate the requested dataset and determine its availability.
4. **Asset Validation by the Provider’s Connector**:

   * The provider’s *Connector (Control Plane)* checks the *Asset Catalogue* for the requested dataset:
     + **If the dataset is not found**, the provider responds with a *Resource Not Found Message*. This message is propagated back through the consumer’s *Connector* and *Contract Negotiation Adapter* to notify the consumer, effectively halting the process.
     + **If the dataset is found**, the workflow transitions into the contract negotiation phase.
5. **Contract Negotiation Between Connectors**:

   * Once the dataset is validated, the consumer and provider’s *Connectors (Control Planes)* begin negotiating the terms of usage.
   * This includes setting access conditions, pricing, compliance requirements, and obligations. The outcome of this step is a draft contract that must undergo further validation.
6. **Policy Evaluation on the Provider’s Side**:

   * The draft contract is sent to the provider’s *Policy Engine* for evaluation against governance and compliance rules.
     + **If the policy check fails**, the *Policy Engine* sends a notification back to the consumer (via the *Connector Control Plane* and *Contract Negotiation Adapter*) explaining the violation. The process halts here unless the consumer modifies the request to comply.
     + **If the policy check succeeds**, the *Policy Engine* approves the contract, and the workflow proceeds to finalisation.
7. **Notification of Policy Check Results**:

   * The results of the policy evaluation (either success or failure) are sent back to the consumer’s *Connector (Control Plane)*.
   * **In case of failure**, the *Contract Negotiation Adapter* notifies the consumer, providing details about the violation.
   * **If the policy check is successful**, the contract is finalised and marked as complete.
8. **Finalisation of Contract Agreement**:

   * Once approved, the contract agreement is formalised within the *Control Plane* of both the consumer and provider connectors.
   * At this point, both parties have a binding agreement that governs the terms for the upcoming data transfer.
9. **Initiation of File Transfer Request**:

   * With the contract in place, the consumer’s *Data Plane Extension for S3* sends a *Request File Transfer* message to the provider’s *Data Plane Extension for S3*.
   * This request includes the **contract agreement ID** as a reference, ensuring that the data transfer adheres to the agreed terms.
10. **Processing the File Transfer**:

    * The provider’s *Data Plane Extension for S3* verifies the file transfer request using the contract ID and cross-checks it against the agreed terms.
    * Once validated, the dataset is securely transferred to the consumer, completing the process.

---

## Participants

- [**catalogue-client-application**](https://code.europa.eu/simpl/simpl-open/integration/resource-discovery/resource-catalogue) — Catalogue Client Application (Consumer's interface for dataset selection)
- [**connector**](https://code.europa.eu/simpl/simpl-open/integration/resource-sharing/resource-sharing-runtime/connector) — Connector (contract negotiation control plane on both Consumer and Provider sides; includes Contract Negotiation Adapter and Data Plane Extension for S3)
- [**simpl-catalogue**](https://code.europa.eu/simpl/simpl-open/integration/resource-discovery/resource-catalogue) — Simpl Catalogue (Provider's Asset Catalogue consulted during asset validation)
- [**Policy Engine**](https://code.europa.eu/simpl/simpl-open/integration/resource-sharing/resource-sharing-runtime/connector) — Part of the Connector Service
