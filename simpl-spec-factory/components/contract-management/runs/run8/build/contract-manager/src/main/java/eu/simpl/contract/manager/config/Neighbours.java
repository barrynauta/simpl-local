package eu.simpl.contract.manager.config;

import eu.simpl.contract.common.Neighbour;

/**
 * The neighbours of the Contract Manager (E6, D35 names).
 *
 * @param connector connector
 * @param vcIssuer VC Issuer
 * @param signer Signer Service
 * @param wallet wallet
 * @param counterparty counter-party
 * @param consent Consent Management
 * @param participants participant directory
 * @param contractUi Contract UI backend
 */
public record Neighbours(
        Neighbour connector,
        Neighbour vcIssuer,
        Neighbour signer,
        Neighbour wallet,
        Neighbour counterparty,
        Neighbour consent,
        Neighbour participants,
        Neighbour contractUi) {}
