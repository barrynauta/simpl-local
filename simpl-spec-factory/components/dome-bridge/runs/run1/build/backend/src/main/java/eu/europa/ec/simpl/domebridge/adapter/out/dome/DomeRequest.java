package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import java.util.Map;
import okhttp3.HttpUrl;

/** One HTTP call to DOME. The headers can hold a credential, so toString leaves them out. */
record DomeRequest(Operation operation, String method, HttpUrl url, Map<String, String> headers, Body body) {

    /** What the call does; the label is used in metrics. */
    enum Operation {
        SEARCH("search"),
        LOOK_UP("lookup"),
        CREATE("create"),
        PATCH("patch"),
        RETIRE("retire"),
        TOKEN("token");

        private final String label;

        Operation(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    /** Media type and content of a request body. */
    record Body(String mediaType, String content) {}

    @Override
    public String toString() {
        return operation + " " + method + " " + url;
    }
}
