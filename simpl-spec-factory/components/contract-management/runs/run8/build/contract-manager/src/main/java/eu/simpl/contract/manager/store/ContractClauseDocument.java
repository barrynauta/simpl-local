package eu.simpl.contract.manager.store;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadata of a Contract Clause document (D25).
 *
 * @param documentId new UUID per upload
 * @param documentName file name of the part
 * @param mediaType detected media type
 * @param hash SHA-256 hex of the bytes
 * @param sizeBytes size
 * @param objectKey key in object storage
 * @param createdDate upload time
 */
public record ContractClauseDocument(
        UUID documentId,
        String documentName,
        String mediaType,
        String hash,
        long sizeBytes,
        String objectKey,
        Instant createdDate) {}
