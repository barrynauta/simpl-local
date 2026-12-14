package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.persistence.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.service.MimeTypeService;
import eu.europa.ec.simpl.onboarding.service.Paging;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The managed MIME type list (SIMPL-5114, SIMPL-5115). */
@RestController
@RequestMapping("/v1/mimeTypes")
public class MimeTypeController {

    private final MimeTypeService service;
    private final ApiMapper mapper;

    public MimeTypeController(MimeTypeService service, ApiMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    public Dtos.MimeTypePage list(
            Caller caller,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) List<String> sort) {
        Page<MimeTypeEntity> result =
                service.list(Paging.of(page, size, sort, MimeTypeService.SORT_FIELDS, MimeTypeService.defaultSort()));
        return new Dtos.MimeTypePage(
                result.getContent().stream().map(mapper::mime).toList(),
                new Dtos.PageMetadata(
                        result.getSize(), result.getNumber(), result.getTotalElements(), result.getTotalPages()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.MimeType create(Caller caller, @RequestBody(required = false) Dtos.MimeTypeRef body) {
        return mapper.mime(service.create(body));
    }

    @GetMapping("/supported")
    public List<String> supported(Caller caller, @RequestParam(required = false) String search) {
        return service.supported(search);
    }

    /** The OpenAPI declares only GET on /mimeTypes/supported; other methods answer 405, not a UUID error. */
    @RequestMapping(
            path = "/supported",
            method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE})
    public ResponseEntity<Void> supportedOtherMethods(jakarta.servlet.http.HttpServletRequest request)
            throws HttpRequestMethodNotSupportedException {
        throw new HttpRequestMethodNotSupportedException(request.getMethod(), List.of("GET"));
    }

    @GetMapping("/{mimeTypeId}")
    public Dtos.MimeType get(Caller caller, @PathVariable UUID mimeTypeId) {
        return mapper.mime(service.get(mimeTypeId));
    }

    @PutMapping("/{mimeTypeId}")
    public Dtos.MimeType update(
            Caller caller, @PathVariable UUID mimeTypeId, @RequestBody(required = false) Dtos.MimeTypeRef body) {
        return mapper.mime(service.update(mimeTypeId, body));
    }

    @DeleteMapping("/{mimeTypeId}")
    public ResponseEntity<Void> delete(Caller caller, @PathVariable UUID mimeTypeId) {
        service.delete(mimeTypeId);
        return ResponseEntity.noContent().build();
    }
}
