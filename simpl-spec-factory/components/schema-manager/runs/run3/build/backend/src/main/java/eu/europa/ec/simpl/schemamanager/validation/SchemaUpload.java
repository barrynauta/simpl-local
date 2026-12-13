package eu.europa.ec.simpl.schemamanager.validation;

/**
 * An uploaded schema definition file.
 *
 * @param fileName original file name sent by the client
 * @param declaredContentType content type of the multipart part, may be null
 * @param content file bytes
 */
public record SchemaUpload(String fileName, String declaredContentType, byte[] content) {

    public SchemaUpload {
        content = content == null ? new byte[0] : content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SchemaUpload that
                && java.util.Objects.equals(fileName, that.fileName)
                && java.util.Objects.equals(declaredContentType, that.declaredContentType)
                && java.util.Arrays.equals(content, that.content);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(fileName, declaredContentType, java.util.Arrays.hashCode(content));
    }

    @Override
    public String toString() {
        return "SchemaUpload[fileName=" + fileName + ", size=" + content.length + "]";
    }
}
