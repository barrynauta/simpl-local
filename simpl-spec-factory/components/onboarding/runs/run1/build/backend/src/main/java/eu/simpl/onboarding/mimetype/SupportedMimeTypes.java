package eu.simpl.onboarding.mimetype;

import java.util.List;

/** Well-known media types (IANA registry) offered as suggestions by GET /mimeTypes/supported. */
final class SupportedMimeTypes {

    static final List<String> VALUES = List.of(
            "application/gzip",
            "application/json",
            "application/ld+json",
            "application/msword",
            "application/octet-stream",
            "application/pdf",
            "application/pkcs7-mime",
            "application/pkcs7-signature",
            "application/pkix-cert",
            "application/rtf",
            "application/vc+jwt",
            "application/vc+ld+json",
            "application/vnd.ms-excel",
            "application/vnd.ms-powerpoint",
            "application/vnd.oasis.opendocument.presentation",
            "application/vnd.oasis.opendocument.spreadsheet",
            "application/vnd.oasis.opendocument.text",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/x-x509-ca-cert",
            "application/xml",
            "application/zip",
            "image/bmp",
            "image/gif",
            "image/jpeg",
            "image/png",
            "image/svg+xml",
            "image/tiff",
            "image/webp",
            "text/csv",
            "text/plain",
            "text/xml");

    private SupportedMimeTypes() {}
}
