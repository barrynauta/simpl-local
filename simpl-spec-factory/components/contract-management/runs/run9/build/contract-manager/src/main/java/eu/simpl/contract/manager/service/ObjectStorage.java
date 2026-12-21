package eu.simpl.contract.manager.service;

/** Object storage for Contract Clause documents (E4: MinIO). */
public interface ObjectStorage {

    /** @throws RuntimeException when the object cannot be stored */
    void put(String key, byte[] content, String mediaType);

    void delete(String key);
}
