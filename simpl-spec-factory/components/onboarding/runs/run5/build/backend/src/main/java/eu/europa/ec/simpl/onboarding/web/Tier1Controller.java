package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.service.AccountService;
import eu.europa.ec.simpl.onboarding.service.RequestService;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Onboarding tier1 v2: request creation (D14), session data and account deletion (D13). */
@RestController
@RequestMapping("/tier1/v2")
public class Tier1Controller {

    private final RequestService requests;
    private final AccountService accounts;
    private final ApiMapper mapper;

    public Tier1Controller(RequestService requests, AccountService accounts, ApiMapper mapper) {
        this.requests = requests;
        this.accounts = accounts;
        this.mapper = mapper;
    }

    @PostMapping("/onboardingRequests")
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.Request create(Caller caller, @RequestBody(required = false) Dtos.CreateRequestInput body) {
        return mapper.request(requests.create(caller, body));
    }

    @GetMapping("/user")
    public Dtos.UserSessionData user(Caller caller) {
        return new Dtos.UserSessionData(
                caller.username(),
                caller.firstName(),
                caller.lastName(),
                caller.email(),
                caller.authProvider(),
                List.copyOf(new java.util.TreeSet<>(caller.roles())));
    }

    @DeleteMapping("/user")
    public ResponseEntity<Void> deleteUser(Caller caller) {
        accounts.markForDeletion(caller);
        return ResponseEntity.noContent().build();
    }
}
