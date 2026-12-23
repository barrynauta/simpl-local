package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.config.DomeProperties.Environment;
import okhttp3.HttpUrl;

/** The TMF620 v4 addresses of a DOME environment. Links are always built here, never taken from DOME (D10). */
final class DomeUrls {

    private static final String OFFERINGS = "tmf-api/productCatalogManagement/v4/productOffering";

    private DomeUrls() {}

    static HttpUrl offerings(Environment environment) {
        return HttpUrl.get(environment.baseUrl())
                .newBuilder()
                .addPathSegments(OFFERINGS)
                .build();
    }

    /** The address of one DOME offering. */
    static HttpUrl offering(Environment environment, String domeOfferingId) {
        return offerings(environment)
                .newBuilder()
                .addPathSegment(domeOfferingId)
                .build();
    }
}
