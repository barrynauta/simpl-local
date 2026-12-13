package eu.europa.ec.simpl.schemamanager.api;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * The operations of the OpenAPI that this build does not offer (D2: the vocabulary and metadata quality
 * profile operations). They answer 404 for their declared methods; any other method on these paths gets
 * 405 with an Allow header from Spring MVC, as on the in-scope paths.
 */
@RestController
public class OutOfScopeController {

    static final String DETAIL = "This operation is not offered by the Schema Manager of this build.";

    @RequestMapping(
            value = {"/vocabularies", "/vocabularies/{vocabularyName}/versions"},
            method = {RequestMethod.GET, RequestMethod.POST})
    public void vocabularies() {
        throw ProblemException.notFound(DETAIL);
    }

    @RequestMapping(value = "/vocabularies/{vocabularyName}", method = RequestMethod.PATCH)
    public void vocabulary() {
        throw ProblemException.notFound(DETAIL);
    }

    @RequestMapping(
            value = {"/vocabularies/{vocabularyName}/versions/{version}", "/schemas/{schemaName}/qualityProfiles/active"
            },
            method = RequestMethod.GET)
    public void reads() {
        throw ProblemException.notFound(DETAIL);
    }

    @RequestMapping(
            value = "/metadataQualityProfiles/{metadataQualityProfileName}",
            method = {RequestMethod.PATCH, RequestMethod.DELETE})
    public void qualityProfiles() {
        throw ProblemException.notFound(DETAIL);
    }
}
