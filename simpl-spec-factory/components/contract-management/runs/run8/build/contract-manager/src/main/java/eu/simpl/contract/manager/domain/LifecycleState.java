package eu.simpl.contract.manager.domain;

/**
 * A pair of lifecycle status and process status.
 *
 * @param lifecycle lifecycle status
 * @param process process status
 */
public record LifecycleState(LifecycleStatus lifecycle, ProcessStatus process) {}
