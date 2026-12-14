package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.util.Optional;
import java.util.UUID;
import tools.jackson.databind.node.ObjectNode;

/** Users and Roles with the scope user:disable (I13, M1, A27). */
public interface UsersRolesClient {

    /** getUserById; empty for 404. */
    Optional<ObjectNode> user(UUID userId, String operatorId, Deadline deadline);

    /** updateUserById with the user as read and enabled false; true when accepted. */
    boolean disable(UUID userId, ObjectNode userAsRead, String operatorId, Deadline deadline);
}
