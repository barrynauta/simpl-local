package eu.simpl.onboarding.client;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.logging.TraceContext;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * RestClient instances for the outgoing calls (REUSE: Spring RestClient). Every call carries the W3C
 * traceparent of the current request (D30) and has a connect and a read timeout. No redirects are followed.
 */
@Component
public class Http {

    private final OnboardingProperties props;

    public Http(OnboardingProperties props) {
        this.props = props;
    }

    public RestClient client(String baseUrl, Duration readTimeout) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(props.clients().connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        RestClient.Builder b = RestClient.builder().requestFactory(factory)
                .requestInterceptor((request, body, execution) -> {
                    String tp = TraceContext.outgoingTraceparent();
                    if (tp != null) {
                        request.getHeaders().set("traceparent", tp);
                    }
                    return execution.execute(request, body);
                });
        if (baseUrl != null) {
            b.baseUrl(baseUrl);
        }
        return b.build();
    }

    public RestClient client(String baseUrl) {
        return client(baseUrl, props.clients().readTimeout());
    }
}
