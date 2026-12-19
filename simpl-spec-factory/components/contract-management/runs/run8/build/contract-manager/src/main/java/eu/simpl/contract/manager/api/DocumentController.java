package eu.simpl.contract.manager.api;

import static eu.simpl.contract.manager.config.ManagerConfiguration.BASE;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.manager.service.DocumentService;
import eu.simpl.contract.manager.store.ContractClauseDocument;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Contract Clause document upload (D25). */
@RestController
public class DocumentController {

    private final DocumentService documents;

    public DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @PostMapping(BASE + "/contractClauseDocuments")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam(name = "file", required = false) MultipartFile file) {
        if (file == null) {
            throw ApiException.badRequest("file", "A multipart part 'file' is required");
        }
        ContractClauseDocument document = documents.upload(file);
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("documentId", document.documentId().toString());
        answer.put("documentName", document.documentName());
        answer.put("mediaType", document.mediaType());
        answer.put("hash", document.hash());
        answer.put("hashAlgorithm", "SHA-256");
        answer.put("documentReference", BASE + "/contractClauseDocuments/" + document.documentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(answer);
    }
}
