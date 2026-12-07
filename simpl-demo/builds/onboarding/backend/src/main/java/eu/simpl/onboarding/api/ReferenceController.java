package eu.simpl.onboarding.api;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.eidas.EidasCatalogue;
import eu.simpl.onboarding.service.Obj;
import eu.simpl.onboarding.service.Views;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.ProblemType;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeSet;
import org.apache.tika.mime.MediaType;
import org.apache.tika.mime.MimeTypes;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Reference data shipped with the component, version info, and the two operations that are not built (D26, D28). */
@RestController
public class ReferenceController {

    private static final List<String> SUPPORTED = supportedTypes();

    private final boolean eidasEnabled;
    private final Optional<BuildProperties> build;

    public ReferenceController(OnboardingProperties props, ObjectProvider<BuildProperties> build) {
        this.eidasEnabled = props.eidasEnabled();
        this.build = Optional.ofNullable(build.getIfAvailable());
    }

    private static List<String> supportedTypes() {
        TreeSet<String> types = new TreeSet<>();
        for (MediaType type :
                MimeTypes.getDefaultMimeTypes().getMediaTypeRegistry().getTypes()) {
            types.add(type.getBaseType().toString());
        }
        return List.copyOf(types);
    }

    @GetMapping("/v1/participantTypes")
    public List<Obj> participantTypes() {
        return Arrays.stream(ParticipantType.values())
                .map(Views::participantType)
                .toList();
    }

    @GetMapping("/v1/onboardingStatus")
    public List<Obj> statuses() {
        return Arrays.stream(RequestStatus.values()).map(Views::status).toList();
    }

    @GetMapping("/v1/eidasAttributes")
    public List<Obj> eidasAttributes() {
        if (!eidasEnabled) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, "eIDAS Login feature disabled");
        }
        return EidasCatalogue.all().stream().map(Views::eidasAttribute).toList();
    }

    @GetMapping("/v1/mimeTypes/supported")
    public List<String> supported(@RequestParam(name = "search", required = false) String search) {
        String filter = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return SUPPORTED.stream().filter(t -> t.contains(filter)).limit(500).toList();
    }

    @GetMapping("/v1/info/version")
    public Obj version() {
        String time = build.map(b -> b.getTime() == null ? null : b.getTime().toString())
                .orElse("unknown");
        Obj buildInfo = new Obj()
                .with("artifact", build.map(BuildProperties::getArtifact).orElse("onboarding-be"))
                .with("name", build.map(BuildProperties::getName).orElse("onboarding-be"))
                .with("time", time)
                .with("version", build.map(BuildProperties::getVersion).orElse("1.7.2"))
                .with("group", build.map(BuildProperties::getGroup).orElse("eu.simpl.onboarding"));
        Obj git = new Obj()
                .with("branch", System.getenv().getOrDefault("ONBOARDING_GIT_BRANCH", "unknown"))
                .with(
                        "commit",
                        new Obj()
                                .with("id", System.getenv().getOrDefault("ONBOARDING_GIT_COMMIT", "unknown"))
                                .with("time", time));
        return new Obj().with("git", git).with("build", buildInfo);
    }

    @PatchMapping("/v1/onboardingStatus/{onboardingStatusId}")
    public void setLabel() {
        throw ApiException.notFound("This operation is not available");
    }

    @GetMapping("/v1/user/onboardingData")
    public void userOnboardingData() {
        throw ApiException.notFound("This operation is not available");
    }
}
