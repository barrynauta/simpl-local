package eu.europa.ec.simpl.domebridge.application.port;

import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import java.time.Duration;
import java.util.Optional;

/** Store of the work items. A method that changes a claimed item answers false when the lease was lost. */
public interface WorkItemRepository {

    /**
     * Adds work that may start at once.
     *
     * @param audited the end of the work gets its own audit entry
     */
    void add(
            WorkItem.Kind kind,
            String aiServiceId,
            String payload,
            boolean audited,
            String requestedBy,
            String correlationId);

    /**
     * Takes the item that has been due the longest and is held by no replica. A new try is counted; a try taken over from
     * a replica that stopped is not counted again.
     */
    Optional<WorkItem> claim(Duration lease);

    /** Stores the progress of the current try and extends the lease. */
    boolean saveProgress(WorkItem item, Duration lease);

    /** Gives the item back for a next try after the delay. */
    boolean release(WorkItem item, Duration delay);

    /** Removes finished work. */
    boolean remove(WorkItem item);
}
