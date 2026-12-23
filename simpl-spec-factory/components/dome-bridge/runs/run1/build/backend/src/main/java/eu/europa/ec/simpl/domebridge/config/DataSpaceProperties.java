package eu.europa.ec.simpl.domebridge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Identity of the data space this Bridge serves, first part of the external reference (D15). */
@ConfigurationProperties("data-space")
public record DataSpaceProperties(String id) {}
