package eu.simpl.contract.manager.web;

import static eu.simpl.contract.manager.config.ManagerConfig.BASE;

import eu.simpl.contract.common.web.Params;
import eu.simpl.contract.manager.service.QueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /reporting/contractStatistics (D24), monitoring key with scope 'statistics'. */
@RestController
public class ReportingController {
    private final QueryService query;

    public ReportingController(QueryService query) {
        this.query = query;
    }

    @GetMapping(BASE + "/reporting/contractStatistics")
    public ResponseEntity<Object> statistics() {
        return Params.json(200, query.statistics());
    }
}
