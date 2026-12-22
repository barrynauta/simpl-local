package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.WorkItemRepository;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Takes due work items one by one; every item gets its turn, the longest waiting first. */
@Service
public class WorkRunner {

    private static final Logger LOG = LoggerFactory.getLogger(WorkRunner.class);

    private final WorkItemRepository workItems;
    private final PublicationWork publicationWork;
    private final DeactivationWork deactivationWork;
    private final DomeProperties properties;

    WorkRunner(
            WorkItemRepository workItems,
            PublicationWork publicationWork,
            DeactivationWork deactivationWork,
            DomeProperties properties) {
        this.workItems = workItems;
        this.publicationWork = publicationWork;
        this.deactivationWork = deactivationWork;
        this.properties = properties;
    }

    /** Works until no item is due. */
    public void runDueItems() {
        Optional<WorkItem> due = workItems.claim(properties.publication().lease());
        while (due.isPresent()) {
            run(due.get());
            due = workItems.claim(properties.publication().lease());
        }
    }

    private void run(WorkItem item) {
        TraceContext.resume(item.correlationId());
        try {
            if (item.kind() == WorkItem.Kind.DEACTIVATE) {
                deactivationWork.process(item);
            } else {
                publicationWork.process(item);
            }
        } catch (LeaseLostException e) {
            LOG.warn("Work item {} was taken over by another replica", item.id(), e);
        } finally {
            TraceContext.close();
        }
    }
}
