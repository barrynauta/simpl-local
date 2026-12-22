package eu.europa.ec.simpl.domebridge.application.port;

import eu.europa.ec.simpl.domebridge.domain.Offering;
import java.util.List;
import java.util.Optional;

/** Store of the offering records. */
public interface OfferingRepository {

    Optional<Offering> find(String aiServiceId);

    /** Reads a record and locks it until the transaction ends. */
    Optional<Offering> findForUpdate(String aiServiceId);

    /** Stores a new record; false when the AI service has one. */
    boolean insert(Offering offering);

    void update(Offering offering);

    /** Reads and locks every record that is not WITHDRAWN, in the order of the ids. */
    List<Offering> findNotWithdrawnForUpdate();
}
