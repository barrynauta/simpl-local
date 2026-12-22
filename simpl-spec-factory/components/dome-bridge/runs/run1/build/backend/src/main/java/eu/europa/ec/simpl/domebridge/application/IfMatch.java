package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import java.util.Arrays;

/** The If-Match header of a conditional request (A2). */
final class IfMatch {

    private IfMatch() {}

    /**
     * Checks the version the caller read against the stored one.
     *
     * @throws ProblemException versionRequired without the header, versionMismatch for another version
     */
    static void require(String header, int storedVersion) {
        if (header == null) {
            throw new ProblemException(ProblemType.VERSION_REQUIRED);
        }
        String etag = "\"" + storedVersion + "\"";
        if (Arrays.stream(header.split(",")).map(String::trim).noneMatch(etag::equals)) {
            throw new ProblemException(ProblemType.VERSION_MISMATCH);
        }
    }

    /**
     * Checks that a conditional write took place.
     *
     * @throws ProblemException versionMismatch when another change came first
     */
    static void requireWritten(boolean written) {
        if (!written) {
            throw new ProblemException(ProblemType.VERSION_MISMATCH);
        }
    }
}
