package com.example.forcedmulticore.api.v1;

import java.util.ArrayDeque;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

public final class HelperApiTest {
    private static int assertions;
    private static void check(boolean ok) {
        assertions++; if (!ok) throw new AssertionError("API assertion " + assertions);
    }
    private static void rejected(Runnable action) {
        try { action.run(); } catch (RejectedExecutionException expected) { check(true); return; }
        throw new AssertionError("Expected rejection");
    }
    public static void main(String[] args) {
        var service = new ReadonlyTaskService("1.1.0", 2, 3);
        check(service.apiMajor() == 1 && service.helperVersion().equals("1.1.0"));
        check(!service.isServerActive());
        rejected(() -> service.readonlyExecutor("mcce"));
        var queue = new ArrayDeque<Runnable>();
        service.start(queue::add);
        var a = service.readonlyExecutor("mcce");
        var aAgain = service.readonlyExecutor("mcce");
        var b = service.readonlyExecutor("another-addon");
        var count = new AtomicInteger();
        a.execute(count::incrementAndGet); aAgain.execute(count::incrementAndGet);
        check(count.get() == 0);
        rejected(() -> a.execute(count::incrementAndGet));
        b.execute(count::incrementAndGet);
        rejected(() -> b.execute(count::incrementAndGet));
        queue.remove().run(); a.execute(count::incrementAndGet);
        while (!queue.isEmpty()) queue.remove().run();
        check(count.get() == 4);
        a.execute(() -> { throw new IllegalStateException("intentional task fault"); });
        try { queue.remove().run(); } catch (IllegalStateException expected) { check(true); }
        a.execute(count::incrementAndGet); queue.remove().run(); check(count.get() == 5);
        service.stop(); check(!service.isServerActive());
        rejected(() -> a.execute(count::incrementAndGet));
        service.start(queue::add);
        rejected(() -> a.execute(count::incrementAndGet));
        var fresh = service.readonlyExecutor("mcce"); fresh.execute(count::incrementAndGet);
        queue.remove().run(); check(count.get() == 6);
        service.start(r -> { throw new RejectedExecutionException(); });
        var reject = service.readonlyExecutor("mcce");
        rejected(() -> reject.execute(count::incrementAndGet));
        rejected(() -> reject.execute(count::incrementAndGet));
        check(count.get() == 6);
        System.out.println("PASS " + assertions + " Helper API assertions");
    }
}
