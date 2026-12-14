package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveResourceDescriptionSummary;
import java.util.UUID;

/** The Catalogue count operation (I8). */
public interface CatalogueClient {

    ActiveResourceDescriptionSummary getActiveResourceDescriptionSummary(UUID participantId);
}
