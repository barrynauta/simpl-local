<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / SA09 - Data Provider manages consent assertions
</div>

# SA09 - Data Provider manages consent assertions

> **Requirements:** [SA09 requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/sa09-data-provider-manages-consent-assertions](https://simpl-programme.ec.europa.eu/book-page/sa09-data-provider-manages-consent-assertions)

## Overview

This supporting activity describes the set of operations available to a _Data Provider_ within Simpl-Open to create, manage, and revoke consent assertions linked to their data resources. A consent assertion is the technical entity that represents the current validity of the consent given by Data Subjects for the processing of their personal data in relation to a specific dataset. Its status directly drives access control decisions within the data space, ensuring that resource consumption aligns with the current consent status as represented within Simpl-Open.

Consent assertions can be of two types:

- **RESOURCE assertions**, which govern access for all _Consumers_ linked to a resource description.
- **CONTRACT assertions**, which are instantiated automatically during contract negotiation and linked to a specific contract.

Consent assertions do not follow an internal hierarchy. RESOURCE and CONTRACT assertions are siblings that operate independently. Their scope is determined by the entity they are linked to: a RESOURCE assertion applies to all _Consumers_ of a resource description, while a CONTRACT assertion applies exclusively to the _Consumer_ bound by a specific contract. A _Data Provider_ can therefore restrict access for a single _Consumer_ by withdrawing their CONTRACT assertion, without affecting any other _Consumer_. Both assertion types can coexist on the same resource description: the RESOURCE assertion is linked directly to the resource description, while the CONTRACT assertion is created during contract negotiation and bound to both the resource description and a specific contract.

The management of consent assertions is performed by an _End-User_ of Simpl-Open, either through the platform UI or via protected APIs that allow integration with an organisation's external consent platform. Any change to the status of a consent assertion is audited by Simpl-Open and must include a reason.

When a Data Subject withdraws their consent and the dataset is impacted, the Data Controller is responsible for reflecting this change within Simpl-Open by updating the status of the relevant consent assertion accordingly.

Consent withdrawal is not a permanent action. A withdrawn assertion can be reactivated if the consent basis is restored. Simpl-Open is responsible for notifying all affected _Consumers_ whenever the status of a consent assertion changes:

- **Withdrawal:** _Consumers_ are informed that the dataset is no longer available for consumption. The withdrawal can also be temporary, lasting for the time required for the provider to clean up the dataset and make it available again after removing data subject information. In this case, the withdrawal operation is notified to the _Consumer_, also indicating that the resource may become available in a new version in the future.
- **Reactivation:** _Consumers_ are informed that the consent basis has been restored by the Data Controller and that a new compliant version of the dataset is available for ingestion according to the contractual obligations established during contract negotiation.

### Relationship with other business processes

This supporting activity provides no standalone value. It provides some of the steps required for the consent assertions to be used within the business process related to managing resource descriptions and checking assertion statuses during contract establishment and consumption. Specifically:

- [BP05B - Provider manages resource descriptions](../bp05b-provider-manages-resource-descriptions/business-process.md) - during creation, the resource description can be linked to an existing resource consent assertion. The BP will also describe the presence of consent policies that will outline the need to create a contract consent assertion during contract establishment. The supporting activity step that outlines consent assertion creation will be referenced in this business process.
- [BP07 - Consumer and Provider establish a usage contract](../bp07-establish-usage-contract/business-process.md) - if a dedicated consent policy is linked to the resource description during creation, a contract consent assertion is created and linked to the contract during contract establishment. The supporting activity step outlining consent assertion creation will be referenced in this BP. Additionally, when a resource consent assertion is revoked, contract establishment cannot take place for the related resource consent assertion.
- [BP09A - Consumer consumes a data resource from a Provider](../bp09a-consume-data-resource/business-process.md) - consent assertion statuses are checked before allowing consumption to consumers.

![SA09 figure 1](media/sa09-figure-1.jpg)
*SA09 figure 1 - high level, manage consent assertions*

## Actors

- _Participant_ representatives with the role required to manage the assertions.

## Assumptions

- Simpl-Open does not manage or own data; the Data Controller role is fulfilled entirely by the participant's own organisation.

## Prerequisites

- **Data Provider onboarded** - the _Data Provider_ must be successfully onboarded ([BP03A](../bp03a-onboarding-participant-providers/business-process.md)).

![SA09 figure 2](media/sa09-figure-2.jpg)
*SA09 figure 2 - detailed level, manage consent assertions*

## Process steps

### Trigger - consent assertion configuration

The _Data Provider_ user initiates the consent assertion management activity for which the consent configuration action is required.

### SA09.01 Create resource consent assertion

> **Source text truncated.** The published step begins mid-sentence: "T, governing dataset consumption exclusively for the Consumer involved in a specific contract." The opening of the step, which introduced the RESOURCE and CONTRACT assertion types, is missing from the source page. Only the surviving text is reproduced below.

In both cases, the assertion is set to ACTIVE status upon creation and its status is considered during policy enforcement and contract validation when determining access for _Consumers_. The RESOURCE assertion is linked directly to a Resource Description, while the CONTRACT assertion is instantiated during contract negotiation when the resource description is configured to require a per-contract consent assertion.

### SA09.02 Withdraw consent assertion

> **Source text truncated.** The published step reads "The *Data Provide*  a consent assertion by changing its status to WITHDRAWN." with the actor name cut short and the verb missing.

The _Data Provider_ withdraws a consent assertion by changing its status to WITHDRAWN.

### SA09.03 Reactivate consent assertion

The _Data Provider_, or an authorised external application, restores a previously withdrawn consent assertion to ACTIVE status, providing a reason for the reactivation, triggering the notification of all _Consumers_ bound to the assertion that the dataset is once again available for consumption.

### SA09.04 Notify consent assertion status change

The _Data Provider_ notifies all _Consumers_ bound to the consent assertion whenever its status changes, informing them that the dataset is no longer available for consumption in the event of a withdrawal, or that a new compliant version is available for ingestion in the event of a reactivation.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 9.1 | Data Provider manages consent assertion status changes. | SIMPL-26083 | [91-…](https://simpl-programme.ec.europa.eu/book-page/91-data-provider-manages-consent-assertion-status-changes) |
| 9.2 | Data Provider manages consent assertions for shared data resources. | SIMPL-27082 | [92-…](https://simpl-programme.ec.europa.eu/book-page/92-data-provider-manages-consent-assertions-shared-data-resources) |

> **Note on numbering:** the source site uses bare `9.x` IDs (and `9x-…` slugs) for these HLRs, not `SA09.x`.

> **Status at time of capture (8 September 2026):** both SA09 high-level requirements and all four detailed requirements carry status *Proposed* on the source site (Jira SIMPL-26083, SIMPL-27082, SIMPL-27154 to SIMPL-27156, SIMPL-27195).

### Detailed requirements

- [9.1 - Data Provider manages consent assertion status changes](sa91-data-provider-manages-consent-assertion-status-changes.md)
- [9.2 - Data Provider manages consent assertions for shared data resources](sa92-data-provider-manages-consent-assertions-shared-data-resources.md)

## Outcomes

- **Consent assertion configured** - the source page lists this outcome with no description text.
- **Consent assertion withdrawn** - the consent assertion has been successfully withdrawn.
- **Consent assertion reactivated** - the consent assertion has been successfully reactivated after a previous withdrawal.

## Source defects observed at capture (8 September 2026)

Recorded so this mirror can be reconciled when the source page is corrected.

1. **Step SA09.01 is truncated**, beginning mid-sentence at "T,". The definition of the two assertion types is lost from the step text (it survives in the Overview section).
2. **Step SA09.02 is truncated**, reading "The *Data Provide*  a consent assertion by changing its status to WITHDRAWN."
3. **The "Consent assertion configured" outcome has no body text.**
4. **The requirement text says "Simpl" rather than "Simpl-Open"** throughout 9.1, 9.2 and their detailed requirements, unlike every other supporting activity.

> **Note:** SA09 was added to the [supporting activities overview page](https://simpl-programme.ec.europa.eu/documentation/requirements/supporting-activities-overview) during the afternoon of 8 September 2026. It was absent from that page earlier the same day, so any inventory taken from it before then is short by one supporting activity.
