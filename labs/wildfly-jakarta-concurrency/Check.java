import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.*;
import java.util.regex.*;

class Check {
    static final HttpClient CLIENT = HttpClient.newHttpClient();
    static final String BASE = "http://127.0.0.1:8180/workshop/overview?mode=";

    static void require(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    static CompletableFuture<String> call(String mode) {
        var request = HttpRequest.newBuilder(URI.create(BASE + mode)).timeout(Duration.ofSeconds(90)).build();
        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
            require(response.statusCode() == 200, mode + " HTTP " + response.statusCode());
            return response.body();
        });
    }

    static long field(String line, String name) {
        Matcher m = Pattern.compile(" " + name + "=(-?\\d+)").matcher(line);
        require(m.find(), line + " lacks " + name);
        return Long.parseLong(m.group(1));
    }

    record Span(long start, long end) {
        Span(String line) { this(field(line, "start"), field(line, "end")); }
        boolean overlaps(Span s) { return Math.max(start,s.start) < Math.min(end,s.end); }
        boolean contains(Span s) { return start <= s.start && s.start <= s.end && s.end <= end; }
    }

    static String data(String body) {
        return body.substring(body.indexOf("items="));
    }

    static String[] read(String body, boolean together) {
        System.out.print(body);
        String[] r = body.lines().toArray(String[]::new);
        String id = r[0].split(" ")[0];
        require(r.length == 5 && r[1].startsWith(id+" catalog ") && r[2].startsWith(id+" lending "), "IDs");
        require(r[3].contains("Cordless drill") && r[4].contains("Sam"), "fixtures");
        Span http = new Span(r[0]), a = new Span(r[1]), b = new Span(r[2]);
        require(http.contains(a) && http.contains(b), "outside HTTP");
        for (int i=1; i<=2; i++) {
            require(field(r[i],"start") <= field(r[i],"released")
                && field(r[i],"released") < field(r[i],"resumed")
                && field(r[i],"resumed") <= field(r[i],"end"), "phases");
        }
        if (together) {
            require(a.overlaps(b), "both reads must start before either ends");
            require(Math.max(field(r[1],"released"),field(r[2],"released"))
                  < Math.min(field(r[1],"resumed"),field(r[2],"resumed")), "waits must overlap");
        } else require(a.end <= b.start, "reads must be sequential");
        return r;
    }

    static void visitors() {
        var first = call("visitors");
        var second = call("visitors");
        var a = read(first.join(), false);
        var b = read(second.join(), false);
        require(!a[0].split(" ")[0].equals(b[0].split(" ")[0]), "distinct requests");
        require(new Span(a[0]).overlaps(new Span(b[0])) && new Span(a[1]).overlaps(new Span(b[1])), "visitors");
        require(data(first.join()).equals(data(second.join())), "different data");
        System.out.println("PASS two requests overlap, each reads in order");
    }

    static void reads() {
        String baseline = call("sequential").join();
        read(baseline, false);
        String pair = call("gated").join();
        read(pair, true);
        String plain = call("concurrent").join();
        require(data(baseline).equals(data(pair)) && data(pair).equals(data(plain)), "different data");
        System.out.println("PASS two reads and waits overlap, all three payloads equal");
    }

    static void cpu() {
        String body = call("cpu").join();
        System.out.print(body);
        if (body.contains("clock unavailable")) { System.out.println("SKIP CPU measurement"); return; }
        String[] lines = body.lines().toArray(String[]::new);
        boolean observed = true;
        for (int i=0; i<=3; i++) {
            int k = i == 0 ? 2 : 5 + 4*(i-1);
            Span window = new Span(lines[k+2]);
            long sum = 0;
            for (int j=0; j<2; j++) {
                String s = lines[k+j];
                require(s.contains("platform=true") && window.contains(new Span(s)), "thread/window");
                require(field(s,"value")==field(lines[2+j],"value"), "different result");
                sum += field(s,"cpuUs");
            }
            long wall = field(lines[k+2],"wallUs"), total = field(lines[k+2],"cpuUs");
            require(wall==window.end-window.start && total>=sum && total<=sum+1, "accounting");
            if (i==0) require(new Span(lines[k]).end<=new Span(lines[k+1]).start, "serial control");
            else observed &= total-wall > field(lines[k+3],"guardUs");
        }
        require(body.contains("parallelism="+(observed ? "OBSERVED" : "INCONCLUSIVE")), "classification");
        System.out.println("PASS same two results, platform threads, windows and sums checked");
    }

    public static void main(String[] args) {
        switch (args.length == 0 ? "all" : args[0]) {
            case "visitors" -> visitors();
            case "reads" -> reads();
            case "cpu" -> cpu();
            case "all" -> { visitors(); reads(); cpu(); }
            default -> throw new IllegalArgumentException("visitors | reads | cpu | all");
        }
    }
}
