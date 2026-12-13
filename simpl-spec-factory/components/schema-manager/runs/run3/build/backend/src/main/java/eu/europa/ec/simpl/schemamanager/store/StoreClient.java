package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.StoreUnavailableException;
import java.net.Authenticator;
import java.net.PasswordAuthentication;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.apache.jena.query.QuerySolution;
import org.apache.jena.query.ResultSet;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdfconnection.RDFConnection;
import org.apache.jena.rdfconnection.RDFConnectionFuseki;
import org.springframework.stereotype.Component;

/**
 * Thin access to the Fuseki dataset over the SPARQL protocol with Apache Jena RDFConnection. Every
 * failure of the store, whatever its cause, becomes a {@link StoreUnavailableException} (503).
 */
@Component
public class StoreClient {

    private final String datasetUrl;
    private final HttpClient httpClient;
    private final long requestTimeoutMillis;

    public StoreClient(SchemaManagerProperties properties) {
        SchemaManagerProperties.Store store = properties.store();
        this.datasetUrl = store.url();
        this.requestTimeoutMillis = store.requestTimeout().toMillis();
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(store.connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER);
        if (store.username() != null && !store.username().isBlank()) {
            builder.authenticator(new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(
                            store.username(), store.password().toCharArray());
                }
            });
        }
        this.httpClient = builder.build();
    }

    private RDFConnection connect() {
        return RDFConnectionFuseki.service(datasetUrl).httpClient(httpClient).build();
    }

    /**
     * Runs a SELECT query and maps each row.
     *
     * @param sparql the query
     * @param mapper row mapper
     * @param <T> row type
     * @return mapped rows
     */
    public <T> List<T> select(String sparql, Function<QuerySolution, T> mapper) {
        return call(connection -> {
            List<T> rows = new ArrayList<>();
            try (var execution = connection
                    .newQuery()
                    .query(sparql)
                    .timeout(requestTimeoutMillis, TimeUnit.MILLISECONDS)
                    .build()) {
                ResultSet results = execution.execSelect();
                while (results.hasNext()) {
                    rows.add(mapper.apply(results.next()));
                }
            }
            return rows;
        });
    }

    /**
     * Runs an ASK query.
     *
     * @param sparql the query
     * @return the answer
     */
    public boolean ask(String sparql) {
        return call(connection -> {
            try (var execution = connection
                    .newQuery()
                    .query(sparql)
                    .timeout(requestTimeoutMillis, TimeUnit.MILLISECONDS)
                    .build()) {
                return execution.execAsk();
            }
        });
    }

    /**
     * Runs a CONSTRUCT query.
     *
     * @param sparql the query
     * @return the graph
     */
    public Model construct(String sparql) {
        return call(connection -> {
            try (var execution = connection
                    .newQuery()
                    .query(sparql)
                    .timeout(requestTimeoutMillis, TimeUnit.MILLISECONDS)
                    .build()) {
                return execution.execConstruct();
            }
        });
    }

    /**
     * Runs a SPARQL update; the store executes one request as one transaction.
     *
     * @param sparql the update
     */
    public void update(String sparql) {
        call(connection -> {
            connection.update(sparql);
            return Boolean.TRUE;
        });
    }

    /**
     * Whether the store answers a trivial query, used by the readiness check.
     *
     * @return true when the store answers
     */
    public boolean isAvailable() {
        try {
            return ask("ASK {}");
        } catch (StoreUnavailableException e) {
            return false;
        }
    }

    private <T> T call(Function<RDFConnection, T> action) {
        try (RDFConnection connection = connect()) {
            return action.apply(connection);
        } catch (ProblemException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new StoreUnavailableException(e);
        }
    }
}
