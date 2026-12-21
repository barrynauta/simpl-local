package eu.simpl.contract.common.config;

import eu.simpl.contract.common.web.Route;
import java.util.List;

/** The base path and live operations of a service, given by each service. */
public interface ServiceRoutes {

    String basePath();

    List<Route> routes();
}
