package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.domain.ParticipantTypeEntity;
import eu.europa.ec.simpl.onboarding.repo.ParticipantTypeRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** The four participant types (D33); fixed reference data, read once from the store. */
@Component
public class ParticipantTypes {

    private final ParticipantTypeRepository repo;
    private final Map<UUID, ParticipantTypeEntity> byId = new ConcurrentHashMap<>();

    public ParticipantTypes(ParticipantTypeRepository repo) {
        this.repo = repo;
    }

    public List<ParticipantTypeEntity> all() {
        return repo.findAllByOrderByValueAsc();
    }

    public Optional<ParticipantTypeEntity> byId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        ParticipantTypeEntity cached = byId.get(id);
        if (cached != null) {
            return Optional.of(cached);
        }
        Optional<ParticipantTypeEntity> found = repo.findById(id);
        found.ifPresent(p -> byId.put(id, p));
        return found;
    }

    public Optional<ParticipantTypeEntity> byValue(String value) {
        return value == null ? Optional.empty() : repo.findByValueIgnoreCase(value.trim());
    }

    /** The value of a type, for logs; null when unknown. */
    public String value(UUID id) {
        return byId(id).map(p -> p.value).orElse(null);
    }
}
