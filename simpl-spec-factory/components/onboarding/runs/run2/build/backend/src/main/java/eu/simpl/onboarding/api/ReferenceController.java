package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.api.Dtos.ParticipantTypeDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.api.Dtos.StatusDto;
import eu.simpl.onboarding.api.Dtos.UserSessionDto;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Enums.ParticipantTypeValue;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.domain.ReferenceData;
import eu.simpl.onboarding.service.RequestService;
import eu.simpl.onboarding.service.TemplateService;
import eu.simpl.onboarding.service.Views;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Reference data, application info and the tier1 v2 operations. */
@RestController
public class ReferenceController {

    private final RequestService requests;
    private final OnboardingProperties props;
    private final Optional<BuildProperties> build;
    private final Optional<GitProperties> git;

    public ReferenceController(RequestService requests, OnboardingProperties props,
                               Optional<BuildProperties> build, Optional<GitProperties> git) {
        this.requests = requests;
        this.props = props;
        this.build = build;
        this.git = git;
    }

    @GetMapping(path = "/v1/participantTypes", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ParticipantTypeDto> participantTypes() {
        return Arrays.stream(ParticipantTypeValue.values()).map(p -> Views.participantType(p.name())).toList();
    }

    @GetMapping(path = "/v1/onboardingStatus", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<StatusDto> statuses() {
        return Arrays.stream(RequestStatus.values()).map(s -> Views.status(s.name())).toList();
    }

    @GetMapping(path = "/v1/eidasAttributes", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<EidasAttributeDto> eidasAttributes() {
        if (!props.eidasEnabled()) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, TemplateService.EIDAS_DISABLED);
        }
        return ReferenceData.EIDAS_ATTRIBUTES.stream().map(a -> Views.eidasAttribute(a, null)).toList();
    }

    @GetMapping(path = "/v1/mimeTypes/supported", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<String> supportedMimeTypes(@RequestParam(name = "search", required = false) String search) {
        if (search != null && search.length() > 255) {
            throw ApiException.invalid("Query parameter 'search' has more than 255 characters");
        }
        return ReferenceData.supportedMimeTypes(search == null ? "" : search);
    }

    @GetMapping(path = "/v1/info/version", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> version() {
        Map<String, Object> commit = new LinkedHashMap<>();
        commit.put("id", git.map(GitProperties::getShortCommitId).orElse("unknown"));
        commit.put("time", git.map(g -> String.valueOf(g.getCommitTime())).orElse("unknown"));
        Map<String, Object> gitBody = new LinkedHashMap<>();
        gitBody.put("branch", git.map(GitProperties::getBranch).orElse("unknown"));
        gitBody.put("commit", commit);
        Map<String, Object> buildBody = new LinkedHashMap<>();
        buildBody.put("artifact", build.map(BuildProperties::getArtifact).orElse("onboarding-be"));
        buildBody.put("name", build.map(BuildProperties::getName).orElse("onboarding-be"));
        buildBody.put("time", build.map(b -> String.valueOf(b.getTime())).orElse("unknown"));
        buildBody.put("version", build.map(BuildProperties::getVersion).orElse("unknown"));
        buildBody.put("group", build.map(BuildProperties::getGroup).orElse("eu.simpl.onboarding"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("git", gitBody);
        out.put("build", buildBody);
        return out;
    }

    @PostMapping(path = "/tier1/v2/onboardingRequests", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RequestDto> create(@RequestBody(required = false) JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requests.create(body, Caller.current()));
    }

    @GetMapping(path = "/tier1/v2/user", produces = MediaType.APPLICATION_JSON_VALUE)
    public UserSessionDto user() {
        Caller c = Caller.current();
        return new UserSessionDto(c.username(), c.firstName(), c.lastName(), c.email(), c.authProvider().name(),
                c.simplRoles().stream().sorted().toList());
    }

    @DeleteMapping(path = "/tier1/v2/user")
    public ResponseEntity<Void> deleteUser() {
        requests.markAccountForDeletion(Caller.current());
        return ResponseEntity.noContent().build();
    }
}
