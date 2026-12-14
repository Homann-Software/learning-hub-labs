package com.homannsoftware.workshop;

import com.homannsoftware.workshop.catalog.api.EquipmentCatalog;
import com.homannsoftware.workshop.lending.api.Lending;
import jakarta.annotation.Resource;
import jakarta.enterprise.concurrent.ManagedExecutorService;
import jakarta.inject.Inject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

@WebServlet("/overview")
public class Overview extends HttpServlet {
    @Inject EquipmentCatalog catalog;
    @Inject Lending lending;
    @Resource(lookup = "java:comp/DefaultManagedExecutorService")
    ManagedExecutorService executor;

    private static final long ORIGIN = System.nanoTime();
    private final AtomicLong ids = new AtomicLong();
    private final CyclicBarrier visitors = new CyclicBarrier(2);

    static long now() { return (System.nanoTime() - ORIGIN) / 1_000; }

    record Read<T>(List<T> rows, String trace) {}
    record Page(Read<EquipmentCatalog.Item> items, Read<Lending.Entry> loans) {}

    private Read<EquipmentCatalog.Item> items(String id, CyclicBarrier gate) throws Exception {
        Probe probe = new Probe(gate, 180);
        return new Read<>(catalog.items(probe), probe.trace(id, "catalog"));
    }

    private Read<Lending.Entry> loans(String id, CyclicBarrier gate) throws Exception {
        Probe probe = new Probe(gate, 120);
        return new Read<>(lending.history(probe), probe.trace(id, "lending"));
    }

    private Page concurrent(String id, CyclicBarrier gate) throws Exception {
        var a = executor.submit(() -> items(id, gate));
        try {
            var b = executor.submit(() -> loans(id, gate));
            try {
                return new Page(a.get(8, TimeUnit.SECONDS), b.get(8, TimeUnit.SECONDS));
            } finally {
                if (!b.isDone()) b.cancel(true);
            }
        } finally {
            if (!a.isDone()) a.cancel(true);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long start = now();
        String id = "R" + ids.incrementAndGet();
        String mode = request.getParameter("mode");
        if (mode == null) mode = "sequential";
        response.setContentType("text/plain;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        try {
            String body;
            if (mode.equals("cpu")) {
                body = new CpuExperiment(executor).run(id);
            } else {
                Page page = switch (mode) {
                    case "sequential" -> new Page(items(id, null), loans(id, null));
                    case "visitors" -> new Page(items(id, visitors), loans(id, null));
                    case "concurrent" -> concurrent(id, null);
                    case "gated" -> concurrent(id, new CyclicBarrier(2));
                    default -> null;
                };
                if (page == null) { response.sendError(400); return; }
                body = page.items.trace + "\n" + page.loans.trace + "\n"
                    + "items=" + page.items.rows + "\nloans=" + page.loans.rows + "\n";
            }
            response.getWriter().print(id + " http start=" + start + " end=" + now()
                + " mode=" + mode + " thread=" + Thread.currentThread().getName() + "\n" + body);
        } catch (Exception problem) {
            if (problem instanceof InterruptedException) Thread.currentThread().interrupt();
            log(id + " failed", problem);
            response.sendError(503, "Lab failed. Check server log and barrier partners.");
        }
    }
}
