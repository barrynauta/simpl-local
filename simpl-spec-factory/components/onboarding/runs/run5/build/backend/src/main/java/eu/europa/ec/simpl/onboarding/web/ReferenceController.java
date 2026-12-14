package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.eidas.EidasCatalogue;
import eu.europa.ec.simpl.onboarding.service.ReferenceDataService;
import eu.europa.ec.simpl.onboarding.service.RequestService;
import eu.europa.ec.simpl.onboarding.service.TemplateService;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Reference data, the eIDAS catalogue, user onboarding data and application info. */
@RestController
public class ReferenceController {

    private final ReferenceDataService referenceData;
    private final RequestService requests;
    private final EidasCatalogue catalogue;
    private final ApiMapper mapper;
    private final OnboardingProperties properties;
    private final ObjectProvider<BuildProperties> build;
    private final ObjectProvider<GitProperties> git;

    public ReferenceController(
            ReferenceDataService referenceData,
            RequestService requests,
            EidasCatalogue catalogue,
            ApiMapper mapper,
            OnboardingProperties properties,
            ObjectProvider<BuildProperties> build,
            ObjectProvider<GitProperties> git) {
        this.referenceData = referenceData;
        this.requests = requests;
        this.catalogue = catalogue;
        this.mapper = mapper;
        this.properties = properties;
        this.build = build;
        this.git = git;
    }

    /** Public in the gateway route table (D26 as amended). */
    @GetMapping("/v1/participantTypes")
    public List<Dtos.LabelledValue> participantTypes() {
        return referenceData.participantTypes().stream().map(mapper::labelled).toList();
    }

    @GetMapping("/v1/onboardingStatus")
    public List<Dtos.LabelledValue> statuses(Caller caller) {
        return referenceData.statuses().stream().map(mapper::labelled).toList();
    }

    @PatchMapping("/v1/onboardingStatus/{onboardingStatusId}")
    public ResponseEntity<Void> setLabel(
            Caller caller,
            @PathVariable UUID onboardingStatusId,
            @RequestParam(name = "label", required = false) String label) {
        referenceData.setLabel(onboardingStatusId, label);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/v1/eidasAttributes")
    public List<Dtos.EidasAttribute> eidasAttributes(Caller caller) {
        if (!properties.eidasEnabled()) {
            throw ApiException.forbidden(TemplateService.EIDAS_DISABLED);
        }
        return catalogue.all().stream().map(mapper::eidasAttribute).toList();
    }

    @GetMapping("/v1/user/onboardingData")
    public Dtos.UserOnboardingData userOnboardingData(Caller caller) {
        String organization =
                requests.latest(caller).map(r -> r.getOrganization()).orElse(null);
        return new Dtos.UserOnboardingData(
                caller.username(), caller.firstName(), caller.lastName(), caller.email(), organization);
    }

    /** Public in the gateway route table; the published body shape (applicationinfo v1). */
    @GetMapping("/v1/info/version")
    public Dtos.ApplicationVersion version() {
        BuildProperties b = build.getIfAvailable();
        GitProperties g = git.getIfAvailable();
        String commitTime = g == null || g.getCommitTime() == null
                ? "unknown"
                : g.getCommitTime().toString();
        return new Dtos.ApplicationVersion(
                new Dtos.Git(
                        g == null || g.getBranch() == null ? "unknown" : g.getBranch(),
                        new Dtos.GitCommit(
                                g == null || g.getCommitId() == null ? "unknown" : g.getCommitId(), commitTime)),
                new Dtos.Build(
                        b == null ? "onboarding-be" : b.getArtifact(),
                        b == null ? "onboarding-be" : b.getName(),
                        b == null || b.getTime() == null
                                ? "unknown"
                                : b.getTime().toString(),
                        b == null ? "unknown" : b.getVersion(),
                        b == null ? "eu.europa.ec.simpl" : b.getGroup()));
    }
}
