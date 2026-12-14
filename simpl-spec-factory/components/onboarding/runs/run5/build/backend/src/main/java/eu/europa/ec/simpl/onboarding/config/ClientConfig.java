package eu.europa.ec.simpl.onboarding.config;

import eu.europa.ec.simpl.onboarding.client.ServiceTokenProvider;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Outgoing HTTP (E7: Spring RestClient). The builder Spring Boot provides carries the observation setup, so the W3C
 * traceparent header goes out on every call (D30). Redirects are not followed.
 */
@Configuration
@EnableConfigurationProperties(OnboardingProperties.class)
public class ClientConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    @Primary
    public RestClient dependencyRestClient(RestClient.Builder builder, OnboardingProperties properties) {
        OnboardingProperties.Dependencies deps = properties.dependencies();
        return builder.requestFactory(factory(deps.connectTimeout(), deps.readTimeout()))
                .build();
    }

    @Bean
    public RestClient validationRestClient(RestClient.Builder builder, OnboardingProperties properties) {
        return builder.requestFactory(factory(
                        properties.dependencies().connectTimeout(),
                        properties.evaluation().validationTimeout()))
                .build();
    }

    @Bean
    public ServiceTokenProvider serviceTokenProvider(
            RestClient dependencyRestClient, OnboardingProperties properties, Clock clock) {
        return new ServiceTokenProvider(
                dependencyRestClient, properties.dependencies().keycloakUrl(), clock);
    }

    static JdkClientHttpRequestFactory factory(Duration connect, Duration read) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(connect)
                .followRedirects(HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(read);
        return factory;
    }
}
