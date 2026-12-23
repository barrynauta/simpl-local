package eu.europa.ec.simpl.domebridge.application.port;

import eu.europa.ec.simpl.domebridge.config.DomeProperties.Environment;
import eu.europa.ec.simpl.domebridge.domain.DomeOffering;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.SearchCriteria;
import java.util.List;
import java.util.Optional;

/** The DOME Product Catalogue. Every method can throw a {@link DomeException}. */
public interface DomeCatalogue {

    /** One page of DOME offerings and the total DOME reports. */
    record Page(List<DomeOffering> offerings, long total) {}

    /** Who asks for a token; calls inside a request and background work never share a circuit. */
    enum Caller {
        REQUEST,
        WORK_ITEM
    }

    /** The address of a DOME offering, built by the Bridge (D10). */
    String linkTo(Environment environment, String domeOfferingId);

    /** Searches DOME, with one retry on a technical error (DOME-R25). */
    Page search(Environment environment, SearchCriteria criteria, DomeSchema searchSchema);

    /** Finds the DOME offering of an AI service that is not retired, by the external reference (D15). */
    Optional<String> lookUp(Environment environment, String aiServiceId);

    /** Asks the token endpoint of the environment for an access token (D4). */
    String requestToken(Environment environment, DomeCredentials credentials, Caller caller);

    /** Creates a DOME offering and returns its id. */
    String create(Environment environment, String accessToken, String aiServiceId, String payload);

    /** Patches a DOME offering. */
    void patch(Environment environment, String accessToken, String domeOfferingId, String payload);

    /** Sets the lifecycle status of a DOME offering to retired (A6). */
    void retire(Environment environment, String accessToken, String domeOfferingId);
}
