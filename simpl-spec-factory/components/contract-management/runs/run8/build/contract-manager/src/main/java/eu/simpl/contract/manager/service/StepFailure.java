package eu.simpl.contract.manager.service;

/** A step of a multi-step flow failed; the detail is the fixed sentence the caller sees (D19, D27, D64). */
public class StepFailure extends RuntimeException {

    public StepFailure(String detail, Throwable cause) {
        super(detail, cause);
    }

    public String detail() {
        return getMessage();
    }
}
