package eu.simpl.contract.common.security;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * One operation of the API: method, path template, how it authenticates, who may call it, which media types it
 * takes and gives, which query parameters it knows and how large its body may be.
 */
public record Route(
        String method,
        String template,
        String operationId,
        Auth auth,
        Set<String> allowed,
        List<String> consumes,
        boolean bodyRequired,
        List<String> produces,
        Set<String> query,
        long maxBody,
        Pattern pattern,
        List<String> variables) {

    public static final long JSON_LIMIT = 2L * 1024 * 1024;

    public static Builder of(String method, String template, String operationId) {
        return new Builder(method, template, operationId);
    }

    public boolean hasBody() {
        return !consumes.isEmpty();
    }

    /** Builder that keeps route declarations short and readable. */
    public static final class Builder {
        private final String method;
        private final String template;
        private final String operationId;
        private Auth auth = Auth.PUBLIC;
        private Set<String> allowed = Set.of();
        private List<String> consumes = List.of();
        private boolean bodyRequired;
        private List<String> produces = List.of("application/json");
        private Set<String> query = Set.of();
        private long maxBody = JSON_LIMIT;

        Builder(String method, String template, String operationId) {
            this.method = method;
            this.template = template;
            this.operationId = operationId;
        }

        public Builder apiKey(String... keyNames) {
            this.auth = Auth.API_KEY;
            this.allowed = Set.of(keyNames);
            return this;
        }

        public Builder bearer(String... roles) {
            this.auth = Auth.BEARER;
            this.allowed = Set.of(roles);
            return this;
        }

        public Builder json(boolean required) {
            this.consumes = List.of("application/json");
            this.bodyRequired = required;
            return this;
        }

        public Builder multipart(long limit) {
            this.consumes = List.of("multipart/form-data");
            this.bodyRequired = true;
            this.maxBody = limit;
            return this;
        }

        public Builder produces(String... types) {
            this.produces = List.of(types);
            return this;
        }

        public Builder query(String... names) {
            this.query = Set.of(names);
            return this;
        }

        public Route build() {
            StringBuilder regex = new StringBuilder("^");
            var vars = new java.util.ArrayList<String>();
            for (String seg : template.substring(1).split("/")) {
                regex.append('/');
                if (seg.startsWith("{") && seg.endsWith("}")) {
                    vars.add(seg.substring(1, seg.length() - 1));
                    regex.append("([^/]+)");
                } else {
                    regex.append(Pattern.quote(seg));
                }
            }
            regex.append('$');
            return new Route(
                    method,
                    template,
                    operationId,
                    auth,
                    allowed,
                    consumes,
                    bodyRequired,
                    produces,
                    query,
                    maxBody,
                    Pattern.compile(regex.toString()),
                    List.copyOf(vars));
        }
    }
}
