package eu.europa.ec.simpl.domebridge.config;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Where the Schema Manager is and which service account the Bridge uses to call it (D13). */
@ConfigurationProperties("schema-manager")
public record SchemaManagerProperties(
        URI baseUrl,
        URI tokenUrl,
        String clientId,
        String clientSecret,
        @DefaultValue("300") int versionCheckSeconds) {

    @Override
    public String toString() {
        return "SchemaManagerProperties[baseUrl=" + baseUrl + ", clientId=" + clientId + "]";
    }
}
