package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.config.CmProperties;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketVersioningArgs;
import io.minio.messages.VersioningConfiguration;
import java.io.ByteArrayInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** MinIO bucket 'contract-clause-documents', versioned (Q4); created on first use. */
@Component
public class MinioDocumentStore implements DocumentStore {

    private static final Logger LOG = LoggerFactory.getLogger(MinioDocumentStore.class);

    private final MinioClient client;
    private final String bucket;
    private volatile boolean ready;

    public MinioDocumentStore(
            CmProperties props,
            @Value("${minio.url}") String url,
            @Value("${minio.access-key}") String accessKey,
            @Value("${minio.secret-key}") String secretKey) {
        this.client = MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey, secretKey)
                .build();
        this.bucket = props.documentBucket();
    }

    @Override
    public void put(String key, byte[] content, String mediaType) {
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(key).stream(
                            new ByteArrayInputStream(content), (long) content.length, -1L)
                    .contentType(mediaType)
                    .build());
        } catch (Exception e) {
            throw new DocumentStoreException("Object storage refused the document", e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.removeObject(
                    RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception e) {
            LOG.atError().setCause(e).log("Stored document could not be removed after a failed upload");
        }
    }

    void ensureBucket() throws Exception {
        if (ready) {
            return;
        }
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
        client.setBucketVersioning(SetBucketVersioningArgs.builder()
                .bucket(bucket)
                .config(new VersioningConfiguration(VersioningConfiguration.Status.ENABLED, null, null, null))
                .build());
        ready = true;
    }

    /** Object storage failed. */
    public static class DocumentStoreException extends RuntimeException {
        public DocumentStoreException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
