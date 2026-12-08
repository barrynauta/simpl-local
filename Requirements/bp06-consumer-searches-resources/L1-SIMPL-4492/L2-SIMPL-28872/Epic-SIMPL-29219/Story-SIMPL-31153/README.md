<!--
key: SIMPL-31153
type: Story
summary: A Trusted Governance Authority forwards and receives resource-description details via API
status: PBI INTERNAL QA
priority: Low
components: [Search]
parents: [SIMPL-29219]
created: 2026-08-04
updated: 2026-12-02
-->

# SIMPL-31153 - A Trusted Governance Authority forwards and receives resource-description details via API

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-28872](../../README.md) (L2) › [SIMPL-29219](../README.md) (Epic) › SIMPL-31153 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to receive a resource-detail request from `consumer`, forward it to the relevant Trustor Governance Authority, and receive the response via API,

**so that** I can provide it to the Consumer.

**Note**

This ticket also covers the scope of \[REDACTED\]

### Acceptance criteria

#### AC1 - Receive and forward the detail request

**Given** I, the Governance Authority, am trusted by a Trustor Governance Authority

**And** a resource description belonging to a catalogue of that Trustor Governance Authority

**When** I receive from a C`onsumer` a request for the details of that resource description

**Then** I forward the request to the Trustor Governance Authority

#### AC2 - Return the Trustor response to the Consumer flow

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**And** I have forwarded  the request to the Trustor Governance Authority

**When** the Trustor Governance Authority returns the details of the requested resource description, -along with the associated schema-

**Then** Simpl-Open forwards the resource description details -and associated schema- to the Consumer

#### AC3 - Inactive or invalid catalogue ID

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**When** the catalogue id is invalid or inactive

**Then** Simpl Open rejects the request and shows an error code 404

#### AC4 - Not authorized user request

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**When** this consumer is not authorized

**Then** Simpl Open rejects the request and shows an error code 401

#### AC5 - missing user attributes in header of request

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**When** the gateway is not providing the user attributes of the caller in the header

**Then** Simpl Open rejects the request and shows an error code 400

#### AC6 - Propagate a Trustor error code 400

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**And** I have forwarded  the request to the Trustor Governance Authority

**When** in the request not user attributes are passed as header

**Then** the Trustor Governance Authority returns an error 400

**And** Simpl-Open forwards the error to the Consumer

#### AC7 - Propagate a Trustor error code 403

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**And** I have forwarded  the request to the Trustor Governance Authority

**When** the trustor does not consider me as an authorized user

**Then** the Trustor Governance Authority returns an error 403

**And** Simpl-Open forwards the error to the Consumer

#### AC8 - Propagate a Trustor error code 404

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**And** I have forwarded  the request to the Trustor Governance Authority

**When** no resource can be found on trustor side for the given resource id

**Then** the Trustor Governance Authority returns an error 404

**And** Simpl-Open forwards the error to the Consumer

#### AC9 - Propagate a Trustor error code 500

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**And** I have forwarded  the request to the Trustor Governance Authority

**When** on trustor side an internal error occur

**Then** the Trustor Governance Authority returns an error 500

**And** Simpl-Open forwards the error to the Consumer

#### AC10 - Propagate a Trustor error code 503

**Given** I, the Trusted Governance Authority, have received from a Consumer a request for the details of a resource description in a federated catalogue of a Trustor Governance Authority

**And** I have forwarded  the request to the Trustor Governance Authority

**When** on trustor side no user attribute mapping can be found

**Then** the Trustor Governance Authority returns an error 503

**And** Simpl-Open forwards the error to the Consumer

### Resource-detail flow

*\[image: image-2026-10-02-11-07-19-076.png\]*

### Technical description

The Trusted Governance Authority's local `catalogue-query-mapper-adapter` must implement the complete adapter-side flow between `xfsc-advsearch-be` and the Trustor Governance Authority.

When `xfsc-advsearch-be` sends a federated resource-detail request, the adapter, acting in the Trusted Governance Authority role, must:

- accept the resource identifier, Consumer identity attributes, and correlation information from `xfsc-advsearch-be`;
- resolve the relevant Trustor Governance Authority and forward the request to the Trustor's `catalogue-query-mapper-adapter` using the established mutual TLS authentication;
- correlate the Trustor response with the forwarded request;
- return the resource description {-}, or the defined error, to `xfsc-advsearch-be`; and
- preserve the resource identifier and response status needed by the Consumer-facing endpoint.

`xfsc-advsearch-be` must then provide the initiating Consumer with the resource description through the existing resource-detail response representation, {-}with the schema available as part of the federated response path{-}. This applies only to the federated branch; requests for resources in the own catalogue continue to use the existing direct catalogue path.

The API definition must cover both the `xfsc-advsearch-be`{-}to-Trusted-adapter request and response and the Trusted-adapter-to-Trustor-adapter request and response. It must define the successful resource-description{-}, not-found response, policy-denied response, authentication failure, timeout, and downstream error. Errors received from the Trustor Governance Authority must be translated consistently without exposing internal federation details or protected data.

### Technical design

The implementation of SIMPL-31153 must implement the API contracts defined in the API Definition section below for both the Trusted-side inbound request and the adapter-to-adapter forwarding and response flow.

- Add the Trusted-side inbound operation receiving federated resource-detail requests from `xfsc-advsearch-be` via /federated/catalogues/{catalogueId}/resourceDescriptions/{resourceDescriptionsId}
- Add the Trusted-side forwarding operation to the Trustor adapter, i.e. call /federated/resourceDescriptions/{resourceDescriptionsId} endpoint of the trustor GA identified by catalogueId
- extract userAttributes of consumer from header and pass them as query parameter to the trustor adapter.
- Return the adapter response to the existing `xfsc-advsearch-be` resource-detail endpoint.
- Preserve the existing Consumer-facing response format where possible.
- Keep the own-catalogue lookup path unchanged.
- Add end-to-end tests covering a successful federated lookup and propagated Trustor-side errors.

### References

- SIMPL-31150 - Trustor-side request and response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29219 - A Governance Authority receives the details of a resource description from a Trustor Governance Authority via API](../README.md) (Epic)

