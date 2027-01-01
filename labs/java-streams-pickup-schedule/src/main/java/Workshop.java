import java.io.IOException;
import java.util.List;

public class Workshop {
    private static void show(String title, List<Pickup> rows) {
        System.out.println(title);
        for (Pickup p : rows) {
            String status = p.confirmed() ? "Confirmed" : "Cancelled";
            System.out.println(p.id() + "   " + p.time() + "   " + status);
        }
    }

    private static void run(String step) throws IOException {
        var pickups = Schedule.bookings();
        switch (step) {
            case "input" -> show("Input order", pickups);
            case "filter" -> show("After filter()", Schedule.confirmedOnly(pickups));
            case "loop" -> System.out.println("Loop, next three\n" + Schedule.withLoop(pickups, 3));
            case "limit" -> System.out.println("limit(3) then sorted()\n" + Schedule.limitFirst(pickups, 3));
            case "sort" -> System.out.println("sorted() then limit(3)\n" + Schedule.sortFirst(pickups, 3));
            case "four" -> {
                System.out.println("Four pickups");
                System.out.println("Limit first  " + Schedule.limitFirst(pickups, 4));
                System.out.println("Sort first   " + Schedule.sortFirst(pickups, 4));
            }
            case "refresh-demo" -> DemoData.refresh();
            default -> throw new IllegalArgumentException("Unknown step " + step);
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            for (String step : List.of("input", "filter", "loop", "limit", "sort", "four")) {
                run(step);
                System.out.println();
            }
        } else {
            run(args[0]);
        }
    }
}
