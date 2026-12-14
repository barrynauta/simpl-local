package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantStatusRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.UserRecord;
import eu.europa.ec.simpl.offboarding.client.OnboardingClient;
import eu.europa.ec.simpl.offboarding.client.UsersRolesClient;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.dto.CheckOutcomeResponse;
import eu.europa.ec.simpl.offboarding.dto.ForcedRequestSummaryResponse;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.dto.ParticipantStateResponse;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.exception.ProblemException;
import eu.europa.ec.simpl.offboarding.observability.AttemptLogService;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import eu.europa.ec.simpl.offboarding.store.AttemptEndRow;
import eu.europa.ec.simpl.offboarding.store.AttemptStartRow;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import eu.europa.ec.simpl.offboarding.store.OutboxRow;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * The off-boarding orchestrator: the whole flow of offboardParticipant (AD-03, OB-R05) and the read
 * of a recorded attempt (OB-R13). The forced confirmation of {@link ForcedRequestService} reuses
 * {@link #runForced} with {@code forceNotPossible} true.
 */
@Service
public class OffboardingService {

    private static final Logger log = LoggerFactory.getLogger(OffboardingService.class);
    private static final int PAGE_SIZE = 100;

    private final OffboardingStore store;
    private final CheckService checks;
    private final IdentityProviderClient idp;
    private final OnboardingClient onboarding;
    private final UsersRolesClient usersRoles;
    private final DomainClock clock;
    private final OffboardingProperties props;
    private final RequestContext ctx;
    private final EmailRenderer email;
    private final AttemptLogService attemptLog;
    private final Metrics metrics;

    public OffboardingService(
            OffboardingStore store,
            CheckService checks,
            IdentityProviderClient idp,
            OnboardingClient onboarding,
            UsersRolesClient usersRoles,
            DomainClock clock,
            OffboardingProperties props,
            RequestContext ctx,
            EmailRenderer email,
            AttemptLogService attemptLog,
            Metrics metrics) {
        this.store = store;
        this.checks = checks;
        this.idp = idp;
        this.onboarding = onboarding;
        this.usersRoles = usersRoles;
        this.clock = clock;
        this.props = props;
        this.ctx = ctx;
        this.email = email;
        this.attemptLog = attemptLog;
        this.metrics = metrics;
    }

    /** POST /v1/participants/{participantId}/offboardings (offboardParticipant). */
    public OffboardingResponse offboard(UUID participantId, String reason) {
        ParticipantRecord participant = readParticipant(participantId);
        if (participant.status() == ParticipantStatus.OFFBOARDED) {
            throw new ProblemException(ProblemType.INVALID_STATE, "The participant is already offboarded");
        }
        if (Boolean.TRUE.equals(participant.isAuthority())) {
            throw new ProblemException(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }
        boolean skipChecks = participant.status() == ParticipantStatus.OFFBOARDING
                && (store.hasPassedAttempt(participantId) || store.hasConfirmedForcedRequest(participantId));
        return runAttempt(participant, reason, null, false, skipChecks);
    }

    /** GET /v1/participants/{participantId}/offboardings/{offboardingId} (getOffboarding). */
    public OffboardingResponse get(UUID participantId, UUID offboardingId) {
        try {
            Optional<AttemptStartRow> start = store.findStart(offboardingId);
            Optional<AttemptEndRow> end = store.findEnd(offboardingId);
            if (start.isEmpty() || end.isEmpty() || end.get().voided()) {
                throw new ProblemException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
            }
            AttemptStartRow s = start.get();
            AttemptEndRow e = end.get();
            if (!s.participantId().equals(participantId)) {
                throw new ProblemException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
            }
            return buildResponse(
                    e.attemptId(),
                    e.participantId(),
                    s.requestedBy(),
                    s.requestedAt(),
                    e.finishedAt(),
                    s.reason(),
                    e.result(),
                    s.checks(),
                    e.revokedCredentials(),
                    e.failedRevocations(),
                    e.disabledAccounts(),
                    e.disabledUserIds(),
                    e.failedAccounts(),
                    notificationFor(
                            e.result(),
                            store.findOutbox(e.attemptId())
                                    .map(OutboxRow::state)
                                    .orElse(null)),
                    e.recovered() ? Boolean.TRUE : null,
                    s.forcedRequest(),
                    e.interruptionReason(),
                    e.participantStatus());
        } catch (DataAccessException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
    }

    /**
     * The forced attempt of a confirmed request, run by {@link ForcedRequestService}. The participant
     * was already read and validated; the checks run again and only a FAILED check stops it.
     */
    public OffboardingResponse runForced(
            ParticipantRecord participant, String reason, ForcedRequestSummary forcedRequest) {
        return runAttempt(participant, reason, forcedRequest, true, false);
    }

    private ParticipantRecord readParticipant(UUID participantId) {
        Optional<ParticipantRecord> maybe;
        try {
            maybe = idp.getParticipant(participantId);
        } catch (NeighbourCallException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
        return maybe.orElseThrow(
                () -> new ProblemException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist"));
    }

    private OffboardingResponse runAttempt(
            ParticipantRecord participant,
            String reason,
            ForcedRequestSummary forcedRequest,
            boolean forceNotPossible,
            boolean skipChecks) {
        UUID participantId = participant.id();
        Instant startedAt = clock.now();
        Instant callDeadline = startedAt.plus(props.getCallDeadline());
        Instant checksDeadline = startedAt.plus(props.getChecksDeadline());
        String requestedBy = ctx.operatorId();
        UUID attemptId = UUID.randomUUID();
        String owner = attemptId.toString();

        try {
            if (!store.acquireLock(participantId, owner, clock.now().plus(props.getLockTtl()), clock.now())) {
                throw new ProblemException(
                        ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
            }
        } catch (DataAccessException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }

        // Checks (skipped on a repeat with a recorded passed attempt, AD-04, m22).
        List<CheckResult> checkResults = List.of();
        if (!skipChecks) {
            checkResults = runChecks(participant, checksDeadline);
            boolean stop = checkResults.stream().anyMatch(c -> {
                if (forceNotPossible) {
                    return c.outcome() == CheckOutcome.FAILED;
                }
                return c.outcome() == CheckOutcome.FAILED || c.outcome() == CheckOutcome.NOT_POSSIBLE;
            });
            if (stop) {
                ParticipantStatus endStatus = participant.status();
                Instant finishedAt = clock.now();
                AttemptStartRow start = new AttemptStartRow(
                        attemptId, participantId, requestedBy, startedAt, reason, checkResults, null);
                AttemptEndRow end = new AttemptEndRow(
                        attemptId,
                        participantId,
                        OffboardingResult.STOPPED,
                        endStatus,
                        finishedAt,
                        0,
                        0,
                        0,
                        List.of(),
                        0,
                        false,
                        null,
                        false);
                store.writeStopped(start, end);
                store.releaseLock(participantId, owner);
                OffboardingResponse response = buildResponse(
                        attemptId,
                        participantId,
                        requestedBy,
                        startedAt,
                        finishedAt,
                        reason,
                        OffboardingResult.STOPPED,
                        checkResults,
                        0,
                        0,
                        0,
                        List.of(),
                        0,
                        NotificationState.NOT_APPLICABLE,
                        null,
                        null,
                        null,
                        endStatus);
                metrics.attempt(OffboardingResult.STOPPED);
                logAttempt(response, endStatus);
                return response;
            }
        }

        // Start entry and held outbox, before any change (M5).
        boolean emailWritten = hasAddress(participant.applicantEmail());
        AttemptStartRow start = new AttemptStartRow(
                attemptId, participantId, requestedBy, startedAt, reason, checkResults, forcedRequest);
        OutboxRow outbox = emailWritten
                ? new OutboxRow(
                        attemptId, participantId, "HELD", participant.applicantEmail(), null, null, UUID.randomUUID())
                : null;
        try {
            store.writeStartAndOutbox(start, outbox);
        } catch (DataAccessException e) {
            store.releaseLock(participantId, owner);
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }

        // Offboarding mark (I4), with the lost-answer read-back (M5, A38).
        markOffboarding(participantId, attemptId, owner);

        // After the mark every error ends INTERRUPTED (C9), except the two 503 cases of A38.
        int revoked = 0;
        int failedRevocations = 0;
        int disabledAccounts = 0;
        int failedAccounts = 0;
        List<UUID> disabledUserIds = new ArrayList<>();
        boolean accountsReadFailed = false;
        try {
            List<String> valid = readCredentialIds(participantId, "VALID");
            for (String credentialId : valid) {
                ensureDeadline(callDeadline);
                try {
                    idp.updateCredential(
                            credentialId,
                            "SUSPENDED",
                            "Off-boarding attempt " + attemptId + ": suspended after the Offboarding mark");
                } catch (NeighbourCallException e) {
                    log.info("Suspension of credential failed; it stays valid and will be revoked: {}", e.getMessage());
                }
            }
            List<String> suspended = readCredentialIds(participantId, "SUSPENDED");
            for (String credentialId : union(valid, suspended)) {
                ensureDeadline(callDeadline);
                Optional<String> status;
                try {
                    status = idp.getCredentialStatus(credentialId);
                } catch (NeighbourCallException e) {
                    failedRevocations++;
                    continue;
                }
                if (status.isPresent() && "REVOKED".equals(status.get())) {
                    continue; // A25: already revoked, not counted
                }
                boolean ok;
                try {
                    ok = idp.updateCredential(
                            credentialId, "REVOKED", "Off-boarding attempt " + attemptId + ": revoked");
                } catch (NeighbourCallException e) {
                    ok = false;
                }
                if (ok) {
                    revoked++;
                } else {
                    failedRevocations++;
                }
            }
            if (failedRevocations == 0) {
                AccountStep accounts = disableAccounts(participantId, callDeadline);
                disabledAccounts = accounts.disabled();
                failedAccounts = accounts.failed();
                disabledUserIds = accounts.disabledIds();
                accountsReadFailed = accounts.readFailed();
            }
        } catch (DeadlineExceededException e) {
            log.info("Call deadline reached; the attempt ends interrupted");
        }

        boolean offboarded = failedRevocations == 0 && failedAccounts == 0 && !accountsReadFailed;
        if (offboarded) {
            ensureDeadline(callDeadline);
            try {
                idp.updateParticipantStatus(participantId, "OFFBOARDED");
            } catch (NeighbourCallException e) {
                offboarded = false;
            }
        }

        OffboardingResult result;
        ParticipantStatus endStatus;
        if (offboarded) {
            result = forcedRequest == null ? OffboardingResult.COMPLETED : OffboardingResult.FORCED;
            endStatus = ParticipantStatus.OFFBOARDED;
        } else {
            result = OffboardingResult.INTERRUPTED;
            endStatus = ParticipantStatus.OFFBOARDING;
        }

        Instant finishedAt = clock.now();
        String subject = null;
        String body = null;
        if (offboarded && emailWritten) {
            subject = email.subject(participant.organization(), props.getDataSpaceName());
            body = email.body(
                    participant.organization(),
                    participantId.toString(),
                    attemptId.toString(),
                    finishedAt,
                    props.getTimeZone(),
                    props.getDataSpaceName(),
                    props.getAuthorityName(),
                    props.getAuthorityContact());
        }
        AttemptEndRow end = new AttemptEndRow(
                attemptId,
                participantId,
                result,
                endStatus,
                finishedAt,
                revoked,
                failedRevocations,
                disabledAccounts,
                disabledUserIds,
                failedAccounts,
                false,
                null,
                false);

        boolean released = false;
        boolean secondEmail = false;
        try {
            store.writeEndAndRelease(end, attemptId, subject, body, offboarded && emailWritten);
            released = true;
        } catch (DuplicateKeyException e) {
            // Another attempt recorded COMPLETED or FORCED first (A39, A42).
            AttemptEndRow alt = new AttemptEndRow(
                    attemptId,
                    participantId,
                    OffboardingResult.INTERRUPTED,
                    ParticipantStatus.OFFBOARDED,
                    finishedAt,
                    0,
                    0,
                    0,
                    List.of(),
                    0,
                    false,
                    "ANOTHER_ATTEMPT_COMPLETED",
                    false);
            try {
                store.writeEndAndRelease(alt, attemptId, null, null, false);
            } catch (DataAccessException e2) {
                throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e2);
            }
            result = OffboardingResult.INTERRUPTED;
            endStatus = ParticipantStatus.OFFBOARDED;
            secondEmail = true;
        } catch (DataAccessException e) {
            // Store lost after changes (A38): leave the lock; the recovery job writes the record.
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }

        store.releaseLock(participantId, owner);

        NotificationState notification = notificationFor(result, emailWritten && released ? "QUEUED" : null);
        OffboardingResponse response = buildResponse(
                attemptId,
                participantId,
                requestedBy,
                startedAt,
                finishedAt,
                reason,
                result,
                checkResults,
                revoked,
                failedRevocations,
                disabledAccounts,
                disabledUserIds,
                failedAccounts,
                notification,
                null,
                forcedRequest,
                secondEmail ? "ANOTHER_ATTEMPT_COMPLETED" : null,
                endStatus);
        metrics.attempt(result);
        logAttempt(response, endStatus);
        return response;
    }

    private void markOffboarding(UUID participantId, UUID attemptId, String owner) {
        try {
            idp.updateParticipantStatus(participantId, "OFFBOARDING");
            return;
        } catch (NeighbourCallException e) {
            ParticipantStatus status;
            try {
                status = idp.getParticipantStatus(participantId)
                        .map(ParticipantStatusRecord::status)
                        .orElse(null);
            } catch (NeighbourCallException readBack) {
                // A38 case (a): the start entry stays open and the recovery job reads the status again.
                throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", readBack);
            }
            if (status == ParticipantStatus.OFFBOARDING) {
                return; // the mark was applied, the answer was lost
            }
            // The mark truly failed and nothing changed: close the start entry as void (AD-24).
            store.voidStart(new AttemptEndRow(
                    attemptId,
                    participantId,
                    OffboardingResult.STOPPED,
                    ParticipantStatus.ACTIVE,
                    clock.now(),
                    0,
                    0,
                    0,
                    List.of(),
                    0,
                    false,
                    null,
                    true));
            store.releaseLock(participantId, owner);
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
    }

    private List<CheckResult> runChecks(ParticipantRecord participant, Instant checksDeadline) {
        return checks.runAll(participant, checksDeadline);
    }

    private List<String> readCredentialIds(UUID participantId, String status) {
        List<String> ids = new ArrayList<>();
        int page = 0;
        while (true) {
            List<String> pageIds = idp.listCredentials(participantId, status, page, PAGE_SIZE).stream()
                    .map(c -> c.credentialId())
                    .toList();
            ids.addAll(pageIds);
            if (pageIds.size() < PAGE_SIZE) {
                return ids;
            }
            page++;
        }
    }

    private AccountStep disableAccounts(UUID participantId, Instant deadline) {
        List<UUID> userIds;
        try {
            userIds = onboarding.getParticipantTier1Users(participantId).userIds();
        } catch (NeighbourCallException e) {
            return new AccountStep(0, 0, List.of(), true);
        }
        if (userIds == null) {
            userIds = List.of();
        }
        int disabled = 0;
        int failed = 0;
        List<UUID> disabledIds = new ArrayList<>();
        for (UUID userId : userIds) {
            ensureDeadline(deadline);
            UserRecord user;
            try {
                user = usersRoles.getUserById(userId);
            } catch (NeighbourCallException e) {
                if (e.notFound()) {
                    continue; // no longer known: counts as done (AC10)
                }
                failed++;
                continue;
            }
            if (user.enabled() != null && !user.enabled()) {
                continue; // already disabled: counts as done (AC8)
            }
            try {
                usersRoles.updateUserById(userId, user, false);
                disabled++;
                disabledIds.add(userId);
            } catch (NeighbourCallException e) {
                failed++;
            }
        }
        return new AccountStep(disabled, failed, disabledIds, false);
    }

    private static List<String> union(List<String> first, List<String> second) {
        Set<String> ids = new LinkedHashSet<>(first);
        ids.addAll(second);
        return new ArrayList<>(ids);
    }

    private static boolean hasAddress(String applicantEmail) {
        return applicantEmail != null && !applicantEmail.isBlank();
    }

    private static NotificationState notificationFor(OffboardingResult result, String outboxState) {
        if (result == OffboardingResult.STOPPED || result == OffboardingResult.INTERRUPTED) {
            return NotificationState.NOT_APPLICABLE;
        }
        if (outboxState == null) {
            return NotificationState.NO_ADDRESS;
        }
        return "SENT".equals(outboxState) ? NotificationState.SENT : NotificationState.QUEUED;
    }

    private void ensureDeadline(Instant deadline) {
        if (!clock.now().isBefore(deadline)) {
            throw new DeadlineExceededException();
        }
    }

    private OffboardingResponse buildResponse(
            UUID attemptId,
            UUID participantId,
            String requestedBy,
            Instant requestedAt,
            Instant finishedAt,
            String reason,
            OffboardingResult result,
            List<CheckResult> checkResults,
            int revoked,
            int failedRevocations,
            int disabledAccounts,
            List<UUID> disabledUserIds,
            int failedAccounts,
            NotificationState notification,
            Boolean recovered,
            ForcedRequestSummary forcedRequest,
            String interruptionReason,
            ParticipantStatus endStatus) {
        List<CheckOutcomeResponse> checkResponses = checkResults.stream()
                .map(c -> new CheckOutcomeResponse(
                        c.check(), c.outcome(), c.outcome() == CheckOutcome.FAILED ? c.activeCount() : null))
                .toList();
        ForcedRequestSummaryResponse forcedResponse = forcedRequest == null
                ? null
                : new ForcedRequestSummaryResponse(
                        forcedRequest.id(),
                        forcedRequest.requestedBy(),
                        forcedRequest.confirmedBy(),
                        forcedRequest.reason());
        return new OffboardingResponse(
                attemptId,
                new ParticipantStateResponse(participantId, endStatus),
                requestedBy,
                requestedAt,
                finishedAt,
                reason,
                result,
                checkResponses,
                revoked,
                failedRevocations,
                disabledAccounts,
                disabledUserIds,
                failedAccounts,
                notification,
                recovered,
                forcedResponse,
                interruptionReason);
    }

    private void logAttempt(OffboardingResponse response, ParticipantStatus endStatus) {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("id", response.id().toString());
        Map<String, Object> participant = new LinkedHashMap<>();
        participant.put("id", response.participant().id().toString());
        participant.put("status", endStatus.name());
        record.put("participant", participant);
        record.put("requestedBy", response.requestedBy());
        record.put("requestedAt", response.requestedAt().toString());
        record.put("finishedAt", response.finishedAt().toString());
        record.put("reason", response.reason());
        record.put("result", response.result().name());
        record.put(
                "checks",
                response.checks().stream()
                        .map(c -> {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("check", c.check().name());
                            m.put("outcome", c.outcome().name());
                            if (c.outcome() == CheckOutcome.FAILED) {
                                m.put("activeCount", c.activeCount());
                            }
                            return m;
                        })
                        .toList());
        record.put("revokedCredentials", response.revokedCredentials());
        record.put("failedRevocations", response.failedRevocations());
        record.put("disabledAccounts", response.disabledAccounts());
        record.put(
                "disabledUserIds",
                response.disabledUserIds().stream().map(UUID::toString).toList());
        record.put("failedAccounts", response.failedAccounts());
        record.put("notification", response.notification().name());
        if (response.recovered() != null) {
            record.put("recovered", response.recovered());
        }
        if (response.forcedRequest() != null) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("id", response.forcedRequest().id().toString());
            f.put("requestedBy", response.forcedRequest().requestedBy());
            f.put("confirmedBy", response.forcedRequest().confirmedBy());
            f.put("reason", response.forcedRequest().reason());
            record.put("forcedRequest", f);
        }
        if (response.interruptionReason() != null) {
            record.put("interruptionReason", response.interruptionReason());
        }
        attemptLog.logAttempt(record);
    }

    private record AccountStep(int disabled, int failed, List<UUID> disabledIds, boolean readFailed) {}

    private static final class DeadlineExceededException extends RuntimeException {}
}
