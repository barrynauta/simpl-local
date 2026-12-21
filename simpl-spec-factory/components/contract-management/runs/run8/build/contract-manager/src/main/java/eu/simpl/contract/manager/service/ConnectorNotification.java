package eu.simpl.contract.manager.service;

/** Types of the connector notification (D13, D39, D40, D41). */
public enum ConnectorNotification {
    EXISTENCE_CHECK_COMPLETED,
    OFFER_CREATED,
    USAGE_CONTRACT_OFFER_SIGNED,
    USAGE_CONTRACT_SIGNED,
    USAGE_CONTRACT_CONFIRMED,
    VALIDATION_FAILED,
    NEGOTIATION_TERMINATED
}
