# DOME Marketplace Bridge: Common Data Model

Status: approved 22 Dec 2026; validation/approvals.json holds the approved version. Approver: architect. Conceptual model of the business entities of the API definitions in [openapi](openapi) (rule API-01). It is taken from their schemas only. Technical identifiers, versions and audit fields are left out.

Traces to: DOME-R01 to DOME-R27, I1 to I7

```mermaid
classDiagram
  class DomeEnvironment {
    <<external>>
    name
    baseUrl
    tokenUrl
  }
  class DiscoveryConfiguration {
    searchSchemaVersion
    quickSearchAttributes
  }
  class Onboarding {
    state: REQUESTED, CLARIFICATION_REQUESTED, WITHDRAWN, APPROVED, REJECTED, CONNECTED, DEACTIVATING, DEACTIVATED
    domeReference
    secretRemovalRequired
  }
  class PublicationConnection {
    credentialSecretName
    publicationSchemaVersion
  }
  class OnboardingProfile {
    displayName
    description
    contactEmail
    website
  }
  class ProfileChange {
    state: PENDING, CONFIRMED, REFUSED
    note
  }
  class OnboardingDecision {
    decision: APPROVED, REJECTED, CLARIFICATION_REQUESTED
    note
  }
  class OnboardingCorrection {
    message
    documentRefs
    preparedAt
  }
  class OnboardingWithdrawal {
    preparedAt
  }
  class AiService {
    <<external>>
    aiServiceVersion
    description
  }
  class Offering {
    state: PUBLISHING, PUBLISHED, ALIGNING, FAILED, WITHDRAWING, WITHDRAWN
    href
    failureReason
  }
  class DomeOffering {
    <<external>>
    origin: DOME
    name
    description
    href
    providerContacts
    properties
  }
  class DomeSchema {
    <<external>>
    type: DOME_SEARCH, DOME_PUBLICATION
    version
    fields: name, type
  }
  DiscoveryConfiguration "0..1" --> "1" DomeEnvironment : searches
  DiscoveryConfiguration "0..1" --> "1" DomeSchema : uses
  Onboarding "0..1" --> "1" DomeEnvironment : joins
  Onboarding "1" --> "1" OnboardingProfile : presents
  Onboarding "1" --> "0..1" ProfileChange : has
  Onboarding "1" --> "0..*" OnboardingDecision : receives
  Onboarding "1" --> "0..*" OnboardingCorrection : is clarified by
  Onboarding "1" --> "0..1" OnboardingWithdrawal : is ended by
  Onboarding "1" --> "0..1" PublicationConnection : publishes through
  Onboarding "1" --> "0..*" Offering : allows
  AiService "1" --> "0..1" Offering : is published as
  Offering "0..1" --> "0..1" DomeOffering : appears in DOME as
  DomeEnvironment "1" --> "0..*" DomeOffering : holds
```

PublicationConnection is a value object owned by Onboarding. The classes marked external are owned outside the Bridge, which never stores them: AiService (GA AI services), DomeOffering (DOME), DomeSchema (Schema Manager) and DomeEnvironment (deployment values). The Bridge owns the other classes (A21).
