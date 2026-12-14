# Architecture overview

The Offboarding service is one component of the Simpl-Open participant management. It lets a
governance authority (GA) operator remove a participant from the data space for good, without
leaving active contracts or published resource descriptions behind.

## Place in the system

The service is a Spring Boot 4.1.2 application (Java 21) behind the Tier 1 gateway. It holds no
state of its own: every call it makes to a neighbour or to a participant agent goes over HTTP, and
its only persistence is the shared PostgreSQL store used for attempt records, forced requests, the
per-participant lock and the e-mail outbox.

```
GA operator (IATTR_M) --Tier 1 gateway--> offboarding-be
                                              |  I3, I4, I5, I6  -> Identity Provider
                                              |  I8               -> Catalogue
                                              |  I10 (mTLS)       -> Contract Manager on each agent
                                              |  I13              -> Users and Roles
                                              |  I14              -> Onboarding
                                              |  I12 (Kafka)      -> Notification Service
                                              +-> PostgreSQL store
```

## Components and interfaces

The interfaces are those of ARCHITECTURE.md section 5. The service consumes the neighbour
interfaces, and it implements the Tier 1 API of I1, I2 and I15.

- **I1** `POST /v1/participants/{participantId}/offboardings` with a mandatory `reason`: start an
  off-boarding attempt. Implemented by `OffboardingController.offboard`.
- **I2** `GET /v1/participants/{participantId}/offboardings/{offboardingId}`: read a recorded
  attempt. Implemented by `OffboardingController.getOffboarding`.
- **I15** forced off-boarding with four eyes: create, list, confirm and cancel a forced request.
  Implemented by `ForcedOffboardingController`.
- **I3, I4, I5, I6** the Identity Provider: read the participant, set its status, list and patch
  credentials. Called through `RestIdentityProviderClient`.
- **I8** the Catalogue: `activeResourceDescriptionSummary`. `RestCatalogueClient`.
- **I10** the Contract Manager on each participant agent, over mTLS, without a Tier 1 token.
  `AgentHttpClient`.
- **I12** the Notification Service, over Kafka topic `notifications` (transactional outbox).
  `OutboxRelayService`.
- **I13** Users and Roles: disable each recorded Tier 1 account. `RestUsersRolesClient`.
- **I14** Onboarding: read the recorded Tier 1 user ids. `RestOnboardingClient`.

## The off-boarding flow

`OffboardingService.offboard` runs the flow in order:

1. Read the participant from the Identity Provider. A participant that is OFFBOARDED or is the
   governance authority is refused with `409 invalidState`; an unknown one with `404`.
2. Take the per-participant lock (a second attempt gets `409 resourceInUse`).
3. Run the checks in parallel (`CheckService`): active contracts for every agent whose latest
   credential is VALID, and active resource descriptions for a provider.
4. If any check is FAILED or NOT_POSSIBLE, write a STOPPED attempt in one go and release the lock.
   Nothing changed.
5. If every check passed, write the start entry and a held outbox entry in one transaction, then
   mark the participant OFFBOARDING and suspend every VALID credential in one step.
6. Revoke every VALID or SUSPENDED credential, disable the recorded Tier 1 accounts, then set
   OFFBOARDED and write the end entry plus release the outbox entry.
7. If a revocation or a disabling fails, skip OFFBOARDED and end INTERRUPTED with exact counts.

Forced off-boarding (`ForcedRequestService`) records a request (PENDING), a second operator
confirms it, the checks run again, and the same flow runs with result FORCED.

## Scheduled jobs

Four jobs run under ShedLock (`SchedulingConfig`), each taking a database lock for its run (D140):

- `ExpiryService`: marks PENDING forced requests EXPIRED when their `expiresAt` has passed.
- `RecoveryService`: closes attempts whose end entry is missing once their lock has expired,
  reading the participant's status back from the Identity Provider.
- `OutboxRelayService`: publishes held outbox entries on `notifications` (at least once).
- `RetentionService`: purges attempt records older than the configured audit retention, using the
  `offboarding_retention` role and the `purge_attempts` function.

## Concurrency and resilience

- One attempt at a time, enforced by `participant_lock` with an owner token and a 120 second TTL.
- Each neighbour and agent call has a 10 second limit and two retries after 1 and 2 seconds.
- A per-agent circuit breaker (keyed by `tier2Fqdn`) opens after 5 consecutive failures for 60
  seconds (`AgentCircuitBreaker`).
- The checks end 30 seconds after the call starts; the whole call ends 60 seconds after it starts.
- Outbound calls to participant hosts refuse loopback, link-local, private and site-local
  addresses, resolve once, and bind the server certificate to one of the participant's credentials
  (`AddressChecker`, `AgentHttpClient`).

## Configuration

Every duration, limit and neighbour address is an `OFFBOARDING_*` environment variable with the
spec's default, bound through `OffboardingProperties` (E107). See `operations.md` for the list.
