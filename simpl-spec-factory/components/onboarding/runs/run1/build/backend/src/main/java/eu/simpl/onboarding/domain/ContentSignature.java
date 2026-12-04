package eu.simpl.onboarding.domain;

import java.util.Map;

/**
 * Checks that uploaded content matches the declared mime type for the types with a well-known signature
 * (decision D11): application/pdf, image/png and image/jpeg. Other types are accepted on size alone.
 */
public final class ContentSignature {

    private static final Map<String, byte[]> SIGNATURES = Map.of(
            "application/pdf", new byte[] {'%', 'P', 'D', 'F', '-'},
            "image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A},
            "image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

    private ContentSignature() {}

    /**
     * Tells whether the content fits the mime type.
     *
     * @param mimeType the mime type value of the document slot
     * @param content the decoded content
     * @return true when the type has no known signature or the first bytes match it
     */
    public static boolean matches(String mimeType, byte[] content) {
        if (mimeType == null) {
            return true;
        }
        byte[] signature = SIGNATURES.get(mimeType.trim().toLowerCase(java.util.Locale.ROOT));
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
