package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

/** Contract clause document upload (D25). */
class DocumentIT extends AbstractIT {

    private static final String BOUNDARY = "----it-boundary";

    private Http.Response upload(String name, String contentType, byte[] content, String token) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String head = "--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name
                + "\"\r\nContent-Type: " + contentType + "\r\n\r\n";
        out.writeBytes(head.getBytes(StandardCharsets.UTF_8));
        out.writeBytes(content);
        out.writeBytes(("\r\n--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return http.post(BASE + "/contractClauseDocuments")
                .bearer(token)
                .raw("multipart/form-data; boundary=" + BOUNDARY, out.toByteArray())
                .send();
    }

    static byte[] docx() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write(("<?xml version=\"1.0\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/"
                            + "content-types\"><Override PartName=\"/word/document.xml\" ContentType=\"application/"
                            + "vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>")
                    .getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<w:document xmlns:w=\"x\"/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    @Test
    void acceptedTypes() throws Exception {
        Http.Response text = upload("clause.txt", "text/plain", "Clause one.".getBytes(), TestTokens.writer());
        assertThat(text.status()).as(text.toString()).isEqualTo(201);
        assertThat(text.field("mediaType")).startsWith("text/plain");
        assertThat(text.field("hash")).hasSize(64);
        Http.Response pdf = upload(
                "clause.pdf",
                "application/pdf",
                "%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF".getBytes(),
                TestTokens.writer());
        assertThat(pdf.status()).as(pdf.toString()).isEqualTo(201);
        Http.Response word = upload(
                "clause.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docx(),
                TestTokens.writer());
        assertThat(word.status()).as(word.toString()).isEqualTo(201);
        assertThat(word.field("mediaType")).contains("wordprocessingml");
    }

    @Test
    void refusals() {
        assertThat(upload("a.txt", "text/plain", "x".getBytes(), TestTokens.reader())
                        .status())
                .isEqualTo(403);
        assertThat(upload("a.txt", "text/plain", new byte[0], TestTokens.writer())
                        .status())
                .isEqualTo(400);
        assertThat(upload(
                                "a.exe",
                                "application/octet-stream",
                                new byte[] {0x4d, 0x5a, 0, 0, 1, 2, 3},
                                TestTokens.writer())
                        .status())
                .isEqualTo(415);
        assertThat(upload("a.zip", "application/zip", zipWithout(), TestTokens.writer())
                        .status())
                .isEqualTo(415);
        assertThat(upload("a.html", "text/html", "<html><body>x</body></html>".getBytes(), TestTokens.writer())
                        .status())
                .isEqualTo(415);
        byte[] big = new byte[10 * 1024 * 1024 + 10];
        java.util.Arrays.fill(big, (byte) 'a');
        assertThat(upload("big.txt", "text/plain", big, TestTokens.writer()).status())
                .isEqualTo(413);
        assertThat(http.post(BASE + "/contractClauseDocuments")
                        .bearer(TestTokens.writer())
                        .raw("multipart/form-data; boundary=" + BOUNDARY, ("--" + BOUNDARY + "--\r\n").getBytes())
                        .send()
                        .status())
                .isEqualTo(400);
    }

    @Test
    void storageDownIsAServerError() {
        Infrastructure.MINIO
                .getDockerClient()
                .pauseContainerCmd(Infrastructure.MINIO.getContainerId())
                .exec();
        try {
            Http.Response r = upload("c.txt", "text/plain", "Clause".getBytes(), TestTokens.writer());
            assertThat(r.status()).isEqualTo(500);
            assertThat(r.field("detail")).contains("unavailable");
        } finally {
            Infrastructure.MINIO
                    .getDockerClient()
                    .unpauseContainerCmd(Infrastructure.MINIO.getContainerId())
                    .exec();
        }
    }

    private static byte[] zipWithout() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
                zip.putNextEntry(new ZipEntry("readme.txt"));
                zip.write("x".getBytes());
                zip.closeEntry();
            }
            return bytes.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
