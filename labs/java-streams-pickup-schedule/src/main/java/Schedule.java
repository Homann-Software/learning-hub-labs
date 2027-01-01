import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Schedule {
    public static final Comparator<Pickup> byTime =
        Comparator.comparing(Pickup::time)
                  .thenComparing(Pickup::id);

    public static List<Pickup> bookings() {
        return List.of(
            new Pickup("A", LocalTime.of(10, 30), true),
            new Pickup("B", LocalTime.of(8, 15), false),
            new Pickup("C", LocalTime.of(9, 0), true),
            new Pickup("D", LocalTime.of(11, 15), true),
            new Pickup("E", LocalTime.of(8, 30), true),
            new Pickup("F", LocalTime.of(9, 30), true)
        );
    }

    public static List<String> withLoop(List<Pickup> pickups, int n) {
        if (n < 0) {
            throw new IllegalArgumentException("Negative limit");
        }
        var confirmed = new ArrayList<Pickup>();
        for (Pickup pickup : pickups) {
            if (pickup.confirmed()) {
                confirmed.add(pickup);
            }
        }
        confirmed.sort(byTime);

        var ids = new ArrayList<String>();
        for (Pickup pickup : confirmed) {
            if (ids.size() == n) {
                break;
            }
            ids.add(pickup.id());
        }
        return List.copyOf(ids);
    }

    public static List<Pickup> confirmedOnly(List<Pickup> pickups) {
        return pickups.stream()
            .filter(Pickup::confirmed)
            .toList();
    }

    // Which confirmed rows appeared first in the input?
    public static List<String> limitFirst(List<Pickup> pickups, int n) {
        return pickups.stream()
            .filter(Pickup::confirmed)
            .limit(n)
            .sorted(byTime)
            .map(Pickup::id)
            .toList();
    }

    // Which customers are due first?
    public static List<String> sortFirst(List<Pickup> pickups, int n) {
        return pickups.stream()
            .filter(Pickup::confirmed)
            .sorted(byTime)
            .limit(n)
            .map(Pickup::id)
            .toList();
    }
}
