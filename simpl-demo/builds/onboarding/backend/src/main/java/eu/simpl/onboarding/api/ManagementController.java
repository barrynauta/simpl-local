package eu.simpl.onboarding.api;

import eu.simpl.onboarding.service.MimeTypeService;
import eu.simpl.onboarding.service.Obj;
import eu.simpl.onboarding.service.RuleService;
import eu.simpl.onboarding.service.TemplateService;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.Params;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Templates, validation rules and MIME types (T2IAA_M; the template list also for the APPLICANT, D6). */
@RestController
public class ManagementController {

    private static final String TEMPLATES = "/v1/onboardingProcedureTemplates";
    private static final String TEMPLATE = TEMPLATES + "/{templateId}";
    private static final String RULES = TEMPLATE + "/validationRules";

    private final TemplateService templates;
    private final RuleService rules;
    private final MimeTypeService mimeTypes;

    public ManagementController(TemplateService templates, RuleService rules, MimeTypeService mimeTypes) {
        this.templates = templates;
        this.rules = rules;
        this.mimeTypes = mimeTypes;
    }

    static List<String> values(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        return values == null ? List.of() : Arrays.asList(values);
    }

    // Templates

    @GetMapping(TEMPLATES)
    public List<Obj> listTemplates() {
        return templates.list();
    }

    @PostMapping(TEMPLATES)
    public ResponseEntity<Obj> createTemplate(@RequestBody(required = false) byte[] body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templates.create(Caller.current(), body));
    }

    @GetMapping(TEMPLATE)
    public Obj getTemplate(@PathVariable String templateId) {
        return templates.get(Params.id(templateId, "onboardingProcedureTemplateId"));
    }

    @PutMapping(TEMPLATE)
    public Obj updateTemplate(@PathVariable String templateId, @RequestBody(required = false) byte[] body) {
        return templates.update(Caller.current(), Params.id(templateId, "onboardingProcedureTemplateId"), body);
    }

    @DeleteMapping(TEMPLATE)
    public ResponseEntity<Void> deleteTemplate(@PathVariable String templateId) {
        templates.delete(Caller.current(), Params.id(templateId, "onboardingProcedureTemplateId"));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(TEMPLATE + "/identityAttributes")
    public List<Obj> templateIdentityAttributes(@PathVariable String templateId) {
        return templates.identityAttributes(Params.id(templateId, "onboardingProcedureTemplateId"));
    }

    @PutMapping(TEMPLATE + "/identityAttributes")
    public ResponseEntity<Void> replaceTemplateIdentityAttributes(
            @PathVariable String templateId, @RequestBody(required = false) byte[] body) {
        templates.replaceIdentityAttributes(
                Caller.current(), Params.id(templateId, "onboardingProcedureTemplateId"), body);
        return ResponseEntity.noContent().build();
    }

    // Validation rules

    @GetMapping(RULES)
    public Obj listRules(@PathVariable String templateId, HttpServletRequest request) {
        String orderBy = Params.orderBy(values(request, "sort"), RuleService.SORT, "id,ASC");
        return rules.list(Params.id(templateId, "onboardingProcedureTemplateId"), orderBy);
    }

    @PutMapping(RULES)
    public Obj replaceRules(@PathVariable String templateId, @RequestBody(required = false) byte[] body) {
        return rules.replaceAll(Caller.current(), Params.id(templateId, "onboardingProcedureTemplateId"), body);
    }

    @PostMapping(RULES)
    public ResponseEntity<Obj> createRule(@PathVariable String templateId, @RequestBody(required = false) byte[] body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rules.create(Caller.current(), Params.id(templateId, "onboardingProcedureTemplateId"), body));
    }

    @GetMapping(RULES + "/{ruleId}")
    public Obj getRule(@PathVariable String templateId, @PathVariable String ruleId) {
        return rules.get(Params.id(templateId, "onboardingProcedureTemplateId"), Params.id(ruleId, "validationRuleId"));
    }

    @PutMapping(RULES + "/{ruleId}")
    public Obj updateRule(
            @PathVariable String templateId, @PathVariable String ruleId, @RequestBody(required = false) byte[] body) {
        return rules.update(
                Caller.current(),
                Params.id(templateId, "onboardingProcedureTemplateId"),
                Params.id(ruleId, "validationRuleId"),
                body);
    }

    @DeleteMapping(RULES + "/{ruleId}")
    public ResponseEntity<Void> deleteRule(@PathVariable String templateId, @PathVariable String ruleId) {
        rules.delete(
                Caller.current(),
                Params.id(templateId, "onboardingProcedureTemplateId"),
                Params.id(ruleId, "validationRuleId"));
        return ResponseEntity.noContent().build();
    }

    // MIME types

    @GetMapping("/v1/mimeTypes")
    public Obj listMimeTypes(HttpServletRequest request) {
        return mimeTypes.page(Params.page(
                request.getParameter("page"),
                request.getParameter("size"),
                values(request, "sort"),
                MimeTypeService.SORT,
                "id,ASC"));
    }

    @PostMapping("/v1/mimeTypes")
    public ResponseEntity<Obj> createMimeType(@RequestBody(required = false) byte[] body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mimeTypes.create(Caller.current(), body));
    }

    @GetMapping("/v1/mimeTypes/{mimeTypeId}")
    public Obj getMimeType(@PathVariable String mimeTypeId) {
        return mimeTypes.get(Params.id(mimeTypeId, "mimeTypeId"));
    }

    @PutMapping("/v1/mimeTypes/{mimeTypeId}")
    public Obj updateMimeType(@PathVariable String mimeTypeId, @RequestBody(required = false) byte[] body) {
        return mimeTypes.update(Caller.current(), Params.id(mimeTypeId, "mimeTypeId"), body);
    }

    @DeleteMapping("/v1/mimeTypes/{mimeTypeId}")
    public ResponseEntity<Void> deleteMimeType(@PathVariable String mimeTypeId) {
        mimeTypes.delete(Caller.current(), Params.id(mimeTypeId, "mimeTypeId"));
        return ResponseEntity.noContent().build();
    }
}
