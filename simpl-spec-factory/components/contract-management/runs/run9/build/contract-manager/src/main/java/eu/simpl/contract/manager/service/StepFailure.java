package eu.simpl.contract.manager.service;

/** A dependency step of a flow failed; the detail is the sentence the caller sees (D19, D64). */
public class StepFailure extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public StepFailure(String detail, Throwable cause) {
        super(detail, cause);
    }
}
