package eu.simpl.onboarding.api;

import eu.simpl.onboarding.service.Obj;
import eu.simpl.onboarding.service.RequestService;
import eu.simpl.onboarding.store.OutboxStore;
import eu.simpl.onboarding.web.Caller;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The tier1 v2 operations: request creation and the caller's own session and account (D13, D14). */
@RestController
public class Tier1Controller {

    private final RequestService requests;
    private final OutboxStore outbox;

    public Tier1Controller(RequestService requests, OutboxStore outbox) {
        this.requests = requests;
        this.outbox = outbox;
    }

    @PostMapping("/tier1/v2/onboardingRequests")
    public ResponseEntity<Obj> create(@RequestBody(required = false) byte[] body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requests.create(Caller.current(), body));
    }

    @GetMapping("/tier1/v2/user")
    public Obj user() {
        Caller caller = Caller.current();
        return new Obj()
                .with("username", caller.username())
                .with("firstName", caller.firstName())
                .with("lastName", caller.lastName())
                .with("email", caller.email())
                .with("authProvider", caller.authProvider())
                .with("roles", caller.simplRoles().stream().toList());
    }

    @DeleteMapping("/tier1/v2/user")
    public ResponseEntity<Void> deleteUser() {
        outbox.markAccountForDeletion(Caller.current().sub());
        return ResponseEntity.noContent().build();
    }
}
