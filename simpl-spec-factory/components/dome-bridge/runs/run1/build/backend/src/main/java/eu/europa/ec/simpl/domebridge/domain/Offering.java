package eu.europa.ec.simpl.domebridge.domain;

import java.time.Instant;

/**
 * The offering record: what the Bridge keeps about the publication of one AI service (table 3.3). The DOME offering
 * itself lives in DOME.
 *
 * @param domeOfferingId identity of the DOME offering, null while none is known
 * @param createUncertain a create may have reached DOME although its answer was never read (V22)
 */
public record Offering(
        String aiServiceId,
        String aiServiceVersion,
        OfferingState state,
        String environment,
        String domeOfferingId,
        boolean createUncertain,
        String failureReason,
        int attempts,
        Instant updatedAt) {

    /** The record of an AI service that is published for the first time. */
    public static Offering publish(String aiServiceId, String version, String environment, Instant now) {
        return new Offering(aiServiceId, version, OfferingState.PUBLISHING, environment, null, false, null, 0, now);
    }

    /**
     * True when the same publish request was already taken and its record is the answer (section 6, idempotency).
     *
     * @throws ProblemException invalidState when another version is published or in work: a PUT is needed
     */
    public boolean answersPublishOf(String version) {
        if (state == OfferingState.FAILED || state == OfferingState.WITHDRAWN) {
            return false;
        }
        if (!aiServiceVersion.equals(version)) {
            throw notAllowed();
        }
        return true;
    }

    /** A new attempt after FAILED or WITHDRAWN. A live DOME offering is kept, a retired one is let go (A12, A13). */
    public Offering publishAgain(String version, String newEnvironment, Instant now) {
        boolean wasWithdrawn = state == OfferingState.WITHDRAWN;
        return new Offering(
                aiServiceId,
                version,
                OfferingState.PUBLISHING,
                newEnvironment,
                wasWithdrawn ? null : domeOfferingId,
                !wasWithdrawn && createUncertain,
                null,
                0,
                now);
    }

    /**
     * Takes a change or a new version of a published AI service.
     *
     * @throws ProblemException invalidState unless PUBLISHED
     */
    public Offering align(String version, Instant now) {
        requireAlignable();
        return new Offering(
                aiServiceId, version, OfferingState.ALIGNING, environment, domeOfferingId, false, null, 0, now);
    }

    /**
     * Checks that a change can be taken.
     *
     * @throws ProblemException invalidState unless PUBLISHED
     */
    public void requireAlignable() {
        if (state != OfferingState.PUBLISHED) {
            throw notAllowed();
        }
    }

    /**
     * Starts the withdrawal.
     *
     * @throws ProblemException invalidState unless PUBLISHED or FAILED
     */
    public Offering withdraw(Instant now) {
        if (state != OfferingState.PUBLISHED && state != OfferingState.FAILED) {
            throw notAllowed();
        }
        return new Offering(
                aiServiceId,
                aiServiceVersion,
                OfferingState.WITHDRAWING,
                environment,
                domeOfferingId,
                createUncertain,
                null,
                0,
                now);
    }

    /** The end of the work without a failure: PUBLISHED or WITHDRAWN. */
    public Offering succeed(OfferingState end, String offeringId, Instant now) {
        return new Offering(aiServiceId, aiServiceVersion, end, environment, offeringId, false, null, attempts, now);
    }

    /** The end of the work with a failure; a known DOME offering stays known. */
    public Offering fail(String reason, boolean uncertain, Instant now) {
        return new Offering(
                aiServiceId,
                aiServiceVersion,
                OfferingState.FAILED,
                environment,
                domeOfferingId,
                uncertain,
                reason,
                attempts,
                now);
    }

    public Offering withDomeOfferingId(String offeringId) {
        return new Offering(
                aiServiceId,
                aiServiceVersion,
                state,
                environment,
                offeringId,
                false,
                failureReason,
                attempts,
                updatedAt);
    }

    public Offering withCreateUncertain(boolean uncertain) {
        return new Offering(
                aiServiceId,
                aiServiceVersion,
                state,
                environment,
                domeOfferingId,
                uncertain,
                failureReason,
                attempts,
                updatedAt);
    }

    public Offering withAttempts(int newAttempts) {
        return new Offering(
                aiServiceId,
                aiServiceVersion,
                state,
                environment,
                domeOfferingId,
                createUncertain,
                failureReason,
                newAttempts,
                updatedAt);
    }

    private ProblemException notAllowed() {
        return new ProblemException(
                ProblemType.INVALID_STATE, "The operation is not allowed while the offering record is " + state);
    }
}
