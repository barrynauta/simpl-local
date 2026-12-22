package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue;
import eu.europa.ec.simpl.domebridge.application.port.DomeCredentials;
import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.config.DataSpaceProperties;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.config.DomeProperties.Environment;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.SearchCriteria;
import eu.europa.ec.simpl.domebridge.support.ClientCredentials;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import okhttp3.HttpUrl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** The one place that speaks TMF620 v4 with DOME (AD-02, I8, I10). */
@Component
class Tmf620Catalogue implements DomeCatalogue {

    private static final Logger LOG = LoggerFactory.getLogger(Tmf620Catalogue.class);
    private static final String JSON_TYPE = "application/json";
    private static final String RETIRED = "retired";
    private static final String LIFECYCLE_STATUS = "lifecycleStatus";
    private static final int UNREADABLE = 502;
    private static final Pattern UNUSABLE = Pattern.compile("[\\p{Cntrl}\\p{Cs}]");

    private final DomeGateway gateway;
    private final Tmf620Translator translator;
    private final DomeProperties properties;
    private final DataSpaceProperties dataSpace;
    private final JsonMapper json;

    Tmf620Catalogue(
            DomeGateway gateway,
            Tmf620Translator translator,
            DomeProperties properties,
            DataSpaceProperties dataSpace,
            JsonMapper json) {
        this.gateway = gateway;
        this.translator = translator;
        this.properties = properties;
        this.dataSpace = dataSpace;
        this.json = json;
    }

    @Override
    public String linkTo(Environment environment, String domeOfferingId) {
        return DomeUrls.offering(environment, domeOfferingId).toString();
    }

    @Override
    public Page search(Environment environment, SearchCriteria criteria, DomeSchema searchSchema) {
        long offset = (long) criteria.page() * criteria.size();
        HttpUrl.Builder url = DomeUrls.offerings(environment).newBuilder();
        if (criteria.text() != null && !criteria.text().isBlank()) {
            url.addQueryParameter("q", criteria.text());
            url.addQueryParameter("qFields", String.join(",", properties.quickSearchAttributes()));
        }
        criteria.filters()
                .forEach((field, value) -> url.addQueryParameter(Tmf620Translator.filterParameter(field), value));
        url.addQueryParameter("offset", Long.toString(offset));
        url.addQueryParameter("limit", Integer.toString(criteria.size()));

        DomeAnswer answer = gateway.send(DomeChannel.SEARCH, get(DomeRequest.Operation.SEARCH, url.build()));
        JsonNode items = readArray(answer);
        return new Page(
                translator.toOfferings(items, environment, searchSchema, criteria.size()),
                total(answer.totalCount(), offset + items.size()));
    }

    @Override
    public Optional<String> lookUp(Environment environment, String aiServiceId) {
        HttpUrl url = DomeUrls.offerings(environment)
                .newBuilder()
                .addQueryParameter(properties.externalReference().attribute(), externalReference(aiServiceId))
                .build();
        JsonNode items = readArray(gateway.send(DomeChannel.LOOK_UP, get(DomeRequest.Operation.LOOK_UP, url)));
        List<JsonNode> live = items.valueStream()
                .filter(item -> !item.path("id").asString("").isBlank())
                .filter(item ->
                        !RETIRED.equalsIgnoreCase(item.path(LIFECYCLE_STATUS).asString("")))
                .sorted(Comparator.comparing(Tmf620Translator::lastUpdate).reversed())
                .toList();
        if (live.size() > 1) {
            LOG.warn("DOME holds {} live offerings for {}; the latest one is taken", live.size(), aiServiceId);
        }
        return live.stream().findFirst().map(item -> item.path("id").asString());
    }

    @Override
    public String requestToken(Environment environment, DomeCredentials credentials, Caller caller) {
        DomeRequest request = new DomeRequest(
                DomeRequest.Operation.TOKEN,
                "POST",
                HttpUrl.get(environment.tokenUrl()),
                Map.of("Authorization", ClientCredentials.basic(credentials.clientId(), credentials.clientSecret())),
                new DomeRequest.Body(ClientCredentials.MEDIA_TYPE, ClientCredentials.CLIENT_CREDENTIALS));
        DomeChannel channel = caller == Caller.REQUEST ? DomeChannel.CONNECTION_CHECK : DomeChannel.WRITE;
        return requireText(gateway.send(channel, request), "access_token");
    }

    @Override
    public String create(Environment environment, String accessToken, String aiServiceId, String payload) {
        ObjectNode offering = (ObjectNode) json.readTree(payload);
        offering.put(properties.externalReference().attribute(), externalReference(aiServiceId));
        DomeRequest request = write(
                DomeRequest.Operation.CREATE,
                "POST",
                DomeUrls.offerings(environment),
                accessToken,
                json.writeValueAsString(offering));
        return requireText(gateway.send(DomeChannel.WRITE, request), "id");
    }

    @Override
    public void patch(Environment environment, String accessToken, String domeOfferingId, String payload) {
        HttpUrl url = DomeUrls.offering(environment, domeOfferingId);
        gateway.send(DomeChannel.WRITE, write(DomeRequest.Operation.PATCH, "PATCH", url, accessToken, payload));
    }

    @Override
    public void retire(Environment environment, String accessToken, String domeOfferingId) {
        String body = json.writeValueAsString(Map.of(LIFECYCLE_STATUS, RETIRED));
        HttpUrl url = DomeUrls.offering(environment, domeOfferingId);
        gateway.send(DomeChannel.WRITE, write(DomeRequest.Operation.RETIRE, "PATCH", url, accessToken, body));
    }

    private String externalReference(String aiServiceId) {
        return dataSpace.id() + ":" + aiServiceId;
    }

    private static DomeRequest get(DomeRequest.Operation operation, HttpUrl url) {
        return new DomeRequest(operation, "GET", url, Map.of(), null);
    }

    private static DomeRequest write(
            DomeRequest.Operation operation, String method, HttpUrl url, String accessToken, String body) {
        return new DomeRequest(
                operation,
                method,
                url,
                Map.of("Authorization", "Bearer " + accessToken),
                new DomeRequest.Body(JSON_TYPE, body));
    }

    private JsonNode readArray(DomeAnswer answer) {
        JsonNode items = parse(answer);
        if (!items.isArray()) {
            throw new DomeException.Technical(UNREADABLE, "the answer is not a list of offerings");
        }
        return items;
    }

    private String requireText(DomeAnswer answer, String field) {
        String value = parse(answer).path(field).asString("");
        if (value.isBlank() || UNUSABLE.matcher(value).find()) {
            throw new DomeException.Technical("the answer of DOME has no usable " + field, null);
        }
        return value;
    }

    private JsonNode parse(DomeAnswer answer) {
        if (answer.body() == null) {
            throw new DomeException.Technical(UNREADABLE, "the answer is larger than 5 MB");
        }
        try {
            return json.readTree(answer.body());
        } catch (JacksonException e) {
            LOG.warn("DOME gave an answer that is not JSON", e);
            throw new DomeException.Technical(UNREADABLE, "the answer is not JSON");
        }
    }

    private static long total(String header, long fallback) {
        try {
            return header == null ? fallback : Math.max(0, Long.parseLong(header.trim()));
        } catch (NumberFormatException _) {
            return fallback;
        }
    }
}
