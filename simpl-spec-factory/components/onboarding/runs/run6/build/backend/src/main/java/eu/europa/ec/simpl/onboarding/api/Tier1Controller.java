package eu.europa.ec.simpl.onboarding.api;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RequestDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.UserSessionDataDto;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.CreateRequestBody;
import eu.europa.ec.simpl.onboarding.security.Caller;
import eu.europa.ec.simpl.onboarding.service.RequestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The tier1 v2 operations: create a request, session data, delete the applicant account. */
@RestController
@RequestMapping("/tier1/v2")
public class Tier1Controller {

    private final RequestService service;

    public Tier1Controller(RequestService service) {
        this.service = service;
    }

    @PostMapping("/onboardingRequests")
    public ResponseEntity<RequestDto> create(Caller caller, @RequestBody CreateRequestBody body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(caller, body));
    }

    @GetMapping("/user")
    public UserSessionDataDto user(Caller caller) {
        return service.session(caller);
    }

    @DeleteMapping("/user")
    public ResponseEntity<Void> deleteUser(Caller caller) {
        service.deleteUser(caller);
        return ResponseEntity.noContent().build();
    }
}
