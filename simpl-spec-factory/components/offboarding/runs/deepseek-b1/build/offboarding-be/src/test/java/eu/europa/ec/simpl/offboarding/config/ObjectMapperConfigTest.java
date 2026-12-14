package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

class ObjectMapperConfigTest {

    @Test
    void customizerExcludesNullsFromSerialisation() {
        var customizer = new ObjectMapperConfig().objectMapperCustomizer();
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
        customizer.customize(builder);
        ObjectMapper mapper = builder.build();
        assertThat(mapper.getSerializationConfig().getDefaultPropertyInclusion().getValueInclusion())
                .isEqualTo(JsonInclude.Include.NON_NULL);
    }

    @Test
    void strictRequestConverterRefusesUnknownMembersAndScalarCoercion() {
        ObjectMapperConfig config = new ObjectMapperConfig();
        WebMvcConfigurer configurer = config.strictRequestBodies(new Jackson2ObjectMapperBuilder());
        List<HttpMessageConverter<?>> converters = new ArrayList<>();
        configurer.extendMessageConverters(converters);

        assertThat(converters).isNotEmpty();
        MappingJackson2HttpMessageConverter converter = (MappingJackson2HttpMessageConverter) converters.get(0);
        ObjectMapper mapper = converter.getObjectMapper();
        assertThat(mapper.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES))
                .isTrue();
        assertThat(mapper.isEnabled(MapperFeature.ALLOW_COERCION_OF_SCALARS)).isFalse();
    }

    @Test
    void strictRequestConverterNeverCoercesANumberIntoAString() {
        ObjectMapperConfig config = new ObjectMapperConfig();
        WebMvcConfigurer configurer = config.strictRequestBodies(new Jackson2ObjectMapperBuilder());
        List<HttpMessageConverter<?>> converters = new ArrayList<>();
        configurer.extendMessageConverters(converters);
        ObjectMapper mapper = ((MappingJackson2HttpMessageConverter) converters.get(0)).getObjectMapper();

        assertThatThrownBy(() -> mapper.readValue("{\"reason\": 12345678901234567890123}", ReasonBody.class))
                .isInstanceOf(com.fasterxml.jackson.core.JacksonException.class);
    }

    private record ReasonBody(String reason) {}
}
