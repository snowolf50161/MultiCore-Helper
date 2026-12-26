package com.example.forcedmulticore.api.v1;

import java.util.concurrent.Executor;

/** Public version-1 contract. Tasks must use immutable data and never access a live world. */
public interface HelperComputeService {
    int apiMajor();
    String helperVersion();
    boolean isServerActive();
    /** Bounded generation-bound facade. Rejection never executes a task on the caller. */
    Executor readonlyExecutor(String addonId);
}
