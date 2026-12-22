package eu.europa.ec.simpl.domebridge.application;

/** Another replica took the work item over; the current try stops without writing anything. */
class LeaseLostException extends RuntimeException {

    LeaseLostException() {
        super("The lease of the work item was lost");
    }
}
