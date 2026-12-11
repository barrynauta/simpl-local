package eu.europa.ec.simpl.schemamanager.store;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.apache.jena.query.ParameterizedSparqlString;
import org.apache.jena.query.Query;
import org.apache.jena.query.QueryExecution;
import org.apache.jena.query.QuerySolution;
import org.apache.jena.query.ResultSetFormatter;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.sparql.exec.http.QueryExecutionHTTP;
import org.apache.jena.sparql.exec.http.UpdateExecutionHTTP;
import org.apache.jena.update.UpdateRequest;

/**
 * Thin access to one Fuseki dataset over the SPARQL protocol (Apache Jena). Queries are built
 * with {@link ParameterizedSparqlString}, never by concatenating input. Every failure becomes a
 * {@link StoreException}.
 */
public class FusekiClient {

    private final String queryEndpoint;
    private final String updateEndpoint;
    private final HttpClient httpClient;
    private final Duration queryTimeout;

    /**
     * @param datasetUrl dataset URL, for example http://fuseki:3030/schemas
     * @param httpClient HTTP client with a connect timeout
     * @param queryTimeout time limit of a query
     */
    public FusekiClient(String datasetUrl, HttpClient httpClient, Duration queryTimeout) {
        String base = datasetUrl.endsWith("/") ? datasetUrl.substring(0, datasetUrl.length() - 1) : datasetUrl;
        this.queryEndpoint = base + "/query";
        this.updateEndpoint = base + "/update";
        this.httpClient = httpClient;
        this.queryTimeout = queryTimeout;
    }

    /**
     * @param query a SELECT query
     * @return all solutions
     */
    public List<QuerySolution> select(ParameterizedSparqlString query) {
        try (QueryExecution exec = execution(query.asQuery())) {
            return ResultSetFormatter.toList(exec.execSelect());
        } catch (RuntimeException e) {
            throw new StoreException("SPARQL select failed", e);
        }
    }

    /**
     * @param query an ASK query
     * @return the answer
     */
    public boolean ask(ParameterizedSparqlString query) {
        try (QueryExecution exec = execution(query.asQuery())) {
            return exec.execAsk();
        } catch (RuntimeException e) {
            throw new StoreException("SPARQL ask failed", e);
        }
    }

    /**
     * @param query a CONSTRUCT query
     * @return the constructed model
     */
    public Model construct(ParameterizedSparqlString query) {
        try (QueryExecution exec = execution(query.asQuery())) {
            return exec.execConstruct();
        } catch (RuntimeException e) {
            throw new StoreException("SPARQL construct failed", e);
        }
    }

    /**
     * Runs an update request; Fuseki runs one request in one transaction.
     *
     * @param request the update request
     */
    public void update(UpdateRequest request) {
        try {
            UpdateExecutionHTTP.service(updateEndpoint)
                    .httpClient(httpClient)
                    .update(request)
                    .build()
                    .execute();
        } catch (RuntimeException e) {
            throw new StoreException("SPARQL update failed", e);
        }
    }

    private QueryExecution execution(Query query) {
        return QueryExecutionHTTP.service(queryEndpoint)
                .httpClient(httpClient)
                .query(query)
                .timeout(queryTimeout.toMillis(), TimeUnit.MILLISECONDS)
                .build();
    }
}
