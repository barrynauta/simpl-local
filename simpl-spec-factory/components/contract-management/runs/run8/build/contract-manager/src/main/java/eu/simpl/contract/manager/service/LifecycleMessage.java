package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.LifecycleAction;
import java.util.UUID;

/**
 * An inbound lifecycle message (D22, D44).
 *
 * @param messageId message id
 * @param action action
 * @param reason reason, may be null
 * @param senderId sending participant
 */
public record LifecycleMessage(UUID messageId, LifecycleAction action, String reason, String senderId) {}
