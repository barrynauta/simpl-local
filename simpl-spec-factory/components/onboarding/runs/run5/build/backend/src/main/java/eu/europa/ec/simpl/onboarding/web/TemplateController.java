package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.service.RuleService;
import eu.europa.ec.simpl.onboarding.service.TemplateService;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Onboarding procedure templates, their identity attributes and validation rules. */
@RestController
@RequestMapping("/v1/onboardingProcedureTemplates")
public class TemplateController {

    private final TemplateService templates;
    private final RuleService rules;
    private final ApiMapper mapper;

    public TemplateController(TemplateService templates, RuleService rules, ApiMapper mapper) {
        this.templates = templates;
        this.rules = rules;
        this.mapper = mapper;
    }

    @GetMapping
    public List<Dtos.Template> list(Caller caller) {
        return templates.list().stream().map(mapper::template).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.Template create(Caller caller, @RequestBody(required = false) Dtos.TemplateInput body) {
        return mapper.template(templates.create(body));
    }

    /** An unknown id answers 204 without a body (published OpenAPI, D5 as amended). */
    @GetMapping("/{onboardingProcedureTemplateId}")
    public ResponseEntity<Dtos.Template> get(Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        return templates
                .find(onboardingProcedureTemplateId)
                .map(t -> ResponseEntity.ok(mapper.template(t)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/{onboardingProcedureTemplateId}")
    public Dtos.Template update(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @RequestBody(required = false) Dtos.TemplateInput body) {
        return mapper.template(templates.update(onboardingProcedureTemplateId, body));
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}")
    public ResponseEntity<Void> delete(Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        templates.delete(onboardingProcedureTemplateId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingProcedureTemplateId}/identityAttributes")
    public List<Dtos.IdentityAttribute> identityAttributes(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        return mapper.identityAttributes(templates.identityAttributes(onboardingProcedureTemplateId));
    }

    @PutMapping("/{onboardingProcedureTemplateId}/identityAttributes")
    public ResponseEntity<Void> replaceIdentityAttributes(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @RequestBody(required = false) List<Dtos.IdentityAttribute> body) {
        templates.replaceIdentityAttributes(onboardingProcedureTemplateId, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules")
    public Dtos.RuleList rules(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @RequestParam(required = false) List<String> sort) {
        return new Dtos.RuleList(rules.list(onboardingProcedureTemplateId, sort).stream()
                .map(mapper::rule)
                .toList());
    }

    @PutMapping("/{onboardingProcedureTemplateId}/validationRules")
    public Dtos.RuleList replaceRules(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @RequestBody(required = false) Dtos.RuleListInput body) {
        return new Dtos.RuleList(rules.replaceAll(onboardingProcedureTemplateId, body).stream()
                .map(mapper::rule)
                .toList());
    }

    @PostMapping("/{onboardingProcedureTemplateId}/validationRules")
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.Rule createRule(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @RequestBody(required = false) Dtos.RuleInput body) {
        return mapper.rule(rules.create(onboardingProcedureTemplateId, body));
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public Dtos.Rule rule(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, @PathVariable UUID validationRuleId) {
        return mapper.rule(rules.get(onboardingProcedureTemplateId, validationRuleId));
    }

    @PutMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public Dtos.Rule updateRule(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @PathVariable UUID validationRuleId,
            @RequestBody(required = false) Dtos.RuleInput body) {
        return mapper.rule(rules.update(onboardingProcedureTemplateId, validationRuleId, body));
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public ResponseEntity<Void> deleteRule(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, @PathVariable UUID validationRuleId) {
        rules.delete(onboardingProcedureTemplateId, validationRuleId);
        return ResponseEntity.noContent().build();
    }
}
