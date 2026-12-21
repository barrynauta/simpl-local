package eu.simpl.contract.common;

import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;

/** Correlation id rules of E7. */
public final class Correlation {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9-]{1,64}$");

    private Correlation() {}

    public static String accept(String received) {
        if (received != null && VALID.matcher(received).matches()) {
            return received;
        }
        return UUID.randomUUID().toString();
    }

    public static String current() {
        String id = MDC.get(MDC_KEY);
        if (id == null) {
            id = UUID.randomUUID().toString();
            MDC.put(MDC_KEY, id);
        }
        return id;
    }
}
