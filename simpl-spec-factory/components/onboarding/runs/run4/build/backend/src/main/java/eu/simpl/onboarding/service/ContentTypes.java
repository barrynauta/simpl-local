package eu.simpl.onboarding.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import org.apache.tika.Tika;
import org.apache.tika.mime.MediaType;
import org.apache.tika.mime.MediaTypeRegistry;
import org.apache.tika.mime.MimeTypes;

/**
 * MIME types through Apache Tika (REUSE-02, standard format detection): the list of supported values and the
 * check that uploaded content matches the slot's type for every type (threat model T3, upstream R16).
 */
public final class ContentTypes {

    private static final Tika TIKA = new Tika();
    private static final MediaTypeRegistry REGISTRY = MimeTypes.getDefaultMimeTypes().getMediaTypeRegistry();
    private static final Set<String> SUPPORTED = new TreeSet<>();

    static {
        for (MediaType t : REGISTRY.getTypes()) {
            SUPPORTED.add(t.getBaseType().toString());
        }
        for (MediaType t : REGISTRY.getTypes()) {
            for (MediaType alias : REGISTRY.getAliases(t)) {
                SUPPORTED.add(alias.getBaseType().toString());
            }
        }
    }

    private ContentTypes() {
    }

    public static boolean isSupported(String value) {
        return value != null && SUPPORTED.contains(value.trim().toLowerCase(Locale.ROOT));
    }

    public static List<String> supported(String search) {
        String s = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return SUPPORTED.stream().filter(v -> v.contains(s)).toList();
    }

    /** True when the content's detected type is the declared type, a specialisation of it or its parent. */
    public static boolean matches(byte[] content, String declared) {
        if (declared == null) {
            return true;
        }
        MediaType want = MediaType.parse(declared.trim().toLowerCase(Locale.ROOT));
        if (want == null) {
            return false;
        }
        want = REGISTRY.normalize(want).getBaseType();
        if (want.equals(MediaType.OCTET_STREAM)) {
            return true;
        }
        MediaType got = MediaType.parse(TIKA.detect(content));
        if (got == null) {
            return false;
        }
        got = REGISTRY.normalize(got).getBaseType();
        if (got.equals(want) || REGISTRY.isSpecializationOf(want, got) || REGISTRY.isSpecializationOf(got, want)) {
            return true;
        }
        // Plain text content: any text-based declared type (csv, json, xml, markdown, ...) is accepted.
        return got.equals(MediaType.TEXT_PLAIN) && isTextual(want);
    }

    private static boolean isTextual(MediaType t) {
        return "text".equals(t.getType()) || REGISTRY.isSpecializationOf(t, MediaType.TEXT_PLAIN)
                || t.getSubtype().endsWith("+json") || t.getSubtype().endsWith("+xml")
                || t.getSubtype().equals("json") || t.getSubtype().equals("xml");
    }
}
