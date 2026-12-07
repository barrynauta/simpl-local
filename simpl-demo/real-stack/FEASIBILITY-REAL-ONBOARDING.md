# Feasibility: the real Simpl-Open R4.1 Onboarding for act 1 (option 1)

Read-only study, 7 Dec 2026. Nothing was started, pulled or changed. Registry checks were HTTP manifest HEAD-style GETs on code.europa.eu:4567 (anonymous token), no image bytes.
Paths below are relative to `/Users/barrynauta/src/gitlab` unless stated. Git refs are tags in the local clones (read with `git show <tag>:<file>`).

## 1. Verdict

GO with conditions. The real Onboarding flow (applicant registers, request, document, notary approves, participant id and identity attributes) can run in Docker without
EJBCA, OpenBao, Kafka-for-onboarding or mail, but not without the Tier 1 gateway, two Keycloak realms, Users and Roles, the Security Attributes Provider and the Identity Provider.
The notary login in the real authority realm needs the Simpl Keycloak plugin, which needs the Authentication Provider, which needs OpenBao: we should patch that realm copy instead (a stated deviation).
Condition: accept a patched notary login, hand-seeding of an onboarding template and identity attributes, and a hostname/issuer fix that the stack already solved once with the router trick.

## 2. Pins and component set

R4.1 means Governance Authority agent chart `v4.1.3` (cross-cutting/agents/governance-authority-agent-chart, CHANGELOG.md:9-14, 26 Nov 2026), which pins `authority-iaa-chart` 1.9.25
(`git show v4.1.3:charts/values.yaml` line 28; v4.1.0 pinned 1.9.15, so the R4.1 tag moved). The component pins come from `authority-iaa-chart` tag v1.9.25, `charts/values.yaml`:

| Component | Image path under `code.europa.eu:4567/simpl/simpl-open/` | Tag | Public pull (registry checked) | values.yaml |
|---|---|---|---|---|
| Onboarding backend | governance/participant-management/onboarding/onboarding/onboarding-be | 3.0.4 | yes, HTTP 200 | :161-173 |
| Onboarding UI (applicant) | governance/participant-management/onboarding/onboarding/onboarding-fe | 3.0.5 | yes | :139-149 |
| Identity Provider backend | security/access-control-and-trust/identity-provider-federation/identity-provider/identity-provider-be | 3.0.5 | yes | :188-201 |
| Identity Provider UI (this is the NOTARY UI) | .../identity-provider/identity-provider-fe | 3.0.8 | yes | :128-138 |
| Security Attributes Provider backend | security/access-control-and-trust/security-attribute-provider-federation/security-attributes-provider/security-attributes-provider-be | 3.0.5 | yes | :80-92 |
| SAP UI (needed to create identity attributes) | .../security-attributes-provider/security-attribute-provider-fe | 3.0.2 | yes | :150-160 |
| Users and Roles backend | governance/participant-management/user-roles/user-roles/users-roles-be | 3.0.4 | yes | :93-105 |
| Tier 1 gateway | security/access-control-and-trust/supporting-security-services/gateway/tier-1-gateway | 3.0.5 | yes | :67-79 |
| Keycloak plugin (a jar, not an image) | Maven package, project 2214, keycloak-authenticator 2.9.2 | 2.9.2 | yes, HTTP 200 | :44-48 |
| Keycloak | keycloak/keycloak (chart sets tag 26.4, application.yaml:75-77) | 26.4 | Docker Hub; locally only 26.8.x, 26.7.x exist | :28-43 |
| Redis | bitnami chart 19.6.0 | any redis 7 | Docker Hub | :215-224 |
| Authentication Provider backend (optional, see below) | .../authentication-provider-federation/authentication-provider/authentication-provider-be | 3.0.7 | yes | :202-214 |
| EJBCA (optional, see below) | keyfactor ejbca-community-helm 1.0.7 | | Docker Hub | :53-66 |

Tag note: the onboarding-be clone has newer tags (v3.2.2, v3.3.0-rc) than R4.1. Use the pins above, not the clone HEAD. The Maven jar is a plain HTTPS download (init container, charts/templates/application.yaml:151-175).
Tier 2 gateway, tier2-proxy, FE for Users and Roles and for the Authentication Provider are not needed.

### Hard dependencies and what can be switched off

| Dependency | Needed for act 1? | Evidence |
|---|---|---|
| Postgres | yes, one database per service (onboarding, identityprovider, securityattributesprovider, usersroles, keycloak). Liquibase `ddl-auto: validate` | onboarding-be application.yml (v3.0.4):1-10; IdP application.yml (v3.0.5):4-7 |
| Redis | yes for IdP and SAP (spring data redis, host from env, default user, empty password) | IdP application.yml:22-27; SAP application.yml:5-9; chart app-values/SAP/values.yaml (`username: default`, `password: ""`) |
| Keycloak with two realms | yes. `onboarding` realm (applicants, registration allowed, plain browser flow) and `authority` realm (notary and operators) | charts/data/keycloak/onboarding.json (registrationAllowed true, browserFlow `browser`), authority.json (browserFlow `Custom browser`) |
| Simpl Keycloak plugin 2.9.2 | only in the authority realm (flows `Custom direct grant` and `Custom forms` both run `attribute-authenticator` REQUIRED). The onboarding realm does not use it | authority.json flows; keycloak-extension v2.9.2 AttributeAuthenticator.java:31-42 |
| Users and Roles | yes. Onboarding calls it, and the plugin reads user roles from it. Roles end up in the claim `client-roles` via a session note (`dsRoles` scope) | onboarding-be ClientConfig.java:26-44 (v3.0.4); gateway application.yml `authorities-claim-name: client-roles` (v3.0.5, jwt-configuration) |
| Security Attributes Provider | yes. Approval assigns identity attributes through it | onboarding-be AbstractApproveHandler.java:52-60 |
| Identity Provider | yes. Approval creates the participant there (this is the participant id) | AbstractApproveHandler.java:43-62, ParticipantAdapterImpl.java:22-26; IdP ParticipantServiceImpl.java:62-78 |
| Tier 1 gateway | yes in practice. JWT validation for both realms, RBAC, Keycloak behind `/auth`, the FEs call it. Backends only decode the bearer token and "handled by Tier 1 Gateway" comments cover the authorisation | gateway application-authority.yml (routes `/auth/**`, `/onboardingManagementApi/**`, `/onboardingApplicantApi/**`, `/identityManagementApi/**`, `/sapApi/**`, `/userApi/**`); IdP ParticipantControllerTier1V2.java (javadoc ACs) |
| Kafka | users-roles: kafka starter and `spring.kafka` with SASL_PLAINTEXT in config/kafka.yml:1-12 (v3.0.4). Onboarding no longer uses Kafka (guide: "starting from 2.14.x"). Reuse Redpanda; needs `security.protocol=PLAINTEXT` override. Boot without a broker is unverified for users-roles (Barry's older audit saw onboarding boot without Kafka: installation-guide-audit-bugs.md:699) |
| Mail (Apprise) | optional. `enabled` false: service starts, every notification skipped with an error log | onboarding-be documents/deployment-guide/README.md (Email Notifications); application.yml:144-148 |
| eIDAS | optional, default off (`eidas.enabled` false; chart `eidas.enabled: false`) | PROPERTIES.md; authority-iaa-chart values.yaml `eidas: enabled: false` |
| Document validation | built-in mock by document name: ValidDoc.pdf passes, ErrorDoc.pdf, TimeoutDoc.pdf, InvalidDoc.pdf fail. Upload a file named ValidDoc.pdf in the video | onboarding-be application.yml:101-125 |
| EJBCA | NOT needed for participant creation (it only saves an entity). Needed to boot IdP only as a keystore/truststore file pair (dummy files; the jar even ships `SuperAdmin.p12.local` for the local profile) and `ejbca.url`. Needed later for credential issuance, which act 1 does not do | IdP ParticipantServiceImpl.java:62-78 (no EJBCA call); application.yml:8-21; application-local.yml:8-18,37-38 |
| OpenBao | not needed if the Authentication Provider is left out (it uses Vault AppRole for keypairs, config/vault.yml) | authentication-provider-be v3.0.7 config/vault.yml |
| Authentication Provider | not needed for the approval path (onboarding, IdP create, SAP assign do not call it on this path; unverified for SAP assign). Needed by the Keycloak plugin at authority login (see risk R1) | keycloak-extension UserSessionServiceImpl.java:66-94 |
| Authority initialisation (keypair, CSR, credential, 6 HTTP steps) | not needed for approval. Only for the authority's own credential | authority-iaa-chart documents/user-manual/README.md:65-250 |

Minimum set (option A, recommended): postgres, redis, keycloak 26.4 + plugin (only to keep the realm's `Custom ...` flows loadable) or the patched realm, users-roles-be, security-attributes-provider-be,
identity-provider-be, onboarding-be, tier1-gateway, onboarding-fe, identity-provider-fe, security-attribute-provider-fe, Redpanda (reuse the one in simpl-real).
Option B (full fidelity login): add authentication-provider-be, OpenBao (dev mode) and EJBCA, then run the authority initialisation. About 8 to 12 more hours and risky; not recommended for the video.

## 3. The link to the rest

### Glue (`real-stack/glue/registry.py`)

Today (registry.py:1-12, 42-70): source 1 is `GET /v1/onboardingRequests/{participantId}` on the factory Onboarding as notary1 (APPROVED check, attributes from `identityAttributes`),
source 2 is the Off-boarding Identity Provider stub's participant status (ACTIVE gate).

Real replacements, all Tier 1 v2 APIs from the pinned openapi files:
- Identity attributes: `GET {sap}/tier1/v2/participants/{participantId}/identityAttributes` (securityattributesprovider-tier1-v2.yaml:719-760, operationId getParticipantIdentityAttributes).
  Returns a list of `IdentityAttribute` with `code`, `name`, `assignableToRoles`, `enabled`, `public`, `federable`. Close to what the glue already builds (`id`, `code`, `name`, ...). An empty list means "not approved or none assigned".
- Participant id and organisation: `GET {idp}/tier1/v2/participants/{participantId}` (identityprovider-tier1-v2.yaml:437). The id is the real participant id returned at approval
  (`OnboardingRequest.participantId`, onboarding-v1.yaml:1564 etc.).
- Auth: no gateway in the path is simplest. IdP and SAP controllers treat a call without Authorization as "not authenticated" and proceed for the participant lookup
  (IdP ParticipantServiceImpl.java:48-49 message). Unverified for SAP and for the exact tier1/v2 routes. Fallback: call through the gateway with a notary token
  (`/sapApi/tier1/v2/...`, `/identityManagementApi/tier1/v2/...`, application-authority.yml routes) using the glue's existing token helper (registry.py:notary_token), pointed at the `authority` realm.
- The `APPROVED` check goes away; "attributes non-empty" is its equivalent, because the approve handler creates the participant and assigns the attributes in one step (AbstractApproveHandler.java:24-33).
  Optional extra check: `GET /onboardingManagementApi/v1/onboardingRequests/{id}` status, same shape as today.

### Participant status and the Off-boarding build

The real Identity Provider has NO participant status (ACTIVE, OFFBOARDING, OFFBOARDED). Its model has id, type, organisation, csr, key, e-mail, credential, isAuthority, timestamps
(IdP models/Participant.java:20-36); status exists only on credentials (VALID, SUSPENDED, REVOKED; openapi examples). So the Off-boarding build's Identity Provider stub (WireMock scenario) stays as the status source,
exactly as PHASE3-LOG.md design choice 4 does. The glue keeps `GET {OFFBOARDING_IDP}/participants/{id}`. No change to the Off-boarding stubs is needed beyond the glue programming them for the new real participant ids,
which it already does (PHASE3-LOG.md:19-24). Say in the video: "status comes from the Off-boarding build's stand-in, because R4.1 has no such field".
The Onboarding "users neighbours" stub of the Off-boarding build keeps answering from WireMock; real Users and Roles could be queried instead but is not needed.

## 4. Risks and unknowns

R1 Notary login in the authority realm (highest). `authority.json` runs `attribute-authenticator` in both custom flows. The plugin reads roles from Users and Roles, then identity attributes from the
Authentication Provider (UserSessionServiceImpl.java:53-79); if that fails the login fails with GENERIC_AUTHENTICATION_ERROR (AttributeAuthenticator.java:33-42). The Authentication Provider needs OpenBao
(config/vault.yml) and Kafka, and presumably an initialised authority credential. Mitigation: patched copy of authority.json with the plain `browser` flow plus a realm-role to `client-roles` mapper
(the realm already has role mappers for client `cli`). That is our edit of a Simpl file and must be stated. Roles set per test user (m.m, e.j, notary users) exist in authority.json.
R2 Hostname and issuer. The gateway builds `issuer-uri` and `jwk-set-uri` from its own `gateway.url` (application.yml jwt-configuration, v3.0.5), the browser reaches it as localhost, containers cannot.
The stack met the same problem and solved it with `network_mode: service:router` (README.md "Router" section) and the factory build used `KC_HOSTNAME` plus a Host header in the glue (registry.py:notary_token). Likely solvable, effort uncertain.
R3 Seeding. Before any applicant can submit, a tier 2 manager must create an onboarding procedure template per participant type (ONBOARD.md:8-10) with identity attributes and document templates,
and identity attributes must exist in SAP (`/identityAttributes/import` via the `cli` client route, application-authority.yml cli-* routes). We need a seed script (HTTP calls with a `cli` client token). Request and response shapes are in the pinned openapi, not yet exercised.
R4 Users and Roles needs Kafka config with SASL_PLAINTEXT by default (config/kafka.yml:1-12); we must override to PLAINTEXT for Redpanda. Whether it blocks boot without a reachable broker is unverified.
R5 Token handling in the backends. Onboarding decodes the bearer JWT into `TierOneAuthInfo` and checks roles (OnboardingRequestServiceImpl.java:321, 423, 471, 525). Whether the backend verifies the signature is unverified
(the library source is in the obsolete `development/` tree, not read). If it does not verify, direct calls without the gateway are possible but not wanted; keep the gateway.
R6 Keycloak version: the chart uses 26.4 and the plugin says "Compatible with Keycloak 26.4" (keycloak-extension README). Local images are 26.7/26.8, so a 475 MB pull of 26.4 is needed after the recording. Using 26.8 with the plugin is untested.
R7 EJBCA keystore bundle. IdP wants `spring.ssl.bundle.jks.ejbca` keystore and truststore files at boot (application.yml:8-21). We must mount dummy PKCS12/JKS files or reuse the jars' `local` profile files (application-local.yml:8-18). Boot with an unreachable `ejbca.url` is unverified.
R8 Approval side effects. Onboarding creates and deletes Keycloak users through a service account (`onboarding-sa`, KeycloakConfig.java:21-23; onboarding.json client `onboarding-sa`), so its client secret and realm rights must match; the realm import has it, the secret does not travel (chart reads it from OpenBao: _initialization-keycloak.sh). We set it in the realm copy.
R9 Image sizes and pull time: the Java images are 300 to 350 MB each, FE images small. About 2 GB of new layers. Pull after the video.
R10 Known quality issues in these builds (Barry's audits, installation-guide-audit-bugs.md:689-709) concern docs and local profile, not R4.1 behaviour; no blocking bug is known for the approval path, but none was tested.
R11 The notary UI is the Identity Provider UI (ONBOARD.md:25-26), not the Onboarding UI. Two UIs, two logins, a different look from the factory build. Good for realism, more steps to rehearse.
R12 Step "participant gets an id": in R4.1 the id appears on the approved request and in the IdP participant list, but no credential or certificate exists until the participant installs one (ONBOARD.md:31-44). Do not claim a certificate in the video.

## 5. Estimate and footprint

Hours, with stop points in the style of the earlier phases:

| Phase | Work | Hours | Stop point |
|---|---|---|---|
| A | Compose project `simpl-ob`: postgres (5 databases), redis, Keycloak 26.4 with patched realms and plugin jar, users-roles, SAP, IdP, onboarding-be. Boot all, read health, walk the approval with curl and hand-minted tokens, find which env names the charts really set (templates/configmap.yaml, spring-configmap.yaml per repo) | 6 to 8 | Stop if a backend cannot boot without EJBCA or Kafka; then option 1 is NO-GO and we keep the factory build |
| B | Tier 1 gateway with a local routes file, three FEs with env.js (API_URL, KEYCLOAK_URL, REALM, CLIENT_ID), issuer and hostname fix, browser login for applicant and notary, template and attribute seed script | 6 to 8 | Stop if the gateway issuer problem needs more than 3 hours; fall back to curl-only for the notary and keep the UI only for the applicant |
| C | Glue switch to SAP and IdP, status from the Off-boarding stub, story script and smoke checks updated, a clean-start variant, rerun the 56 checks | 4 to 5 | Rehearsed story passes twice from a clean start |
| D (optional) | Authentication Provider, OpenBao dev, EJBCA, authority initialisation, unpatched notary login | 8 to 12 | Do only if Barry wants the unpatched login in the video |

Total A to C: 16 to 21 hours (about 2.5 working days). This is on top of the phase 4 estimate. The first stop point after about 6 hours tells us whether to continue.

Memory (docker stats style, estimate from the chart requests/limits, unverified in practice). Chart limits: Keycloak 1 to 2 GB, Spring services 1 GB (values.yaml:67-214). With `-Xmx256m` as in this stack:

| Item | GiB |
|---|---|
| Keycloak (start-dev) | 0.9 |
| onboarding-be, IdP, SAP, users-roles | 4 x 0.5 = 2.0 |
| tier1-gateway (reactive) | 0.5 |
| Postgres, Redis, three nginx FEs | 0.4 |
| Total option A | about 3.8 |
| Minus the factory Onboarding stack that it replaces | -0.9 |
| Net change | about +2.9, total about 10.5 GiB (from 7.6) |
| Option D adds Authentication Provider, OpenBao, EJBCA | about +2.5, total about 13 GiB |

The Docker engine has 42 GB (docker info), so memory is not the blocker; CPU contention during the recording is more likely. Bring the stack up before the video, not during.

## 6. What it would show in the video that is better than today

- The participant id comes from the real Identity Provider (a UUID created by the real approval), not from a factory stub. The glue chain is now real from the first click to the EDC token.
- The notary approves in the real Simpl notary UI (Identity Provider FE) and the applicant uses the real Onboarding UI. Viewers who know Simpl see their own screens.
- Identity attributes are assigned by the real Security Attributes Provider and read back from it; the "attributes bite in the EDC" moment (gated offering) is then end to end real except the Tier 2 mTLS step.
- It removes one line from the "what is simulated" table (the factory Onboarding build and its Identity Provider and SAP stubs for onboarding) and adds a plain statement: R4.1 has no participant status, which is a finding for the off-boarding design (the status gate lives only in our Off-boarding stand-in).
- Honest limits stay visible: no credential or certificate (EJBCA off), patched notary login, mail off, Tier 2 mTLS and DCP absent (EDC 1.1.3).
- Cost for the video: more moving parts, two more UI logins, a longer clean start (Keycloak plus five Spring boots, estimate 3 to 4 minutes more than today).

## Unverified list

SAP and IdP direct calls without Authorization; users-roles boot without Kafka; IdP boot with an unreachable EJBCA url and dummy keystores; backend JWT signature checking; Keycloak 26.4 vs 26.8 with the plugin;
whether approval touches the Authentication Provider through SAP; exact env var names per chart (not read: each repo's `charts/templates/spring-configmap.yaml`); template and attribute seeding payloads; nothing was run.
