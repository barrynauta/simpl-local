package eu.simpl.contract.common.security;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;

/** All operations of a service. A path matches when any template matches it; literal templates win. */
public class RouteTable {
    private final List<Route> routes;

    public RouteTable(List<Route> routes) {
        this.routes = List.copyOf(routes);
    }

    public List<Route> routes() {
        return routes;
    }

    /** The operations whose template matches the path, for any method. */
    public List<Route> onPath(String path) {
        List<Route> out = new ArrayList<>();
        for (Route r : routes) {
            if (r.pattern().matcher(path).matches()) {
                out.add(r);
            }
        }
        return out;
    }

    /** The operation for the method among those on the path; a template without variables wins. */
    public static Route forMethod(List<Route> onPath, String method) {
        Route best = null;
        for (Route r : onPath) {
            if (r.method().equals(method)
                    && (best == null || r.variables().size() < best.variables().size())) {
                best = r;
            }
        }
        return best;
    }

    public static Set<String> allow(List<Route> onPath) {
        Set<String> methods = new LinkedHashSet<>();
        for (Route r : onPath) {
            methods.add(r.method());
        }
        return methods;
    }

    public static Map<String, String> variables(Route route, String path) {
        Map<String, String> vars = new LinkedHashMap<>();
        Matcher m = route.pattern().matcher(path);
        if (m.matches()) {
            for (int i = 0; i < route.variables().size(); i++) {
                vars.put(route.variables().get(i), URLDecoder.decode(m.group(i + 1), StandardCharsets.UTF_8));
            }
        }
        return vars;
    }
}
