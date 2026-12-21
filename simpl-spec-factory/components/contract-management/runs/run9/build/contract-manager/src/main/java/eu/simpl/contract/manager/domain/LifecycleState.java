package eu.simpl.contract.manager.domain;

/** A lifecycle status with its process status. */
public record LifecycleState(LifecycleStatus lifecycle, ProcessStatus process) {}
