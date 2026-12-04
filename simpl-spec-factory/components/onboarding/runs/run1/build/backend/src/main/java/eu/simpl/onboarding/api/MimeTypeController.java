package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Bodies.CreateMimeTypeBody;
import eu.simpl.onboarding.api.Bodies.UpdateMimeTypeBody;
import eu.simpl.onboarding.api.Dtos.MimeTypeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypePageDto;
import eu.simpl.onboarding.mimetype.MimeTypeService;
import eu.simpl.onboarding.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The managed mime types (decision D24). */
@RestController
@RequestMapping(path = "/v1/mimeTypes", produces = MediaType.APPLICATION_JSON_VALUE)
public class MimeTypeController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private final MimeTypeService mimeTypes;

    public MimeTypeController(MimeTypeService mimeTypes) {
        this.mimeTypes = mimeTypes;
    }

    @GetMapping
    public MimeTypePageDto page(HttpServletRequest http) {
        String[] sort = http.getParameterValues("sort");
        return mimeTypes.page(
                RequestController.integer(RequestController.single(http, "page"), 0, "page"),
                RequestController.integer(RequestController.single(http, "size"), 10, "size"),
                sort == null ? List.of() : List.of(sort));
    }

    @GetMapping("/supported")
    public List<String> supported(HttpServletRequest http) {
        return mimeTypes.supported(RequestController.single(http, "search"));
    }

    @PostMapping(consumes = JSON)
    @ResponseStatus(HttpStatus.CREATED)
    public MimeTypeDto create(@Valid @RequestBody CreateMimeTypeBody body) {
        return mimeTypes.create(body, CurrentUser.get());
    }

    /**
     * /mimeTypes/supported is read-only. Without this mapping a PUT or DELETE on it would match /{mimeTypeId} and
     * answer 415 or 400 instead of 405.
     *
     * @param http the request
     * @throws org.springframework.web.HttpRequestMethodNotSupportedException always
     */
    @RequestMapping(
            path = "/supported",
            method = {
                org.springframework.web.bind.annotation.RequestMethod.PUT,
                org.springframework.web.bind.annotation.RequestMethod.POST,
                org.springframework.web.bind.annotation.RequestMethod.PATCH,
                org.springframework.web.bind.annotation.RequestMethod.DELETE
            })
    public void supportedReadOnly(HttpServletRequest http)
            throws org.springframework.web.HttpRequestMethodNotSupportedException {
        throw new org.springframework.web.HttpRequestMethodNotSupportedException(http.getMethod(), List.of("GET"));
    }

    @GetMapping("/{mimeTypeId}")
    public MimeTypeDto get(@PathVariable UUID mimeTypeId) {
        return mimeTypes.get(mimeTypeId);
    }

    @PutMapping(path = "/{mimeTypeId}", consumes = JSON)
    public MimeTypeDto update(@PathVariable UUID mimeTypeId, @Valid @RequestBody UpdateMimeTypeBody body) {
        return mimeTypes.update(mimeTypeId, body, CurrentUser.get());
    }

    @DeleteMapping("/{mimeTypeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID mimeTypeId) {
        mimeTypes.delete(mimeTypeId, CurrentUser.get());
    }
}
