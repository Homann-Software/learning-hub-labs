package com.homannsoftware.workshop;

import jakarta.enterprise.concurrent.ManagedExecutorService;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.concurrent.*;
import static com.homannsoftware.workshop.Overview.now;

/** Synthetic checksums. No database or sleep in the measured calculations. */
final class CpuExperiment {
    private final ManagedExecutorService executor;
    private final ThreadMXBean clock = ManagementFactory.getThreadMXBean();

    CpuExperiment(ManagedExecutorService executor) { this.executor = executor; }

    record Sample(long start, long end, long cpuNs, long value, String thread) {}
    record Trial(long start, long end, Sample a, Sample b) {
        long wall() { return end - start; }
        long cpu() { return (a.cpuNs + b.cpuNs) / 1_000; }
        long excess() { return cpu() - wall(); }
    }

    private long cpuTime() {
        long ns = clock.getCurrentThreadCpuTime();
        if (ns < 0) throw new IllegalStateException("Thread CPU time unavailable");
        return ns;
    }

    private Sample calculate(long seed, CyclicBarrier gate) throws Exception {
        if (Thread.currentThread().isVirtual()) throw new IllegalStateException("Use platform threads");
        if (gate != null) gate.await(5, TimeUnit.SECONDS);
        long start = now();
        long before = cpuTime();
        long x = seed;
        for (int i = 0; i < 350_000_000; i++) {
            x ^= x << 13;
            x ^= x >>> 7;
            x ^= x << 17;
        }
        long delta = cpuTime() - before;
        if (delta <= 0) throw new IllegalStateException("Unusable CPU clock");
        return new Sample(start, now(), delta, x, Thread.currentThread().getName());
    }

    private Trial trial(boolean together) throws Exception {
        CyclicBarrier gate = together ? new CyclicBarrier(2) : null;
        long start = now();
        var a = executor.submit(() -> calculate(17, gate));
        try {
            Sample first = together ? null : a.get(30, TimeUnit.SECONDS);
            var b = executor.submit(() -> calculate(31, gate));
            try {
                if (together) first = a.get(30, TimeUnit.SECONDS);
                Sample second = b.get(30, TimeUnit.SECONDS);
                return new Trial(start, now(), first, second);
            } finally {
                if (!b.isDone()) b.cancel(true);
            }
        } finally {
            if (!a.isDone()) a.cancel(true);
        }
    }

    // Sample successive positive clock steps. This is an empirical guard, not an accuracy guarantee.
    private long tickUs() {
        long last = cpuTime(), max = 0, deadline = now() + 2_000_000;
        for (int i = 0; i < 12; i++) {
            long next;
            do {
                if (now() >= deadline) throw new IllegalStateException("CPU clock too coarse");
                next = cpuTime();
            } while (next == last);
            max = Math.max(max, next - last);
            last = next;
        }
        return (max + 999) / 1_000;
    }

    private String line(String name, Sample s) {
        return name + " start=" + s.start + " end=" + s.end + " cpuUs=" + s.cpuNs / 1_000
            + " value=" + s.value + " platform=true thread=" + s.thread + "\n";
    }

    private String report(String name, Trial t) {
        return line(name + "-A", t.a) + line(name + "-B", t.b)
            + name + " start=" + t.start + " end=" + t.end + " wallUs=" + t.wall()
            + " cpuUs=" + t.cpu() + " excessUs=" + t.excess() + "\n";
    }

    String run(String id) throws Exception {
        if (!clock.isCurrentThreadCpuTimeSupported() || !clock.isThreadCpuTimeEnabled()
                || Thread.currentThread().isVirtual()) {
            return id + " INCONCLUSIVE platform CPU clock unavailable\n";
        }
        long tick = tickUs();
        Trial serial = trial(false);
        StringBuilder out = new StringBuilder(id + " logicalCPUs=" + Runtime.getRuntime().availableProcessors()
            + " maxStepUs=" + tick + "\n" + report(id + " serial", serial));
        long floor = Math.max(100_000, Math.max(4 * tick, 2 * Math.abs(serial.excess())));
        boolean observed = true;
        for (int i = 1; i <= 3; i++) {
            Trial both = trial(true);
            if (serial.a.value != both.a.value || serial.b.value != both.b.value)
                throw new IllegalStateException("Checksums differ");
            long guard = Math.max(floor, both.wall() / 5);
            observed &= both.excess() > guard;
            out.append(report(id + " pair" + i, both))
               .append(id + " pair" + i + " guardUs=" + guard + " equal=true\n");
        }
        return out + id + " parallelism=" + (observed ? "OBSERVED" : "INCONCLUSIVE") + "\n";
    }
}
