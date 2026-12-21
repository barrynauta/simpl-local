package eu.simpl.contract.manager.service;

import java.util.UUID;

/**
 * The usage contract offer received on the Consumer side (D12).
 *
 * @param contractNegotiationId negotiation
 * @param humanReadable human-readable version
 * @param hash offer hash
 * @param assetId resource
 * @param providerId Provider
 * @param consumerId Consumer
 * @param contractAgreementId agreement
 * @param resourceName display name
 * @param providerName display name
 * @param consumerName display name
 */
public record ReceivedOffer(
        String contractNegotiationId,
        String humanReadable,
        String hash,
        String assetId,
        String providerId,
        String consumerId,
        UUID contractAgreementId,
        String resourceName,
        String providerName,
        String consumerName) {}
