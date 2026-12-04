package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Bodies.CreateRequestBody;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.api.Dtos.UserSessionDto;
import eu.simpl.onboarding.request.AccountService;
import eu.simpl.onboarding.request.RequestService;
import eu.simpl.onboarding.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** onboarding tier1 v2: create a request and the caller's session data and account (decisions D13, D14). */
@RestController
@RequestMapping(path = "/tier1/v2", produces = MediaType.APPLICATION_JSON_VALUE)
public class Tier1Controller {

    private final RequestService requests;
    private final AccountService accounts;

    public Tier1Controller(RequestService requests, AccountService accounts) {
        this.requests = requests;
        this.accounts = accounts;
    }

    @PostMapping(path = "/onboardingRequests", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RequestDto create(@Valid @RequestBody CreateRequestBody body) {
        return requests.create(body, CurrentUser.get());
    }

    @GetMapping("/user")
    public UserSessionDto user() {
        CurrentUser user = CurrentUser.get();
        return new UserSessionDto(
                user.username(),
                user.firstName(),
                user.lastName(),
                user.email(),
                user.authProvider().name(),
                List.copyOf(user.roles()).stream().sorted().toList());
    }

    @DeleteMapping("/user")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser() {
        accounts.markForDeletion(CurrentUser.get());
    }
}
