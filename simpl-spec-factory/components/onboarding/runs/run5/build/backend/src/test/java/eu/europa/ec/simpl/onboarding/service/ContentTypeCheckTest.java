package eu.europa.ec.simpl.onboarding.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

class ContentTypeCheckTest {

    static final byte[] PDF = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};
    static final byte[] GIF = "GIF89a\u0001\u0000\u0001\u0000".getBytes(StandardCharsets.ISO_8859_1);
    static final byte[] TEXT = "Plain statutes text, line one.\nLine two.\n".getBytes(StandardCharsets.UTF_8);

    static byte[] zip() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            z.putNextEntry(new ZipEntry("a.txt"));
            z.write(TEXT);
            z.closeEntry();
        }
        return out.toByteArray();
    }

    @Test
    void signatureTypes() {
        assertThat(ContentTypeCheck.matches("application/pdf", PDF)).isTrue();
        assertThat(ContentTypeCheck.matches("application/pdf", TEXT)).isFalse();
        assertThat(ContentTypeCheck.matches("image/png", PNG)).isTrue();
        assertThat(ContentTypeCheck.matches("image/png", PDF)).isFalse();
        assertThat(ContentTypeCheck.matches("image/jpeg", PNG)).isFalse();
    }

    @Test
    void textTypes() {
        assertThat(ContentTypeCheck.matches("text/plain", TEXT)).isTrue();
        assertThat(ContentTypeCheck.matches("text/csv", "a,b\n1,2\n".getBytes()))
                .isTrue();
        assertThat(ContentTypeCheck.matches("application/json", "{\"a\":1}".getBytes()))
                .isTrue();
        assertThat(ContentTypeCheck.matches("application/xml", "<?xml version=\"1.0\"?><a/>".getBytes()))
                .isTrue();
        assertThat(ContentTypeCheck.matches("text/plain", PDF)).isFalse();
        assertThat(ContentTypeCheck.matches("text/plain", PNG)).isFalse();
    }

    @Test
    void otherBinaryTypes() throws IOException {
        assertThat(ContentTypeCheck.matches("image/gif", GIF)).isTrue();
        assertThat(ContentTypeCheck.matches("image/gif", PDF)).isFalse();
        assertThat(ContentTypeCheck.matches("image/gif", TEXT)).isFalse();
        assertThat(ContentTypeCheck.matches("application/zip", zip())).isTrue();
        assertThat(ContentTypeCheck.matches(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document", zip()))
                .isTrue();
        assertThat(ContentTypeCheck.matches("application/x-unknown-format", new byte[] {1, 2, 3, (byte) 200}))
                .isTrue();
        assertThat(ContentTypeCheck.matches(null, PDF)).isTrue();
    }
}
