package eu.europa.ec.simpl.onboarding.api;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.VersionDto;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** applicationinfo v1: GET /v1/info/version. Git data comes from the build environment (no git in the image). */
@RestController
public class InfoController {

    private final BuildProperties build;
    private final String branch;
    private final String commit;
    private final String commitTime;

    public InfoController(
            ObjectProvider<BuildProperties> build,
            @Value("${GIT_BRANCH:unknown}") String branch,
            @Value("${GIT_COMMIT:unknown}") String commit,
            @Value("${GIT_COMMIT_TIME:unknown}") String commitTime) {
        this.build = build.getIfAvailable();
        this.branch = branch;
        this.commit = commit;
        this.commitTime = commitTime;
    }

    @GetMapping("/v1/info/version")
    public VersionDto version() {
        VersionDto.Build b = build == null
                ? new VersionDto.Build(
                        "onboarding-be", "onboarding-be", "unknown", "unknown", "eu.europa.ec.simpl.onboarding")
                : new VersionDto.Build(
                        build.getArtifact(),
                        build.getName(),
                        build.getTime() == null ? "unknown" : build.getTime().toString(),
                        build.getVersion(),
                        build.getGroup());
        return new VersionDto(new VersionDto.Git(branch, new VersionDto.Commit(commit, commitTime)), b);
    }
}
