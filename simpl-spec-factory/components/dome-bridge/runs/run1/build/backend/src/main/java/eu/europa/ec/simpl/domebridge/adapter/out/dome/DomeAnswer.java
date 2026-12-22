package eu.europa.ec.simpl.domebridge.adapter.out.dome;

/** Status, body and total count header of an answer of DOME. */
record DomeAnswer(int status, String body, String totalCount) {

    boolean isSuccessful() {
        return status >= 200 && status < 300;
    }
}
