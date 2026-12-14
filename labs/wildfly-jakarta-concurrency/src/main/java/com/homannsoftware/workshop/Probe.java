package com.homannsoftware.workshop;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;

/** Test instrumentation. Called from inside each module's read method. */
public final class Probe implements ReadDelay {
    private final CyclicBarrier barrier;
    private final int delayMs;
    private long start, released, resumed;

    public Probe(CyclicBarrier barrier, int delayMs) {
        this.barrier = barrier;
        this.delayMs = delayMs;
    }

    public void simulateRead() throws Exception {
        start = Overview.now();
        if (barrier != null) barrier.await(5, TimeUnit.SECONDS);
        released = Overview.now();
        Thread.sleep(delayMs);
        resumed = Overview.now();
    }

    public String trace(String id, String task) {
        long end = Overview.now();
        return id + " " + task + " start=" + start + " released=" + released
            + " resumed=" + resumed + " end=" + end + " simulatedMs=" + delayMs
            + " thread=" + Thread.currentThread().getName();
    }
}
