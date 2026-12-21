package eu.simpl.contract.common.web;

import java.io.IOException;

/** Thrown by the size-limited request stream when a body passes its limit (D31). */
public class PayloadTooLargeException extends IOException {

    private static final long serialVersionUID = 1L;

    public PayloadTooLargeException() {
        super("Request body too large");
    }
}
