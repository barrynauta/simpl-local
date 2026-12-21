package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.service.DocumentService;
import eu.simpl.contract.manager.store.DocumentStore.DocumentMetadata;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

/** Contract Clause document upload (D25, SIMPL-28846). */
@RestController
public class DocumentController {

    private final DocumentService documents;

    public DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @PostMapping("/contract/v1/contractClauseDocuments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> upload(jakarta.servlet.http.HttpServletRequest request) throws IOException {
        MultipartFile file =
                request instanceof MultipartHttpServletRequest multipart ? multipart.getFile("file") : null;
        if (file == null) {
            throw ApiException.badRequest("file", "is required");
        }
        DocumentMetadata d = documents.upload(file.getOriginalFilename(), file.getContentType(), file.getBytes());
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("documentId", d.documentId().toString());
        v.put("documentName", d.documentName());
        v.put("mediaType", d.mediaType());
        v.put("hash", d.hash());
        v.put("hashAlgorithm", "SHA-256");
        v.put("documentReference", "/contract/v1/contractClauseDocuments/" + d.documentId());
        return v;
    }
}
