package eu.simpl.onboarding.common;

import java.io.IOException;

/** Raised while reading a request body that is larger than the limit (decision Q3). */
public class PayloadTooLargeException extends IOException {

    private static final long serialVersionUID = 1L;

    public PayloadTooLargeException(String message) {
        super(message);
    }
}
