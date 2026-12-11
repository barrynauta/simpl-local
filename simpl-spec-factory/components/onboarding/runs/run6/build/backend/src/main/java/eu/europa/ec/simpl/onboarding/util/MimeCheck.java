package eu.europa.ec.simpl.onboarding.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.apache.tika.Tika;
import org.apache.tika.mime.MediaType;
import org.apache.tika.mime.MediaTypeRegistry;
import org.apache.tika.mime.MimeTypeException;
import org.apache.tika.mime.MimeTypes;
import org.springframework.stereotype.Component;

/** MIME knowledge from Apache Tika: the supported list, and whether content matches a declared type (D11). */
@Component
public class MimeCheck {

    private final MimeTypes types = MimeTypes.getDefaultMimeTypes();
    private final MediaTypeRegistry registry = types.getMediaTypeRegistry();
    private final Tika tika = new Tika(types);
    private final List<String> supported;

    public MimeCheck() {
        supported =
                registry.getTypes().stream().map(MediaType::toString).sorted().toList();
    }

    /** All MIME types Tika knows, filtered by a case-insensitive substring. */
    public List<String> supported(String search) {
        if (search == null || search.isBlank()) {
            return supported;
        }
        String s = search.toLowerCase(Locale.ROOT);
        return supported.stream().filter(t -> t.contains(s)).toList();
    }

    /** True when Tika knows the type, directly or as an alias. */
    public boolean isSupported(String value) {
        if (value == null) {
            return false;
        }
        MediaType mt = MediaType.parse(value.trim());
        if (mt == null) {
            return false;
        }
        return registry.getTypes().contains(registry.normalize(mt))
                || registry.getTypes().contains(mt);
    }

    /**
     * Whether the content fits the expected type. Types with a magic signature (PDF, PNG, JPEG and many more) must be
     * detected as that type or a specialisation of it. Types Tika cannot recognise by content are accepted when Tika
     * finds nothing more specific than plain text or octet-stream.
     */
    public boolean matches(byte[] content, String filename, String expected) {
        if (expected == null) {
            return true;
        }
        MediaType want = MediaType.parse(expected.trim());
        if (want == null) {
            return true;
        }
        want = registry.normalize(want);
        String detected;
        try {
            detected = tika.detect(new ByteArrayInputStream(content), filename);
        } catch (IOException e) {
            return false;
        }
        MediaType got = registry.normalize(MediaType.parse(detected));
        if (got.equals(want) || registry.isSpecializationOf(got, want)) {
            return true;
        }
        boolean generic = got.equals(MediaType.OCTET_STREAM) || got.equals(MediaType.TEXT_PLAIN);
        return generic && !hasMagic(want) && (got.equals(MediaType.OCTET_STREAM) || isTextual(want));
    }

    private boolean hasMagic(MediaType type) {
        try {
            return types.forName(type.toString()).hasMagic();
        } catch (MimeTypeException e) {
            return false;
        }
    }

    private boolean isTextual(MediaType type) {
        return type.getType().equals("text")
                || registry.isSpecializationOf(type, MediaType.TEXT_PLAIN)
                || type.getSubtype().endsWith("json")
                || type.getSubtype().endsWith("xml");
    }
}
