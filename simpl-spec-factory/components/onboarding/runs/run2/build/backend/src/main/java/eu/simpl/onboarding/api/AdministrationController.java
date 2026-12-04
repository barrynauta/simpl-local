package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypePageDto;
import eu.simpl.onboarding.api.Dtos.RuleDto;
import eu.simpl.onboarding.api.Dtos.RuleListDto;
import eu.simpl.onboarding.api.Dtos.TemplateDto;
import eu.simpl.onboarding.service.MimeTypeService;
import eu.simpl.onboarding.service.RuleService;
import eu.simpl.onboarding.service.TemplateService;
import eu.simpl.onboarding.web.Caller;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import tools.jackson.databind.JsonNode;

/** Templates, validation rules and MIME types of onboarding v1 (T2IAA_M, D27). */
@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class AdministrationController {

    private static final String TPL = "/onboardingProcedureTemplates/{t}";

    private final TemplateService templates;
    private final RuleService rules;
    private final MimeTypeService mimeTypes;

    public AdministrationController(TemplateService templates, RuleService rules, MimeTypeService mimeTypes) {
        this.templates = templates;
        this.rules = rules;
        this.mimeTypes = mimeTypes;
    }

    @GetMapping("/onboardingProcedureTemplates")
    public List<TemplateDto> templates() {
        return templates.list();
    }

    @PostMapping("/onboardingProcedureTemplates")
    public ResponseEntity<TemplateDto> createTemplate(@RequestBody(required = false) JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templates.create(body, Caller.current()));
    }

    @GetMapping(TPL)
    public TemplateDto template(@PathVariable String t) {
        return templates.get(t);
    }

    @PutMapping(TPL)
    public TemplateDto updateTemplate(@PathVariable String t, @RequestBody(required = false) JsonNode body) {
        return templates.update(t, body, Caller.current());
    }

    @DeleteMapping(TPL)
    public ResponseEntity<Void> deleteTemplate(@PathVariable String t) {
        templates.delete(t, Caller.current());
        return ResponseEntity.noContent().build();
    }

    @GetMapping(TPL + "/identityAttributes")
    public List<IdentityAttributeDto> templateAttributes(@PathVariable String t) {
        return templates.identityAttributes(t);
    }

    @PutMapping(TPL + "/identityAttributes")
    public ResponseEntity<Void> replaceTemplateAttributes(@PathVariable String t,
                                                          @RequestBody(required = false) JsonNode body) {
        templates.replaceIdentityAttributes(t, body, Caller.current());
        return ResponseEntity.noContent().build();
    }

    @GetMapping(TPL + "/validationRules")
    public RuleListDto rules(@PathVariable String t, @RequestParam(name = "sort", required = false) String[] sort) {
        return rules.list(t, sort);
    }

    @PutMapping(TPL + "/validationRules")
    public RuleListDto replaceRules(@PathVariable String t, @RequestBody(required = false) JsonNode body) {
        return rules.replaceAll(t, body, Caller.current());
    }

    @PostMapping(TPL + "/validationRules")
    public ResponseEntity<RuleDto> createRule(@PathVariable String t, @RequestBody(required = false) JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rules.create(t, body, Caller.current()));
    }

    @GetMapping(TPL + "/validationRules/{r}")
    public RuleDto rule(@PathVariable String t, @PathVariable String r) {
        return rules.get(t, r);
    }

    @PutMapping(TPL + "/validationRules/{r}")
    public RuleDto updateRule(@PathVariable String t, @PathVariable String r,
                              @RequestBody(required = false) JsonNode body) {
        return rules.update(t, r, body, Caller.current());
    }

    @DeleteMapping(TPL + "/validationRules/{r}")
    public ResponseEntity<Void> deleteRule(@PathVariable String t, @PathVariable String r) {
        rules.delete(t, r, Caller.current());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mimeTypes")
    public MimeTypePageDto mimeTypes(@RequestParam(name = "page", required = false) String page,
                                     @RequestParam(name = "size", required = false) String size,
                                     @RequestParam(name = "sort", required = false) String[] sort) {
        return mimeTypes.list(page, size, sort);
    }

    @PostMapping("/mimeTypes")
    public ResponseEntity<MimeTypeDto> createMimeType(@RequestBody(required = false) JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mimeTypes.create(body, Caller.current()));
    }

    @GetMapping("/mimeTypes/{m}")
    public MimeTypeDto mimeType(@PathVariable String m) {
        return mimeTypes.get(m);
    }

    @PutMapping("/mimeTypes/{m}")
    public MimeTypeDto updateMimeType(@PathVariable String m, @RequestBody(required = false) JsonNode body) {
        return mimeTypes.update(m, body, Caller.current());
    }

    @DeleteMapping("/mimeTypes/{m}")
    public ResponseEntity<Void> deleteMimeType(@PathVariable String m) {
        mimeTypes.delete(m, Caller.current());
        return ResponseEntity.noContent().build();
    }
}
