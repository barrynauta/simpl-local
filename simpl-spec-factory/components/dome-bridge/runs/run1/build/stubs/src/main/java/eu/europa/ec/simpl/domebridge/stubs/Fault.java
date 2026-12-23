package eu.europa.ec.simpl.domebridge.stubs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * A fault for the next calls of one operation.
 *
 * @param operation the operation, or {@code any}
 * @param count for how many calls; 0 or absent means 1, a negative number means until the next reset
 * @param delayMs how long the answer waits
 * @param status the status to answer instead of doing the work
 * @param reason the reason in the error body
 * @param message the message in the error body
 * @param body a literal body to answer, for unreadable answers
 * @param drop close the connection without an answer
 * @param doWork with drop or body: do the work first, so a create succeeds although the caller sees no answer
 */
@JsonIgnoreProperties(ignoreUnknown = true)
record Fault(
        String operation,
        int count,
        int delayMs,
        Integer status,
        String reason,
        String message,
        String body,
        boolean drop,
        boolean doWork) {

    boolean concerns(String called) {
        return operation == null || "any".equals(operation) || operation.equals(called);
    }

    Fault times(int newCount) {
        return new Fault(operation, newCount, delayMs, status, reason, message, body, drop, doWork);
    }
}
