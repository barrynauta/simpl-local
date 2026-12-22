package eu.europa.ec.simpl.domebridge.application.port;

/** The machine credential of the data space. It is never logged: toString hides it. */
public record DomeCredentials(String clientId, String clientSecret) {

    @Override
    public String toString() {
        return "DomeCredentials[hidden]";
    }
}
