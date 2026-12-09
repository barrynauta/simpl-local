package eu.simpl.onboarding.web;

import eu.simpl.onboarding.service.RuleService;
import eu.simpl.onboarding.service.TemplateService;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeInput;
import eu.simpl.onboarding.web.Dtos.RuleDto;
import eu.simpl.onboarding.web.Dtos.RuleInput;
import eu.simpl.onboarding.web.Dtos.RuleList;
import eu.simpl.onboarding.web.Dtos.RulesInput;
import eu.simpl.onboarding.web.Dtos.TemplateDto;
import eu.simpl.onboarding.web.Dtos.TemplateInput;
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
import org.springframework.web.bind.annotation.RestController;

/** Onboarding procedure templates, their identity attributes and validation rules (onboarding v1). */
@RestController
@RequestMapping(path = "/v1/onboardingProcedureTemplates", produces = {"application/json", "application/problem+json"})
public class TemplateController {

    private final TemplateService templates;
    private final RuleService rules;

    public TemplateController(TemplateService templates, RuleService rules) {
        this.templates = templates;
        this.rules = rules;
    }

    @GetMapping
    public List<TemplateDto> list(Caller caller) {
        return templates.list();
    }

    @PostMapping(consumes = "application/json")
    public ResponseEntity<TemplateDto> create(Caller caller, @RequestBody(required = false) TemplateInput in) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templates.create(in));
    }

    @GetMapping("/{onboardingProcedureTemplateId}")
    public ResponseEntity<TemplateDto> get(Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        return templates.get(onboardingProcedureTemplateId).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}", consumes = "application/json")
    public TemplateDto update(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                              @RequestBody(required = false) TemplateInput in) {
        return templates.update(onboardingProcedureTemplateId, in);
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}")
    public ResponseEntity<Void> delete(Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        templates.delete(onboardingProcedureTemplateId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingProcedureTemplateId}/identityAttributes")
    public List<IdentityAttributeDto> identityAttributes(Caller caller,
                                                         @PathVariable UUID onboardingProcedureTemplateId) {
        return templates.identityAttributes(onboardingProcedureTemplateId);
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}/identityAttributes", consumes = "application/json")
    public ResponseEntity<Void> setIdentityAttributes(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                                                      @RequestBody(required = false) List<IdentityAttributeInput> in) {
        templates.setIdentityAttributes(onboardingProcedureTemplateId, in);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules")
    public RuleList rules(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                          @RequestParam(required = false) List<String> sort) {
        return rules.list(onboardingProcedureTemplateId, sort);
    }

    @PostMapping(path = "/{onboardingProcedureTemplateId}/validationRules", consumes = "application/json")
    public ResponseEntity<RuleDto> createRule(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                                              @RequestBody(required = false) RuleInput in) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rules.create(onboardingProcedureTemplateId, in));
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}/validationRules", consumes = "application/json")
    public RuleList replaceRules(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                                 @RequestBody(required = false) RulesInput in) {
        return rules.replace(onboardingProcedureTemplateId, in == null ? null : in.content());
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public RuleDto rule(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                        @PathVariable UUID validationRuleId) {
        return rules.get(onboardingProcedureTemplateId, validationRuleId);
    }

    @PutMapping(path = "/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}",
            consumes = "application/json")
    public RuleDto updateRule(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                              @PathVariable UUID validationRuleId, @RequestBody(required = false) RuleInput in) {
        return rules.update(onboardingProcedureTemplateId, validationRuleId, in);
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public ResponseEntity<Void> deleteRule(Caller caller, @PathVariable UUID onboardingProcedureTemplateId,
                                           @PathVariable UUID validationRuleId) {
        rules.delete(onboardingProcedureTemplateId, validationRuleId);
        return ResponseEntity.noContent().build();
    }
}
