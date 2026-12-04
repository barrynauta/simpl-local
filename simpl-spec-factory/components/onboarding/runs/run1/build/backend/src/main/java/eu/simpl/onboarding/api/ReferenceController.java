package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Dtos.BuildDto;
import eu.simpl.onboarding.api.Dtos.CommitDto;
import eu.simpl.onboarding.api.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.api.Dtos.GitDto;
import eu.simpl.onboarding.api.Dtos.ParticipantTypeDto;
import eu.simpl.onboarding.api.Dtos.StatusDto;
import eu.simpl.onboarding.api.Dtos.VersionDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.reference.EidasCatalogue;
import eu.simpl.onboarding.request.RequestMapper;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Reference data and the application version (decisions D24, D26, D28, D33). */
@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class ReferenceController {

    private final EidasCatalogue catalogue;
    private final OnboardingProperties properties;
    private final BuildProperties build;
    private final String gitBranch;
    private final String gitCommit;
    private final String gitTime;

    public ReferenceController(
            EidasCatalogue catalogue,
            OnboardingProperties properties,
            ObjectProvider<BuildProperties> build,
            @Value("${GIT_BRANCH:unknown}") String gitBranch,
            @Value("${GIT_COMMIT:unknown}") String gitCommit,
            @Value("${GIT_COMMIT_TIME:unknown}") String gitTime) {
        this.catalogue = catalogue;
        this.properties = properties;
        this.build = build.getIfAvailable();
        this.gitBranch = gitBranch;
        this.gitCommit = gitCommit;
        this.gitTime = gitTime;
    }

    @GetMapping("/participantTypes")
    public List<ParticipantTypeDto> participantTypes() {
        return Arrays.stream(ParticipantType.values())
                .map(RequestMapper::participantType)
                .toList();
    }

    @GetMapping("/onboardingStatus")
    public List<StatusDto> statuses() {
        return Arrays.stream(OnboardingStatus.values())
                .map(RequestMapper::status)
                .toList();
    }

    @GetMapping("/eidasAttributes")
    public List<EidasAttributeDto> eidasAttributes() {
        if (!properties.eidasEnabled()) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, Messages.EIDAS_DISABLED);
        }
        return catalogue.all();
    }

    @GetMapping("/info/version")
    public VersionDto version() {
        BuildDto buildDto = build == null
                ? new BuildDto("onboarding-be", "onboarding-be", null, "1.7.2", "eu.simpl.onboarding")
                : new BuildDto(
                        build.getArtifact(),
                        build.getName(),
                        build.getTime() == null ? null : build.getTime().toString(),
                        build.getVersion(),
                        build.getGroup());
        return new VersionDto(new GitDto(gitBranch, new CommitDto(gitCommit, gitTime)), buildDto);
    }
}
