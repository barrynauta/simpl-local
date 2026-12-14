package eu.europa.ec.simpl.offboarding.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import java.util.List;
import org.springframework.boot.jackson2.autoconfigure.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Response members that are absent stay absent: nulls are not serialised, so recovered, forcedRequest
 * and interruptionReason appear only in the states the contract names (OFFB-11 AC1). Request bodies
 * follow the published contract strictly through a dedicated converter: unknown members are refused
 * (additionalProperties false) and a JSON number is never coerced into the mandatory string reason.
 * The Simpl stack serialises NotificationChannel as its value, "email", and its neighbour reads stay
 * lenient, because the stubs answer members the client records do not model.
 */
@Configuration
public class ObjectMapperConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer objectMapperCustomizer() {
        return builder -> builder.serializationInclusion(JsonInclude.Include.NON_NULL);
    }

    /** A strict converter used first for request bodies, so the API contract is enforced on input only. */
    @Bean
    public WebMvcConfigurer strictRequestBodies(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper strict = builder.build();
        strict.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
        strict.disable(MapperFeature.ALLOW_COERCION_OF_SCALARS);
        // A JSON number or boolean is never coerced into a String member (the reason), so a body
        // like {"reason": 12345678901234567890123} is refused instead of read as a string.
        strict.coercionConfigFor(LogicalType.Textual)
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail);
        return new WebMvcConfigurer() {
            @Override
            public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
                converters.add(0, new MappingJackson2HttpMessageConverter(strict));
            }
        };
    }
}
