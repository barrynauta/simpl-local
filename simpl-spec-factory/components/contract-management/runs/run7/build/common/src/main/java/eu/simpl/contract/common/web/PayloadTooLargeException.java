package eu.simpl.contract.common.web;

import java.io.IOException;

/** Raised while reading a body that is longer than its limit (D31). */
public class PayloadTooLargeException extends IOException {
    public PayloadTooLargeException() {
        super(Messages.TOO_LARGE);
    }
}
