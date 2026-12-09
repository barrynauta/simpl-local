# Phase 2 log: CA name constraint, all authority UIs behind the proxy, mail

Date 8 December 2026. Effort: about 2 hours of work (plan estimate 6 hours, range 4 to 9). The stack was never reset: everything was added to the running `simpl-full` project.
Result: `smoke-phase2.sh` prints ALL CHECKS PASSED (36 checks, of which 16 are Playwright browser steps). Final rerun: `smoke-phase0.sh` 18 of 18, `smoke-phase1.sh` 25 of 25, `smoke-phase2.sh` 36 of 36.

## Task 1: the local CA is name constrained

`certgen/gen.sh` now creates the CA with `-addext "nameConstraints=critical,permitted;DNS:simpl.test,permitted;DNS:.simpl.test,permitted;email:simpl.test,excluded;IP:0.0.0.0/0.0.0.0,excluded;IP:::/0"` (RFC 5280 4.2.1.10). Result on the regenerated CA:

    $ openssl x509 -in certs/ca.crt -noout -ext nameConstraints
    X509v3 Name Constraints: critical
        Permitted:
          DNS:simpl.test
          DNS:.simpl.test
          email:simpl.test
        Excluded:
          IP:0.0.0.0/0.0.0.0
          IP:0:0:0:0:0:0:0:0/0:0:0:0:0:0:0:0

Why both DNS forms: openssl and Chrome read `simpl.test` as the host and its subdomains, but the plan asked for both, and `.simpl.test` is the subdomains-only form, so both are listed. Mail addresses at `simpl.test` are permitted because a mail type left unconstrained would let the CA vouch for any e-mail address (S/MIME). All IP addresses are excluded.

What the server certificate needed. The old certificate carried `DNS:localhost` and `IP:127.0.0.1` besides the 19 `simpl.test` names. Nothing needs them: every host side call uses `curl --resolve <simpl.test name>:8443:127.0.0.1`, the debug ports (127.0.0.1:52100 to 52180) are plain http, and no container reaches the proxy as `localhost`. So both were dropped from the SAN, no widening of the CA, and no container name outside `simpl.test` is in the certificate (all aliases are simpl.test names). The 19 names stay (phase 0 check unchanged). JVM truststores check name constraints as well; the JVM only validates the server certificate for names under `simpl.test`, which passes.

Also changed: `ca.key` is now mode 600 (was 644). Only certgen, which runs as root in the container, reads it.

What was redone: the CA, the server certificate and `certs/cacerts` were regenerated (old set kept in the session scratch folder, not in the repo). Bind-mounted single files keep their old inode, so a plain `restart` would not have picked the new files up: the proxy, Keycloak, AP, SAP, IdP, Users and Roles, Onboarding, Tier 1 gateway, Tier 2 gateway and Tier 2 proxy were recreated (`docker compose up -d --force-recreate --no-deps ...`, 73 s). EJBCA, Postgres, Kafka, Redis and OpenBao were not touched. EJBCA and the Tier 2 mTLS chain (SimplCA, OnBoardingCA) do not use this CA at all: `smoke-phase1.sh` check 6 (Tier 2 chain to SimplCA, no certificate refused) and the EJBCA enrolment checks are the proof, and they pass.

Negative tests (now permanent checks in `smoke-phase2.sh`): a certificate signed by this CA for `example.com`, `localhost`, `127.0.0.1` or `simpl.test.evil.com` is rejected by `openssl verify`; one for `anything.simpl.test` is accepted.

### Problems met in task 1

1. **Tier 2 gateway served "Self Signed Fake Certificate" after the recreate.** AP and Tier 2 gateway were recreated at the same moment. The gateway asked the AP for its private key while the AP was still starting, failed once, and the AP in turn could not get an ephemeral proof from the gateway (it served the fake certificate), so both stayed stuck (smoke-phase1 checks 3 and 6 failed). Fix: `docker compose restart tier2-gateway` once the AP was healthy. Rule for any later AP restart: restart the Tier 2 gateway after it, never together.
2. **smoke-phase1.sh (3. IdP lists the authority participant) failed on size.** The Identity Provider list API cuts `size=200` to 10 items, and every smoke run creates 3 more participants, so the authority participant fell onto page 2 (19 participants by then). The check and the same check in `phase-b/smoke-b.sh` now read all pages. This was a latent test bug (it would have failed on the third run on any stack), not caused by the CA change.

## Task 2: front ends, mail, landing page

### What was added (all under `full/`)

| Service | Image and tag | Source |
|---|---|---|
| `onboarding-fe` | `.../governance/participant-management/onboarding/onboarding/onboarding-fe:3.0.5` | authority-iaa-chart v1.9.25 `charts/values.yaml` `fe_onboarding.targetRevision: 3.0.5` |
| `users-roles-fe` | `.../governance/participant-management/user-roles/user-roles/users-roles-fe:3.0.4` | `fe_users_roles` 3.0.4 |
| `identity-provider-fe` | `.../security/access-control-and-trust/identity-provider-federation/identity-provider/identity-provider-fe:3.0.8` | `fe_identity_provider` 3.0.8 |
| `authentication-provider-fe` | `.../security/access-control-and-trust/authentication-provider-federation/authentication-provider/authentication-provider-fe:3.0.5` | `fe_auth_provider` 3.0.5 |
| `sap-fe` | `.../security/access-control-and-trust/security-attribute-provider-federation/security-attributes-provider/security-attribute-provider-fe:3.0.2` | `fe_security_attribute_provider` 3.0.2 |
| five `<name>-fe-copy` (one-shots) and `fe-prep` (one-shot) | the same FE images, and `nginx:1.31-alpine` | front end init, below |
| `landing` | `python:3.13-alpine`, page from the chart ConfigMap | `charts/templates/frontend/root/{deployment,config-map,ingress}.yaml` (chart: python:3.14.4) |
| `mailpit` | `axllent/mailpit:v1.34.0` | common-components-chart v4.1.2 `values.yaml` mailpit: chart jouve/mailpit 0.39.1, appVersion 1.34.0, image tag v1.34.0 in the chart's `values.yaml` |
| `apprise` | `caronc/apprise:1.5.0` | `values.yaml` apprise_notification: chart apprise-notification-service 1.0.2 (project 1614), `appriseVersion: 1.5.0`, image `docker.io/caronc/apprise` (chart read anonymously from the helm registry, kept outside the repo) |

The tags are the ones the authority chart v1.9.25 pins; the FE repos have newer tags (3.1.x, 3.2.0 rc) that were not used. Every FE tag exists as a git tag in the local clones, and the images were pulled anonymously from code.europa.eu:4567.

### Front end init (D9, plan 2.7)

The plan's open question was whether the `dhi.io/nginx:1-alpine` based FE images have a shell. They do (busybox `sh`, `cp`, uid 65532 nginx), so the chart's three steps work unchanged:
1. `<fe>-copy` runs in the FE image as root and copies `/usr/share/nginx/html` and `/nginx.conf.template` into a named volume `fe-<name>` (chart `copy-web-content`, `copy-nginx-template`, onboarding-fe v3.0.5 `deployment.yaml:35-61`).
2. `fe-prep` (one container for all five FEs, `fe/prep.sh`) is the chart's `process-web-assets` step line by line (`deployment.yaml:63-100`): `envsubst` of `assets/env.template.js` into `env.js`, `$DATASPACE_NAME` in the language JSON, `<base href>` rewritten to the path, `nginx.conf` rendered with `APP_BASE_PATH`. The chart's `apk add gettext findutils` is dropped: the nginx image already has `envsubst` and `find`.
3. The FE container runs the image's own nginx with the volume mounted (`volume.subpath` for `web` and `cfg/nginx.conf`, Compose 5.5 and Docker 29.8 support that).

Per-FE values (each repo's `charts/values.yaml`): path `/onboarding`, `/users-roles`, `/identity-provider`, `/participant-utility` (authentication provider), `/sap`; realm `onboarding` for the onboarding FE and `authority` for the four others (application.yaml:457-598); client `frontend-cli`, `EIDAS_ENABLED=false`. `API_URL` and `KEYCLOAK_URL` carry `:8443` (D21).

### Proxy

`proxy/Caddyfile`: site `authority.fe.auth.simpl.test:8443` with one `handle` per path prefix (no strip, the FE nginx rewrites its own base path), `/` goes to `landing`; site `mailpit.simpl.test:8443` to mailpit 8025. The Caddyfile was edited after the proxy started, so the proxy was restarted (single-file bind mount, same as phase 1 problem 2). The Tier 1 gateway CORS list (`CORS_ALLOWED_ORIGINS`, application.yaml:267) already contained `https://authority.fe.auth.simpl.test:8443`; a preflight check is in the smoke test.

### Mail

Apprise is switched on in Onboarding, Identity Provider and Users and Roles (`config/onboarding.yml`, `idp.yml`, `users-roles.yml`): `url: http://apprise:8000`, `mail-url-template: mailto://smtp:smtppass@mailpit:1025/?from=noreply@simpl.eu&mode=insecure&to={recipient}` (the chart's template with our host names, application.yaml:714-718, 827-831, 1005-1010). The Keycloak realms need no SMTP: the onboarding realm has `verifyEmail false` and the registration flow sends no mail, so there is no mail confirmation step. Mails seen in mailpit: "Onboarding Request Ready for Review" to m.t after the applicant submits, "Onboarding Request APPROVED" to the applicant after the notary approves.

### Browser smoke test (Playwright)

`smoke-helpers/phase2_ui.py`, started by `smoke-phase2.sh`. Venv `/private/tmp/pwvenv` (playwright 1.65.3, chromium 1255) was usable, nothing was created. Barry has not done his two steps, so the browser depends on neither:
- `--host-resolver-rules="MAP *.simpl.test 127.0.0.1"` maps all names to the loopback proxy.
- Trust: **not `ignore_https_errors`**. Chromium has no way to load a CA from a file on macOS, and the CA's own key hash cannot be used with `--ignore-certificate-errors-spki-list` because Caddy sends only the leaf. So the flag carries the SHA-256 of the proxy certificate's public key (`openssl x509 -pubkey` of `certs/server.crt`, computed on each run): exactly that one key is accepted, any other certificate still fails. This is deviation D35.
- The notary and other UIs use the Keycloak users with password `Simpl-demo-1`, the applicant registers itself with `Simpl-demo-Applicant-1`. Test document: `test-data/ValidDoc.pdf`, copied from `testing/simpl-e2e/simpl-ui-testing/src/test/resources/onboardingData/ValidDoc.pdf` (upstream). Selectors come from that upstream Playwright suite (`OnboardingRequestPage.java`, `OnboardingAdministrationPage.java`).

Steps, last run (seconds): landing page 0.1; applicant registers (real Keycloak registration page, custom registration flow, terms checkbox) 0.9; request form (organization, type Consumer) 0.3; upload ValidDoc.pdf 0.1; submit 3.1; mailpit UI shows "Ready for Review" to m.t 0.2; m.t logs in on the identity provider UI 0.6; finds the request, IN REVIEW, ValidDoc.pdf attached 0.3; approve, "You successfully approved this request. A set of credentials was created for the applicant." 0.3; request list shows APPROVED 0.3; new participant in the participant list 2.7; mail to the applicant 0.1; e.j opens the onboarding templates (Consumer template) 1.2; SAP identity attributes 1.1; users and roles 1.3; participant utility 1.1. Whole `smoke-phase2.sh` about 20 s. Screenshots: `screens/phase2/` (21 files, 01 to 21).

Finding, a deviation from the plan text: the **participant list is not for the notary**. `/identity-provider/participants` answers "Role Restricted Access" for m.t (NOTARY) and for e.j (T2IAA_M); it is for role IATTR_M (user `m.m`), and the upstream UI test uses `m.m` for that page too (`IdentityParticipantsPage.java:183-189`). The notary sees the request as APPROVED in the request list and the participant shows in m.m's list. Same split for the other UIs: SAP needs IATTR_M (`m.m`), Users and Roles needs T1UAR_M (`m.f`); e.j (T2IAA_M) has the template management and the participant utility. The smoke test sets the passwords of m.m and m.f through the Keycloak admin API like phase 1 does for m.t and e.j.

The Angular FEs log `TypeError: Cannot read properties of undefined (reading 'client-roles')` once at start in the identity provider FE (bundle `20.*.js`) before the login redirect completes; harmless, the login and all pages work.

### Problems met in task 2

1. **Apprise killed by the memory limit.** The first mail worked, the APPROVED mail failed with `502 Bad Gateway` after three attempts ("the notification is lost" in the Onboarding log). The image's gunicorn starts `2 x CPUs + 1` workers (`/opt/apprise/webapp/gunicorn.conf.py:54`), 37 on this 18 CPU VM, and the 512 MiB limit killed them in a loop. Fix: `APPRISE_WORKER_COUNT=2` (D33). Usage after: 230 to 265 MiB.
2. **The participant list is role restricted** (see the finding above).
3. **Chromium and the CA**: see D35 above. First try with the CA key hash failed with `ERR_CERT_AUTHORITY_INVALID`.
4. Memory limits: see below.

### Memory (docker stats after the final smoke runs, 8 Dec 2026)

| Service | MiB used / limit |
|---|---|
| ejbca | 981 / 1536 |
| authentication-provider-be | 668 / 896 (limit raised from 768, was 98.6 percent) |
| keycloak | 665 / 1024 |
| identity-provider-be, onboarding-be, security-attributes-provider-be, users-roles-be | 590 to 600 / 768 (limit raised from 640, were 92 to 93 percent) |
| tier2-gateway | 494 / 768 |
| tier1-gateway | 442 / 640 |
| tier2-proxy | 303 / 640 |
| apprise | 264 / 512 |
| postgres | 159 / 512 |
| kafka | 77 / 512 |
| mailpit | 61 / 128 |
| proxy | 33 / 64 |
| landing | 13 / 64 |
| five front ends | 7 each / 64 |
| openbao, redis x3 | 34, 5, 5, 4 |

Total about 6.46 GiB for 25 long-running containers (phase 1 was about 6.0 GiB for 17: the nine new ones, mailpit, apprise, landing and five nginx front ends, add about 0.45 GiB; the Spring services grew a little with use). Free memory on the Mac stayed at 85 to 86 percent. The raise of the Spring services was done by recreating them one group at a time (AP first, then the Tier 2 gateway restart, then the four others).

## State left behind

Running project `simpl-full`: 25 long-running containers and 9 finished one-shots (certgen, openbao-seed, authority-init, five `*-fe-copy`, fe-prep). Everything is uncommitted. The seed data from the smoke runs (a few "Smoke Co" and "Phase2 Co" participants, a handful of mails in mailpit) stays; the smoke tests tolerate it. `simpl-iaa`, `simpl-real` and the demo projects were not started, stopped or touched.
