package eu.simpl.contract.common.web;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

/** Matches a request path against the live operations of a service. */
public class RouteTable {

    private final List<Entry> entries = new ArrayList<>();

    public RouteTable(List<Route> routes) {
        PathPatternParser parser = new PathPatternParser();
        for (Route route : routes) {
            entries.add(new Entry(route, parser.parse(route.template())));
        }
    }

    /** The routes whose template matches the path, most specific first. */
    public List<Match> match(String path) {
        PathContainer container = PathContainer.parsePath(path);
        List<Match> matches = new ArrayList<>();
        for (Entry entry : entries) {
            PathPattern.PathMatchInfo info = entry.pattern.matchAndExtract(container);
            if (info != null) {
                matches.add(new Match(entry.route, entry.pattern, info.getUriVariables()));
            }
        }
        matches.sort(Comparator.comparing(Match::pattern, PathPattern.SPECIFICITY_COMPARATOR));
        return matches;
    }

    public static Optional<Match> forMethod(List<Match> matches, String method) {
        return matches.stream().filter(m -> m.route().method().equals(method)).findFirst();
    }

    public static String allow(List<Match> matches) {
        TreeSet<String> methods = new TreeSet<>();
        matches.forEach(m -> methods.add(m.route().method()));
        return String.join(", ", methods);
    }

    public record Match(Route route, PathPattern pattern, Map<String, String> variables) {}

    private record Entry(Route route, PathPattern pattern) {}
}
