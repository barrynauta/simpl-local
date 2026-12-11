package eu.europa.ec.simpl.onboarding.client;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Builds RestClients with fixed timeouts and no redirects, and maps failures (D17, D22). */
public final class Http {

    private Http() {}

    public static RestClient client(RestClient.Builder builder, String baseUrl, Duration connect, Duration read) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(connect)
                .followRedirects(HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(read);
        // buffered: every request body carries a Content-Length; some servers (gunicorn in Apprise 2.x) refuse chunked
        // bodies
        RestClient.Builder b = builder.clone()
                .requestFactory(new org.springframework.http.client.BufferingClientHttpRequestFactory(factory));
        if (baseUrl != null) {
            b.baseUrl(baseUrl);
        }
        return b.build();
    }

    /** Runs a call; an HTTP error keeps its status, anything else is 503. */
    public static <T> T call(String dependency, java.util.function.Supplier<T> call) {
        try {
            return call.get();
        } catch (HttpStatusCodeException e) {
            throw new DependencyException(dependency, e.getStatusCode().value());
        } catch (RestClientException | IllegalArgumentException | IllegalStateException e) {
            throw new DependencyException(dependency);
        }
    }

    public static void run(String dependency, Runnable call) {
        call(dependency, () -> {
            call.run();
            return null;
        });
    }
}
