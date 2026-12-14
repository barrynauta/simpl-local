package eu.europa.ec.simpl.onboarding.service;

import java.util.UUID;

/** Published when a request moved to EVALUATING; the engine starts after the commit. */
public record EvaluationRequested(UUID requestId) {}
