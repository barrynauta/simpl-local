package eu.simpl.onboarding.request;

import eu.simpl.onboarding.api.Dtos.PageMetadataDto;
import eu.simpl.onboarding.api.Dtos.RequestPageDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RequestRepository;
import eu.simpl.onboarding.security.CurrentUser;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET /onboardingRequests: paging (decision D16), sorting and the published SearchFilterParameter filters as flat query
 * parameters. The APPLICANT sees only its own requests (D6).
 */
@Service
public class RequestSearch {

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    /** Published sort properties and the entity attributes they map to. */
    static final Map<String, String> SORTABLE = Map.ofEntries(
            Map.entry("id", "id"),
            Map.entry("creationTimestamp", "createdAt"),
            Map.entry("updateTimestamp", "updatedAt"),
            Map.entry("lastStatusUpdateTimestamp", "lastStatusUpdateAt"),
            Map.entry("organization", "organizationKey"),
            Map.entry("status", "status"),
            Map.entry("participantType", "participantType"),
            Map.entry("email", "applicantEmail"),
            Map.entry("contactEmail", "contactEmail"));

    /** The query parameters this operation reads; anything else answers 400. */
    public static final List<String> PARAMETERS = List.of(
            "page",
            "size",
            "sort",
            "status",
            "email",
            "organization",
            "participantType",
            "creationTimestampFrom",
            "creationTimestampTo",
            "updateTimestampFrom",
            "updateTimestampTo",
            "lastStatusUpdateTimestampFrom",
            "lastStatusUpdateTimestampTo");

    private static final DateTimeFormatter LENIENT_OFFSET = new DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .append(DateTimeFormatter.ISO_LOCAL_DATE)
            .optionalStart()
            .appendLiteral('T')
            .optionalEnd()
            .optionalStart()
            .appendLiteral(' ')
            .optionalEnd()
            .append(DateTimeFormatter.ISO_LOCAL_TIME)
            .appendOffset("+HH:MM:ss", "Z")
            .toFormatter(Locale.ROOT);

    private final RequestRepository requests;
    private final RequestMapper mapper;

    public RequestSearch(RequestRepository requests, RequestMapper mapper) {
        this.requests = requests;
        this.mapper = mapper;
    }

    /** The parsed search. */
    public record Query(
            int page,
            int size,
            List<String> sort,
            String status,
            String email,
            String organization,
            String participantType,
            Map<String, String> dates) {}

    @Transactional(readOnly = true)
    public RequestPageDto search(Query query, CurrentUser user) {
        if (query.page() < 0) {
            throw ApiException.invalid("'page' must be 0 or more");
        }
        if (query.size() < 1 || query.size() > MAX_SIZE) {
            throw ApiException.invalid("'size' must be 1 to " + MAX_SIZE);
        }
        Sort sort = sort(query.sort());
        Specification<RequestEntity> spec = specification(query, user);
        PageRequest request = PageRequest.of(query.page(), query.size(), sort);
        // a page past the 32-bit offset limit is past the last page: empty, with the real total
        Page<RequestEntity> page = request.getOffset() > Integer.MAX_VALUE
                ? new PageImpl<>(List.of(), request, requests.count(spec))
                : requests.findAll(spec, request);
        return new RequestPageDto(
                mapper.toDtos(page.getContent()),
                new PageMetadataDto(page.getSize(), page.getNumber(), page.getTotalElements(), page.getTotalPages()),
                page.isEmpty());
    }

    static Sort sort(List<String> criteria) {
        if (criteria == null || criteria.isEmpty()) {
            return Sort.by(Sort.Direction.ASC, "createdAt").and(Sort.by("id"));
        }
        List<Sort.Order> orders = new ArrayList<>();
        for (String criterion : criteria) {
            String[] parts = criterion.split(",");
            if (parts.length < 1 || parts.length > 2) {
                throw ApiException.invalid("'sort' must be property,(asc|desc)");
            }
            String property = SORTABLE.get(parts[0].trim());
            if (property == null) {
                throw ApiException.invalid("'sort' property is not supported: " + parts[0].trim());
            }
            Sort.Direction direction = Sort.Direction.ASC;
            if (parts.length == 2) {
                direction = Sort.Direction.fromOptionalString(parts[1].trim())
                        .orElseThrow(() -> ApiException.invalid("'sort' direction must be asc or desc"));
            }
            orders.add(new Sort.Order(direction, property));
        }
        orders.add(Sort.Order.asc("id"));
        return Sort.by(orders);
    }

    private static Specification<RequestEntity> specification(Query q, CurrentUser user) {
        List<Specification<RequestEntity>> parts = new ArrayList<>();
        if (!user.isNotary()) {
            parts.add((root, cq, cb) -> cb.equal(root.get("ownerSub"), user.sub()));
        }
        if (q.status() != null) {
            OnboardingStatus status = parseEnum(OnboardingStatus.class, q.status(), "status");
            parts.add((root, cq, cb) -> cb.equal(root.get("status"), status));
        }
        if (q.participantType() != null) {
            var type =
                    parseEnum(eu.simpl.onboarding.domain.ParticipantType.class, q.participantType(), "participantType");
            parts.add((root, cq, cb) -> cb.equal(root.get("participantType"), type));
        }
        if (q.email() != null) {
            String pattern = likePattern(q.email());
            parts.add((root, cq, cb) -> cb.like(cb.lower(root.get("applicantEmail")), pattern, '\\'));
        }
        if (q.organization() != null) {
            String pattern = likePattern(q.organization());
            parts.add((root, cq, cb) -> cb.like(root.get("organizationKey"), pattern, '\\'));
        }
        dateFilter(parts, q.dates(), "creationTimestamp", "createdAt");
        dateFilter(parts, q.dates(), "updateTimestamp", "updatedAt");
        dateFilter(parts, q.dates(), "lastStatusUpdateTimestamp", "lastStatusUpdateAt");
        return Specification.allOf(parts);
    }

    private static void dateFilter(
            List<Specification<RequestEntity>> parts, Map<String, String> dates, String name, String attribute) {
        String from = dates.get(name + "From");
        String to = dates.get(name + "To");
        if (from != null) {
            Instant instant = parseInstant(from, name + "From");
            parts.add((root, cq, cb) -> cb.greaterThanOrEqualTo(root.get(attribute), instant));
        }
        if (to != null) {
            Instant instant = parseInstant(to, name + "To");
            parts.add((root, cq, cb) -> cb.lessThanOrEqualTo(root.get(attribute), instant));
        }
    }

    /**
     * Parses a date-time filter. The published examples use '2000-01-23 04:56:07+00:00'; a '+' sent unencoded in a
     * query string arrives as a space, which is put back.
     */
    static Instant parseInstant(String value, String name) {
        String text = value.trim();
        if (text.length() > 19 && text.charAt(text.length() - 6) == ' ') {
            text = text.substring(0, text.length() - 6) + "+" + text.substring(text.length() - 5);
        }
        try {
            return OffsetDateTime.parse(text, LENIENT_OFFSET).toInstant();
        } catch (DateTimeParseException e) {
            throw ApiException.invalid("'" + name + "' must be a date-time with offset");
        }
    }

    static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String name) {
        try {
            return Enum.valueOf(type, value.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.invalid("'" + name + "' has an unknown value");
        }
    }

    /** Case-insensitive substring pattern with LIKE wildcards escaped. */
    static String likePattern(String value) {
        String lower = value.trim().toLowerCase(Locale.ROOT);
        StringBuilder escaped = new StringBuilder("%");
        for (char c : lower.toCharArray()) {
            if (c == '%' || c == '_' || c == '\\') {
                escaped.append('\\');
            }
            escaped.append(c);
        }
        return escaped.append('%').toString();
    }
}
