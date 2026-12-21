package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.NeighbourException;

/** The fixed problem details of dependency failures (D19, D27, D64). */
public final class Details {

    public static final String WALLET_UNAVAILABLE = "Secure storage location unavailable";
    public static final String WALLET_FULL = "Secure storage location is full";
    public static final String WALLET_CORRUPTED = "Secure storage location is corrupted";
    public static final String VC_ISSUER = "VC Issuer unavailable";
    public static final String SIGNER = "Signer Service unavailable";
    public static final String CONNECTOR = "Connector unavailable";
    public static final String COUNTERPARTY = "Counter-party unavailable";
    public static final String CONTRACT_UI = "Contract UI backend unavailable";
    public static final String DOCUMENT_STORAGE = "Document storage unavailable";

    private Details() {}

    /** D19: unreachable, timeout, breaker open or 503 is 'unavailable', 507 is 'full', the rest 'corrupted'. */
    public static String wallet(NeighbourException e) {
        if (e == null) {
            return WALLET_CORRUPTED;
        }
        return switch (e.reason()) {
            case BREAKER_OPEN, TIMEOUT, CONNECTION -> WALLET_UNAVAILABLE;
            case SERVER_ERROR -> wallet(e.status());
        };
    }

    public static String wallet(int status) {
        if (status == 503) {
            return WALLET_UNAVAILABLE;
        }
        if (status == 507) {
            return WALLET_FULL;
        }
        return WALLET_CORRUPTED;
    }
}
