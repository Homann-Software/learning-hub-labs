import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// Publishing helper for the six fixed rows. The scheduling logic lives in Schedule.
public class DemoData {
    static final Path FILE = Path.of("demo", "index.html");
    static final String START = "<script type=\"application/json\" id=\"java-data\">";
    static final String END = "</script>";

    // This small format uses only the single-letter IDs of our workshop.
    private static String quote(String id) {
        if (!id.matches("[A-Z]")) {
            throw new IllegalArgumentException("Expected one uppercase letter");
        }
        return "\"" + id + "\"";
    }

    private static String ids(List<String> values) {
        return values.stream().map(DemoData::quote).collect(Collectors.joining(",", "[", "]"));
    }

    private static String rows(List<Pickup> pickups) {
        return ids(pickups.stream().map(Pickup::id).toList());
    }

    static String json() {
        var all = Schedule.bookings();
        var input = new ArrayList<String>();
        for (Pickup p : all) {
            input.add("{\"id\":" + quote(p.id()) + ",\"time\":\"" + p.time()
                    + "\",\"confirmed\":" + p.confirmed() + "}");
        }
        var filtered = Schedule.confirmedOnly(all);
        var sorted = filtered.stream().sorted(Schedule.byTime).toList();
        var cases = new ArrayList<String>();
        for (int n = 1; n <= 5; n++) {
            var limited = filtered.stream().limit(n).toList();
            cases.add("{\"n\":" + n + ",\"limited\":" + rows(limited)
                    + ",\"limitFirst\":" + ids(Schedule.limitFirst(all, n))
                    + ",\"sortFirst\":" + ids(Schedule.sortFirst(all, n)) + "}");
        }
        return "{\"input\":[" + String.join(",", input) + "],\"filtered\":" + rows(filtered)
                + ",\"sorted\":" + rows(sorted) + ",\"cases\":[" + String.join(",", cases) + "]}";
    }

    static String updated(String html) {
        int start = html.indexOf(START);
        int end = html.indexOf(END, start);
        if (start < 0 || end < 0) {
            throw new IllegalArgumentException("Missing Java data block");
        }
        return html.substring(0, start + START.length()) + json() + html.substring(end);
    }

    static void refresh() throws IOException {
        Files.writeString(FILE, updated(Files.readString(FILE)));
        System.out.println("Updated demo/index.html");
    }
}
