package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import java.util.Locale;

/**
 * Kinds of traffic to DOME, each with its own circuit. Calls inside a request never share a circuit with background
 * work, and the public look-up never shares one with the credentialed writes.
 */
enum DomeChannel {
    SEARCH,
    CONNECTION_CHECK,
    WRITE,
    LOOK_UP;

    /** Name in metrics and route ids. */
    String label() {
        return name().toLowerCase(Locale.ROOT).replace("_", "");
    }

    String endpoint() {
        return "direct:dome-" + label();
    }

    String attemptEndpoint() {
        return endpoint() + "-attempt";
    }

    String circuitName() {
        return "domeCircuit-" + label();
    }
}
