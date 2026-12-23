package eu.europa.ec.simpl.domebridge.config;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** The secret store of the agent (AD-08, D5). */
@ConfigurationProperties("openbao")
public record OpenBaoProperties(
        URI url,
        String token,
        @DefaultValue("secret") String mount,
        @DefaultValue("dome-bridge/") String pathPrefix) {

    @Override
    public String toString() {
        return "OpenBaoProperties[url=" + url + ", mount=" + mount + ", pathPrefix=" + pathPrefix + "]";
    }
}
