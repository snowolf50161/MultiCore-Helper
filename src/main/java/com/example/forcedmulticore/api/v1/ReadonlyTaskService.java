package com.example.forcedmulticore.api.v1;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;

/** Shared-pool ownership remains in Helper. Does not create threads or expose shutdown. */
public final class ReadonlyTaskService implements HelperComputeService {
    private final String version;
    private final int perAddonLimit;
    private final int totalLimit;
    private final Map<String, Semaphore> addons = new HashMap<>();
    private Executor executor;
    private Semaphore total;
    private long generation;

    public ReadonlyTaskService(String version, int perAddonLimit, int totalLimit) {
        this.version = Objects.requireNonNull(version);
        if (perAddonLimit < 1 || totalLimit < perAddonLimit) throw new IllegalArgumentException("Invalid quotas");
        this.perAddonLimit = perAddonLimit;
        this.totalLimit = totalLimit;
    }

    /** Helper lifecycle only. Never pass a direct/caller-runs executor. */
    public synchronized void start(Executor sharedPool) {
        stop();
        executor = Objects.requireNonNull(sharedPool);
        total = new Semaphore(totalLimit);
    }

    /** Invalidates all existing facades. Running jobs may finish; their results must be discarded by clients. */
    public synchronized void stop() {
        executor = null;
        generation++;
        addons.clear();
    }

    @Override public int apiMajor() { return 1; }
    @Override public String helperVersion() { return version; }
    @Override public synchronized boolean isServerActive() { return executor != null; }

    @Override public synchronized Executor readonlyExecutor(String addonId) {
        if (addonId == null || !addonId.matches("[a-z][a-z0-9_-]{1,63}"))
            throw new IllegalArgumentException("Invalid addon id");
        if (executor == null) throw new RejectedExecutionException("Helper server pool is unavailable");
        // Bound registration cardinality as well as queued task count.
        if (!addons.containsKey(addonId) && addons.size() >= 16)
            throw new RejectedExecutionException("Helper addon registration capacity");
        Semaphore quota = addons.computeIfAbsent(addonId, ignored -> new Semaphore(perAddonLimit));
        long epoch = generation;
        return work -> dispatch(epoch, quota, work);
    }

    private synchronized void dispatch(long epoch, Semaphore quota, Runnable work) {
        Objects.requireNonNull(work);
        if (executor == null || epoch != generation)
            throw new RejectedExecutionException("Helper server generation changed; reacquire facade");
        if (!quota.tryAcquire()) throw new RejectedExecutionException("Helper per-addon quota reached");
        Semaphore sharedQuota = total;
        if (!sharedQuota.tryAcquire()) {
            quota.release();
            throw new RejectedExecutionException("Helper total addon quota reached");
        }
        try {
            executor.execute(() -> {
                try {
                    // Complete callbacks even after stop so a queued client can release its accounting.
                    // Client must invalidate/cancel its scheduler before any result can be committed.
                    work.run();
                } finally { quota.release(); sharedQuota.release(); }
            });
        } catch (RuntimeException failure) {
            quota.release(); sharedQuota.release();
            throw failure;
        }
    }
}
