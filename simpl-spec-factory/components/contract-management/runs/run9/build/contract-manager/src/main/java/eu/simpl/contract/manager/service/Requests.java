package eu.simpl.contract.manager.service;

/** Validated inputs of the connector-facing operations. */
public final class Requests {

    private Requests() {}

    /** Body of the existence check (D11). */
    public record ExistenceCheck(
            String consumerId,
            String assetId,
            String contractAgreementId,
            String contractDefinitionId,
            String providerId) {}

    /** ContractAgreementCreate (D12, D38). */
    public record CreateOffer(
            String contractNegotiationId,
            String assetId,
            String providerId,
            String consumerId,
            String contractOfferId,
            String resourceName,
            String providerName,
            String consumerName,
            String humanReadable,
            String hash) {}

    /** ContractOffer received on the Consumer side (D12). */
    public record ReceivedOffer(
            String humanReadable,
            String hash,
            String assetId,
            String providerId,
            String consumerId,
            String contractAgreementId,
            String resourceName,
            String providerName,
            String consumerName) {}
}
