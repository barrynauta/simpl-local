package eu.simpl.onboarding.web;

import eu.simpl.onboarding.service.Jobs;
import eu.simpl.onboarding.service.RequestService;
import eu.simpl.onboarding.web.Dtos.CreateRequestInput;
import eu.simpl.onboarding.web.Dtos.RequestDto;
import eu.simpl.onboarding.web.Dtos.UserSessionDto;
import java.util.List;
import java.util.Map;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Tier 1 API v2 (onboarding-tier1-v2 2.2.2) and the application info API. */
@RestController
public class Tier1Controller {

    private final RequestService requests;
    private final Jobs jobs;
    private final BuildProperties build;

    public Tier1Controller(RequestService requests, Jobs jobs, org.springframework.beans.factory.ObjectProvider<BuildProperties> build) {
        this.requests = requests;
        this.jobs = jobs;
        this.build = build.getIfAvailable();
    }

    @PostMapping(path = "/tier1/v2/onboardingRequests", consumes = "application/json", produces = {"application/json", "application/problem+json"})
    public ResponseEntity<RequestDto> create(Caller caller, @RequestBody(required = false) CreateRequestInput in) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requests.create(in, caller));
    }

    @GetMapping(path = "/tier1/v2/user", produces = {"application/json", "application/problem+json"})
    public UserSessionDto user(Caller caller) {
        return new UserSessionDto(caller.username(), caller.firstName(), caller.lastName(), caller.email(),
                caller.authProvider(), List.copyOf(caller.roles()));
    }

    /** D13: marks the account for deletion and answers at once; the job deletes requests and account. */
    @DeleteMapping("/tier1/v2/user")
    public ResponseEntity<Void> deleteUser(Caller caller) {
        jobs.markForDeletion(caller.subject());
        return ResponseEntity.noContent().build();
    }

    @GetMapping(path = "/v1/info/version", produces = {"application/json", "application/problem+json"})
    public Map<String, Object> version() {
        String version = build == null ? "unknown" : build.getVersion();
        String time = build == null || build.getTime() == null ? "unknown" : build.getTime().toString();
        return Map.of(
                "build", Map.of("artifact", build == null ? "onboarding-be" : build.getArtifact(),
                        "name", build == null ? "onboarding-be" : build.getName(),
                        "group", build == null ? "eu.simpl" : build.getGroup(),
                        "version", version, "time", time),
                "git", Map.of("branch", "unknown", "commit", Map.of("id", "unknown", "time", "unknown")));
    }
}
