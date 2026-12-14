package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.util.UUID;

/** The Catalogue count of active resource descriptions (I8). */
public interface CatalogueClient {

    /** The count, or null when no answer 200 with a valid body came (C5). */
    Integer activeResourceDescriptions(UUID participantId, Deadline deadline);
}
