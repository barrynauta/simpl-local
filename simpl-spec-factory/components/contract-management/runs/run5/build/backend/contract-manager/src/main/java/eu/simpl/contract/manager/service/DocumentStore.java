package eu.simpl.contract.manager.service;

/** Object storage for Contract Clause documents (E4, D25). */
public interface DocumentStore {

    void put(String key, byte[] content, String mediaType);

    void delete(String key);
}
