package eu.simpl.contract.manager.web;

import static eu.simpl.contract.manager.config.ManagerConfig.BASE;

import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.Params;
import eu.simpl.contract.manager.service.DocumentService;
import java.io.IOException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** POST /contractClauseDocuments (D25). */
@RestController
public class DocumentController {
    private final DocumentService documents;

    public DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @PostMapping(BASE + "/contractClauseDocuments")
    public ResponseEntity<Object> upload(@RequestPart(name = "file", required = false) MultipartFile file)
            throws IOException {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("file", "A non-empty part 'file' is required.");
        }
        if (file.getSize() > DocumentService.MAX_BYTES) {
            throw new ApiException(
                    eu.simpl.contract.common.web.ProblemType.PAYLOAD_TOO_LARGE,
                    eu.simpl.contract.common.web.Messages.TOO_LARGE);
        }
        return Params.json(
                201, documents.upload(file.getOriginalFilename(), file.getContentType(), file.getBytes(), BASE));
    }
}
