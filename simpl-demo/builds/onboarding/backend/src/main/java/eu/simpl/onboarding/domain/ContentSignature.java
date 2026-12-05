package eu.simpl.onboarding.domain;

import java.util.Locale;
import java.util.Map;

/** File signature check for uploaded content (D11): PDF, PNG and JPEG are checked, other types only by size. */
public final class ContentSignature {

    private static final Map<String, byte[]> SIGNATURES = Map.of(
            "application/pdf", new byte[] {'%', 'P', 'D', 'F', '-'},
            "image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A},
            "image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

    private ContentSignature() {}

    /** True when the content matches the signature of the mime type, or the type has no checked signature. */
    public static boolean matches(String mimeType, byte[] content) {
        if (mimeType == null) {
            return true;
        }
        byte[] signature = SIGNATURES.get(mimeType.toLowerCase(Locale.ROOT));
        if (signature == null) {
            return true;
        }
        if (content.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (content[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
