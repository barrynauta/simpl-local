// Fetches a URL with the JVM default trust (set with -Djavax.net.ssl.trustStore) and prints the HTTP status and body. Source launch: java Fetch.java <url>
import java.net.URI;
import java.net.http.*;
public class Fetch {
  public static void main(String[] a) throws Exception {
    HttpResponse<String> r = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(a[0])).build(), HttpResponse.BodyHandlers.ofString());
    System.out.println(r.statusCode() + " " + r.body().trim());
  }
}
