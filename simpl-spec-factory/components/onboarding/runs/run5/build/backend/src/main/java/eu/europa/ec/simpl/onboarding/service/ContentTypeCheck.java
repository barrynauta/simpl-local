package eu.europa.ec.simpl.onboarding.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.mime.MediaType;
import org.apache.tika.mime.MediaTypeRegistry;
import org.apache.tika.mime.MimeTypes;
import org.apache.tika.parser.ParseContext;

/**
 * Checks uploaded content against the slot's declared MIME type for every type (threat model T3, R16). PDF, PNG and
 * JPEG need their exact signature. For other types the content is detected with Tika and refused only when it is
 * clearly something else: binary content in a text slot, text in a binary slot, or a different known format.
 * Content Tika cannot identify passes, so an unusual but valid file is never refused.
 */
final class ContentTypeCheck {

    private static final MimeTypes TYPES = MimeTypes.getDefaultMimeTypes();
    private static final MediaTypeRegistry REGISTRY = TYPES.getMediaTypeRegistry();
    private static final MediaType ZIP = MediaType.application("zip");
    private static final MediaType OOXML = MediaType.application("x-tika-ooxml");
    private static final MediaType OLE = MediaType.application("x-tika-msoffice");

    private ContentTypeCheck() {}

    static boolean matches(String declared, byte[] content) {
        if (declared == null || declared.isBlank()) {
            return true;
        }
        MediaType want = MediaType.parse(declared.trim().toLowerCase(Locale.ROOT));
        if (want == null) {
            return true;
        }
        want = REGISTRY.normalize(want.getBaseType());
        switch (want.toString()) {
            case "application/pdf":
                return startsWith(content, "%PDF-".getBytes(StandardCharsets.US_ASCII));
            case "image/png":
                return startsWith(content, new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});
            case "image/jpeg":
            case "image/jpg":
                return startsWith(content, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
            default:
                break;
        }
        MediaType got = detect(content);
        if (got == null) {
            return true;
        }
        if (related(got, want)) {
            return true;
        }
        if (isText(want)) {
            return isText(got);
        }
        if (isText(got)) {
            return false;
        }
        if (MediaType.OCTET_STREAM.equals(got)) {
            return true;
        }
        if (related(want, ZIP) || related(want, OOXML)) {
            return related(got, ZIP) || got.equals(OOXML);
        }
        if (related(want, OLE)) {
            return got.equals(OLE);
        }
        return false;
    }

    private static MediaType detect(byte[] content) {
        if (content == null || content.length == 0) {
            return null;
        }
        try (TikaInputStream in = TikaInputStream.get(content)) {
            return REGISTRY.normalize(
                    TYPES.detect(in, new Metadata(), new ParseContext()).getBaseType());
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static boolean related(MediaType a, MediaType b) {
        return a.equals(b) || REGISTRY.isSpecializationOf(a, b) || REGISTRY.isSpecializationOf(b, a);
    }

    private static boolean isText(MediaType t) {
        String s = t.toString();
        return t.getType().equals("text")
                || s.endsWith("+json")
                || s.endsWith("+xml")
                || s.equals("application/json")
                || s.equals("application/xml")
                || s.equals("application/x-yaml")
                || s.equals("application/yaml")
                || REGISTRY.isSpecializationOf(t, MediaType.TEXT_PLAIN);
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        if (content == null || content.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (content[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
