package eu.europa.ec.simpl.onboarding.api;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.IdentityAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RuleDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RuleListDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.TemplateDto;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.IdentityAttributeBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.RuleBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.RulesBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.TemplateBody;
import eu.europa.ec.simpl.onboarding.security.Caller;
import eu.europa.ec.simpl.onboarding.service.TemplateService;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.bind.annotation.RestController;

/** Onboarding procedure templates, their identity attributes and validation rules (onboarding v1). */
@RestController
@RequestMapping("/v1/onboardingProcedureTemplates")
public class TemplateController {

    private final TemplateService service;

    public TemplateController(TemplateService service) {
        this.service = service;
    }

    @GetMapping
    public List<TemplateDto> list(Caller caller) {
        return service.list();
    }

    @PostMapping
    public ResponseEntity<TemplateDto> create(Caller caller, @RequestBody TemplateBody body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(body));
    }

    @GetMapping("/{onboardingProcedureTemplateId}")
    public ResponseEntity<TemplateDto> get(Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        return service.get(onboardingProcedureTemplateId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/{onboardingProcedureTemplateId}")
    public TemplateDto update(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, @RequestBody TemplateBody body) {
        return service.update(onboardingProcedureTemplateId, body);
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}")
    public ResponseEntity<Void> delete(Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        service.delete(onboardingProcedureTemplateId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingProcedureTemplateId}/identityAttributes")
    public List<IdentityAttributeDto> identityAttributes(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId) {
        return service.identityAttributes(onboardingProcedureTemplateId);
    }

    @PutMapping("/{onboardingProcedureTemplateId}/identityAttributes")
    public ResponseEntity<Void> setIdentityAttributes(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @RequestBody List<IdentityAttributeBody> body) {
        service.setIdentityAttributes(onboardingProcedureTemplateId, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules")
    public RuleListDto rules(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, HttpServletRequest request) {
        return service.rules(onboardingProcedureTemplateId, request.getParameterValues("sort"));
    }

    @PostMapping("/{onboardingProcedureTemplateId}/validationRules")
    public ResponseEntity<RuleDto> createRule(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, @RequestBody RuleBody body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createRule(onboardingProcedureTemplateId, body));
    }

    @PutMapping("/{onboardingProcedureTemplateId}/validationRules")
    public RuleListDto replaceRules(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, @RequestBody RulesBody body) {
        return service.replaceRules(onboardingProcedureTemplateId, body);
    }

    @GetMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public RuleDto rule(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, @PathVariable UUID validationRuleId) {
        return service.rule(onboardingProcedureTemplateId, validationRuleId);
    }

    @PutMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public RuleDto updateRule(
            Caller caller,
            @PathVariable UUID onboardingProcedureTemplateId,
            @PathVariable UUID validationRuleId,
            @RequestBody RuleBody body) {
        return service.updateRule(onboardingProcedureTemplateId, validationRuleId, body);
    }

    @DeleteMapping("/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}")
    public ResponseEntity<Void> deleteRule(
            Caller caller, @PathVariable UUID onboardingProcedureTemplateId, @PathVariable UUID validationRuleId) {
        service.deleteRule(onboardingProcedureTemplateId, validationRuleId);
        return ResponseEntity.noContent().build();
    }
}
