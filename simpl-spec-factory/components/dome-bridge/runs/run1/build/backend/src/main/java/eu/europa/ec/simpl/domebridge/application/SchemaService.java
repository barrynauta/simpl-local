package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.SchemaManager;
import eu.europa.ec.simpl.domebridge.application.port.SchemaManager.SchemaManagerException;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/** The DOME schemas in memory: loaded from the release, read from the Schema Manager (D12, V30). */
@Service
public class SchemaService {

    private static final Logger LOG = LoggerFactory.getLogger(SchemaService.class);
    private static final Map<DomeSchemaType, String> SHIPPED = Map.of(
            DomeSchemaType.DOME_SEARCH, "/schemas/dome-search-1.0.json",
            DomeSchemaType.DOME_PUBLICATION, "/schemas/dome-publication-1.0.json");

    private final SchemaManager schemaManager;
    private final Map<DomeSchemaType, DomeSchema> shipped = new EnumMap<>(DomeSchemaType.class);
    private final Map<DomeSchemaType, DomeSchema> inMemory = new ConcurrentHashMap<>();

    public SchemaService(SchemaManager schemaManager, JsonMapper json) throws IOException {
        this.schemaManager = schemaManager;
        for (Map.Entry<DomeSchemaType, String> entry : SHIPPED.entrySet()) {
            try (InputStream file = SchemaService.class.getResourceAsStream(entry.getValue())) {
                shipped.put(entry.getKey(), json.readValue(file, DomeSchema.class));
            }
        }
    }

    /**
     * Loads the schema shipped with this release into the Schema Manager.
     *
     * @throws ProblemException schemaNotLoaded when the Schema Manager does not take it
     */
    public DomeSchema load(DomeSchemaType type) {
        try {
            return keep(schemaManager.load(shipped.get(type)));
        } catch (SchemaManagerException e) {
            throw notLoaded(type, e);
        }
    }

    /**
     * The schema in memory, read from the Schema Manager when it is not there.
     *
     * @throws ProblemException schemaNotLoaded when it is not in memory and cannot be read
     */
    public DomeSchema require(DomeSchemaType type) {
        DomeSchema known = inMemory.get(type);
        if (known != null) {
            return known;
        }
        try {
            return keep(schemaManager.read(type));
        } catch (SchemaManagerException e) {
            throw notLoaded(type, e);
        }
    }

    /** Reads both schemas and takes over a new version; what is in memory stays when the read fails. */
    public void checkVersions() {
        for (DomeSchemaType type : DomeSchemaType.values()) {
            try {
                DomeSchema former = inMemory.get(type);
                DomeSchema current = keep(schemaManager.read(type));
                if (!current.equals(former)) {
                    LOG.info("Schema {} version {} is in memory", type, current.version());
                }
            } catch (SchemaManagerException e) {
                LOG.info("Schema {} was not read: {}", type, e.getMessage());
            }
        }
    }

    private DomeSchema keep(DomeSchema schema) {
        inMemory.put(schema.type(), schema);
        return schema;
    }

    private static ProblemException notLoaded(DomeSchemaType type, SchemaManagerException cause) {
        LOG.warn("Schema {} could not be loaded: {}", type, cause.getMessage(), cause);
        return new ProblemException(ProblemType.SCHEMA_NOT_LOADED);
    }
}
