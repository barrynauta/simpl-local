package eu.europa.ec.simpl.onboarding.repo;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Reads and writes document content apart from the entity, so lists never load files. */
@Repository
public class DocumentContentStore {

    private final JdbcTemplate jdbc;
    private final EntityManager em;

    public DocumentContentStore(JdbcTemplate jdbc, EntityManager em) {
        this.jdbc = jdbc;
        this.em = em;
    }

    public byte[] read(UUID documentId) {
        List<byte[]> rows =
                jdbc.query("select content from request_document where id = ?", (rs, i) -> rs.getBytes(1), documentId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Writes the content; flushes pending entity changes first so the row exists. */
    public void write(UUID documentId, byte[] content) {
        em.flush();
        jdbc.update("update request_document set content = ? where id = ?", content, documentId);
    }
}
