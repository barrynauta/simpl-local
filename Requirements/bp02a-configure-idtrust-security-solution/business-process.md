<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP02 - Configuration of data space Governance Authority](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp02-configuration-governance-authority?ref_type=heads) / BP02A - Configure ID/Trust security solution
</div>

# BP02A - Configure ID/Trust security solution

> **Requirements:** [BP02A requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/bp02a-configure-idtrust-security-solution](https://simpl-programme.ec.europa.eu/book-page/bp02a-configure-idtrust-security-solution)

## Overview

This configuration process addresses identification and trust setup within the Governance Authority. It outlines tasks required to configure the Governance Authority agent for secure participant communication. The process covers initial configuration and management of identity attributes securing ABAC communication, definition and management of onboarding procedure templates with validation rules, and customisation of technical aspects of secure participant communication.

![BP02A figure 1](media/bp02a-figure-1.png)
*BP02A figure 1*

![BP02A figure 2](media/bp02a-figure-2.png)
*BP02A figure 2*

## Actors

- _Governance Authority_

## Assumptions

- The _Governance Authority_ has installed the Simpl-Open agent and default identity attributes.

## Prerequisites

- **Governance Authority configured and ready for operations:** Installation of Simpl-Open agent and default identity attributes completed (Parent Business Process 2).
- **End-User authenticated & authorised:** _Governance Authority_ Representative possesses authentication, appropriate role, and permissions per Business Process 03B.

## Process steps

### Trigger ID/Trust configuration

The _Governance Authority_ initiates configuration of the identity and trust solution in the _Governance Authority_ agent.

### BP02A.01 Configure data space identity attributes

The _Governance Authority_ representative configures new custom identity attributes, supplementing built-in/predefined attributes.

### BP02A.02 Configure onboarding procedure templates

The _Governance Authority_ representative establishes onboarding procedure templates for each _Participant_ type, including documents, expiration timeframes, and validation rules.

### BP02A.03 Configure the data space security settings

The _Governance Authority_ representative configures data space security settings (e.g. encryption methods, token expiration policies).

## Outcomes

- **Onboarding procedure templates configured:** _Governance Authority_ setup complete; ready to onboard new _Participants_.
- **Data space security settings configured:** _Participants_ can communicate securely.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 2A.1 | Configure Onboarding Procedure Templates. | SIMPL-10171 | [2a1-...](https://simpl-programme.ec.europa.eu/book-page/2a1-configure-onboarding-procedure-templates-0) |
| 2A.2 | Configure Dataspace Identity Attributes. | SIMPL-10192 | [2a2-...](https://simpl-programme.ec.europa.eu/book-page/2a2-configure-dataspace-identity-attributes-0) |

> **Status at time of capture (10 September 2026):** every high-level requirement listed here carries status *Proposed* on the source site.

### Requirement descriptions

**2A.1 - Configure Onboarding Procedure Templates** (SIMPL-10171)

Simpl shall provide UI and APIs that support the creation and management of onboarding procedure templates to define the information a dataspace participant must provide for onboarding. Each template can also be enriched with validation rules to facilitate the review of participant onboarding requests.

Detailed requirements:

- 2A.1.1 - Define the onboarding process documentation
- 2A.1.2 - Define identity attributes for an Onboarding Procedure Template
- 2A.1.3 - Configure a ruleset for the automatic validation of onboarding request documents

**2A.2 - Configure Dataspace Identity Attributes** (SIMPL-10192)

Simpl-Open shall allow the Governance Authority to configure the identity attributes of the data space.

Detailed requirements:

- 2A.2.1 - Defining preconfigured attributes
- 2A.2.2 - Tier 2 identity attributes configuration

## Source defects observed at capture (10 September 2026)

Recorded so this mirror can be reconciled when the source pages are corrected.

1. **Both requirement slugs carry a `-0` suffix** (`2a1-configure-onboarding-procedure-templates-0`, `2a2-configure-dataspace-identity-attributes-0`), which in this CMS indicates a second node created with a title that already existed. There may be orphaned duplicates of these two requirement pages.
2. **The description of 2A.1 says "Simpl" rather than "Simpl-Open"**, unlike its sibling 2A.2 and the rest of BP02.
