# TCV Dynamic - BP 03A - Onboarding of a new data space Participant - Providers (data - application - infrastructure) & Consumers

##### <span class="inline-comment-marker" ref="ead27eca-0ee9-4b5e-9d74-dc5a68a95b29">TCV Dynamic - BP 03A</span> - Onboarding of a new data space Participant - Providers (data - application - infrastructure) & Consumers

<span style="color:#172b4d;">This perspective illustrates the interactions and the flows between all the technological components.</span>

###### <span style="color:#172b4d;">Applicant Registration and Onboarding Request Submission</span>

```mermaid
sequenceDiagram

    actor applicant as Applicant
    participant obui as Onboarding UI
    participant t1 as Tier 1 Gateway
    participant ob as Onboarding
    participant sap as Security Attributes Provider
    participant uar as Users & Roles
    participant idp as Identity Provider
    participant kc as Keycloak

    applicant ->> obui: create onboarding request
    activate obui

    obui ->> t1: create onboarding request
    t1 ->> ob: request
    ob ->> sap: fetch identity attributes
    sap -->> ob: identity attributes
    ob ->> ob: save onboarding request
    ob ->> uar: create user
    uar -> kc: create user with credentials
    kc -->> uar: user details
    uar -->> ob: user details

    ob -->> t1: onboarding request
    t1 --> obui: request

    obui -->> applicant: ok
    deactivate obui

    applicant ->> obui: login
    activate obui
    obui ->> kc: login using temporary credentials
    kc -->> obui: login status

    obui -->> applicant: ok
    deactivate obui

    applicant ->> obui: submit
    activate obui
    obui ->> t1: Submit Onboarding Request
    t1 ->> ob: Request
    ob -->> t1: Ok, submitted
    t1 --> obui: submitted
    obui -->> applicant: ok
    deactivate obui

    box Governance Authority
        participant obui
        participant t1
        participant ob
        participant sap
        participant uar
        participant idp
        participant kc
    end
```

###### Governance Authority Onboarding Review

```mermaid
sequenceDiagram

    actor gar as GA Representative
    participant idpui as Identity Provider UI
    participant t1 as Tier 1 Gateway
    participant ob as Onboarding
    participant sap as Security Attributes Provider
    participant uar as Users & Roles
    participant idp as Identity Provider
    participant kc as Keycloak

    gar ->> idpui: login
    activate idpui
    idpui ->> kc: login using temporary credentials
    kc -->> t1: login status
    t1 --> idpui: status
    idpui -->> gar: ok
    deactivate idpui
    gar ->> idpui: Approve/Reject
    activate idpui

    alt Reject
        idpui ->> t1: reject
        t1 ->> ob: reject
        ob -->> t1: Ok, rejection completed
        t1 --> idpui: completed
    end

    alt Request revision
        idpui ->> t1: request revision
        t1 ->> ob: revision
        ob -->> t1: Ok, revision requested
        t1 --> idpui: requested
    end
    alt Approve
        idpui ->> t1: Approve
        t1 ->> ob: Approve
        ob ->> idp: create participant
        idp -->> ob: participantId
        ob ->> sap: assign identity attributes
        sap -->> ob: attribute assigned
        ob -->> t1: Ok, approved
        t1 --> idpui: approved
    end
    idpui -->> gar: review completed
    deactivate idpui

    box Governance Authority
        participant idpui
        participant t1
        participant ob
        participant sap
        participant uar
        participant idp
        participant kc
    end
```

  

###### Applicant installs credentials

  

```mermaid
sequenceDiagram
    participant kcp as Keycloak
    participant uarp as Users & Roles
    participant hc as Hashicorp Vault
    participant authp as Authentication Provider
    participant t1p as Tier 1 Gateway
    participant pui as Participant Utility UI

    actor applicant as Applicant
    participant obui as Onboarding UI
    participant t1 as Tier 1 Gateway
    participant t2 as Tier 2 Gateway
    participant sap as Security Attributes Provider
    participant uar as Users & Roles
    participant idp as Identity Provider
    participant kc as Keycloak
    participant EJBCA as EJBCA

    applicant ->> pui: login
    activate pui
    pui ->> kcp: login using temporary credentials
    kcp -->> pui: login status

    pui -->> applicant: ok
    deactivate pui

    applicant ->> pui: generate keypair
    activate pui
    pui ->> t1p: generate keypair
    t1p ->> authp: generate keypair
    authp ->> authp: generate keypair
    authp ->> hc: store private key
    hc ->> authp: ok
    authp -->> t1p: ack keypair generated
    t1p -->> pui: ack keypair generated
    pui -->> applicant: ack keypair generated
    deactivate pui

    applicant ->> pui: generate CSR
    activate pui
    pui ->> t1p: generate CSR
    t1p ->> authp: generate CSR
    authp ->> authp: generate CSR
    authp -->> t1p: CSR
    t1p -->> pui: CSR
    pui -->> applicant: CSR
    deactivate pui

    applicant ->> obui: login
    activate obui
    obui ->> kc: login using temporary credentials
    kc -->> obui: login status

    obui -->> applicant: ok
    deactivate obui

    applicant ->> obui: upload CSR
    activate obui
    obui ->> t1: upload CSR
    t1 ->> idp: CSR
    idp ->> EJBCA: generateCredential
    EJBCA -->> idp: credential
    idp -->> t1: credential
    t1 --> obui: credential
    obui --> applicant: credential
    deactivate obui

    applicant ->> pui: upload credential
    activate pui
    pui ->> t1p: upload credential
    t1p ->> authp: upload credential
    authp ->> hc: store credential
    hc -->> authp: ok, credential stored
    authp -->> t1p: ok, credential stored
    t1p -->> pui: ok, credential stored
    pui -->> applicant: ok, credential stored
    deactivate pui

    authp -->> uarp: credential installed (EVENT)
    activate uarp
    uarp -> kcp: get Tier 1 public key
    kcp -->> uarp: Tier 1 public key
    uarp ->> t2: upload Tier 1 public key
    t2 ->> idp: upload Tier 1 public key
    idp --> t2: ok, public key stored
    t2 --> uarp: ok, public key stored
    deactivate uarp

    box Governance Authority
        participant obui
        participant t1
        participant t2
        participant sap
        participant uar
        participant idp
        participant kc
        participant EJBCA
    end

    box Participant
        participant t1p
        participant pui
        participant hc
        participant authp
        participant uarp
        participant kcp
    end
```
