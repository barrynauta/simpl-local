package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Bodies.IdentityAttributeBody;
import eu.simpl.onboarding.api.Bodies.RuleBody;
import eu.simpl.onboarding.api.Bodies.RuleListBody;
import eu.simpl.onboarding.api.Bodies.TemplateBody;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.RuleDto;
import eu.simpl.onboarding.api.Dtos.RuleListDto;
import eu.simpl.onboarding.api.Dtos.TemplateDto;
import eu.simpl.onboarding.security.CurrentUser;
import eu.simpl.onboarding.template.RuleService;
import eu.simpl.onboarding.template.TemplateService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Onboarding procedure templates, their identity attributes and validation rules (decisions D21, D8, D24). */
@RestController
@RequestMapping(path = "/v1/onboardingProcedureTemplates", produces = MediaType.APPLICATION_JSON_VALUE)
public class TemplateController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private final TemplateService templates;
    private final RuleService rules;

    public TemplateController(TemplateService templates, RuleService rules) {
        this.templates = templates;
        this.rules = rules;
    }

    @GetMapping
    public List<TemplateDto> list() {
        return templates.list();
    }

    @PostMapping(consumes = JSON)
    @ResponseStatus(HttpStatus.CREATED)
    public TemplateDto create(@Valid @RequestBody TemplateBody body) {
        return templates.create(body, CurrentUser.get());
    }

    @GetMapping("/{onboardingProcedureTemplateId}")
    public TemplateDto get(@PathVariable UUID onboardingProcedureTemplateId) {
        return templates.get(onboardingProcedureTemplateId);
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}", consumes = JSON)
    public TemplateDto update(@PathVariable UUID onboardingProcedureTemplateId, @Valid @RequestBody TemplateBody body) {
        return templates.update(onboardingProcedureTemplateId, body, CurrentUser.get());
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID onboardingProcedureTemplateId) {
        templates.delete(onboardingProcedureTemplateId, CurrentUser.get());
    }

    @GetMapping("/{onboardingProcedureTemplateId}/identityAttributes")
    public List<IdentityAttributeDto> identityAttributes(@PathVariable UUID onboardingProcedureTemplateId) {
        return templates.identityAttributes(onboardingProcedureTemplateId);
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}/identityAttributes", consumes = JSON)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replaceIdentityAttributes(
            @PathVariable UUID onboardingProcedureTemplateId,
            @RequestBody @NotNull @Size(max = 100) List<@NotNull @Valid IdentityAttributeBody> body) {
        templates.replaceIdentityAttributes(onboardingProcedureTemplateId, body, CurrentUser.get());
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules")
    public RuleListDto rules(@PathVariable UUID onboardingProcedureTemplateId, HttpServletRequest http) {
        String[] sort = http.getParameterValues("sort");
        return rules.list(onboardingProcedureTemplateId, sort == null ? List.of() : List.of(sort));
    }

    @PostMapping(path = "/{onboardingProcedureTemplateId}/validationRules", consumes = JSON)
    @ResponseStatus(HttpStatus.CREATED)
    public RuleDto createRule(@PathVariable UUID onboardingProcedureTemplateId, @Valid @RequestBody RuleBody body) {
        return rules.create(onboardingProcedureTemplateId, body, CurrentUser.get());
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}/validationRules", consumes = JSON)
    public RuleListDto replaceRules(
            @PathVariable UUID onboardingProcedureTemplateId, @Valid @RequestBody RuleListBody body) {
        return rules.replaceAll(onboardingProcedureTemplateId, body.content(), CurrentUser.get());
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public RuleDto rule(@PathVariable UUID onboardingProcedureTemplateId, @PathVariable UUID validationRuleId) {
        return rules.get(onboardingProcedureTemplateId, validationRuleId);
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}", consumes = JSON)
    public RuleDto updateRule(
            @PathVariable UUID onboardingProcedureTemplateId,
            @PathVariable UUID validationRuleId,
            @Valid @RequestBody RuleBody body) {
        return rules.update(onboardingProcedureTemplateId, validationRuleId, body, CurrentUser.get());
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable UUID onboardingProcedureTemplateId, @PathVariable UUID validationRuleId) {
        rules.delete(onboardingProcedureTemplateId, validationRuleId, CurrentUser.get());
    }
}
