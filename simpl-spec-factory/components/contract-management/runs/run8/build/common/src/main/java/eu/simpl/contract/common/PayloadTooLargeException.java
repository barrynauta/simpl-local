package eu.simpl.contract.common;

import java.io.IOException;

/** Raised while reading a body that exceeds the limit of its operation (D31). */
public class PayloadTooLargeException extends IOException {
    public PayloadTooLargeException(String message) {
        super(message);
    }
}
