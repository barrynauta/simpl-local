package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.UserRecord;
import java.util.UUID;

/** The Users and Roles operations that disable a Tier 1 account (I13). */
public interface UsersRolesClient {

    UserRecord getUserById(UUID userId);

    /** Writes the user back whole with enabled false (updateUserById replaces the user). */
    void updateUserById(UUID userId, UserRecord user, boolean enabled);
}
