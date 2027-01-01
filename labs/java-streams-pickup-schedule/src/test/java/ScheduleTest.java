import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleTest {
    private final List<Pickup> input = Schedule.bookings();

    @Test
    void sixRowsInInputOrder() {
        assertEquals(List.of(
            new Pickup("A", LocalTime.parse("10:30"), true),
            new Pickup("B", LocalTime.parse("08:15"), false),
            new Pickup("C", LocalTime.parse("09:00"), true),
            new Pickup("D", LocalTime.parse("11:15"), true),
            new Pickup("E", LocalTime.parse("08:30"), true),
            new Pickup("F", LocalTime.parse("09:30"), true)
        ), input);
    }

    @Test
    void cancellationDoesNotTakeASlot() {
        var kept = Schedule.confirmedOnly(input);
        assertEquals(List.of("A", "C", "D", "E", "F"), kept.stream().map(Pickup::id).toList());
        assertEquals(kept, input.stream().filter(pickup -> pickup.confirmed()).toList());
    }

    @Test
    void loopPreparesTheRightKeys() {
        assertEquals(List.of("E", "C", "F"), Schedule.withLoop(input, 3));
    }

    @Test
    void aSizeCheckCanPassForTheWrongSchedule() {
        var result = Schedule.limitFirst(input, 3);
        assertEquals(3, result.size());
        assertEquals(List.of("C", "A", "D"), result);
        assertNotEquals(List.of("E", "C", "F"), result);
    }

    @Test
    void prepareTheNextThreeConfirmedCarsInOrder() {
        var result = Schedule.sortFirst(input, 3);
        assertEquals(
            List.of("E", "C", "F"),
            result
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void compareWithIndependentAnswers(int n) {
        var first = List.of("A", "CA", "CAD", "ECAD", "ECFAD");
        var earliest = List.of("E", "EC", "ECF", "ECFA", "ECFAD");
        assertEquals(List.of(first.get(n - 1).split("")), Schedule.limitFirst(input, n));
        assertEquals(List.of(earliest.get(n - 1).split("")), Schedule.sortFirst(input, n));
        assertEquals(Schedule.sortFirst(input, n), Schedule.withLoop(input, n));
    }

    private void expectAll(List<Pickup> rows, int n, List<String> expected) {
        assertEquals(expected, Schedule.withLoop(rows, n));
        assertEquals(expected, Schedule.limitFirst(rows, n));
        assertEquals(expected, Schedule.sortFirst(rows, n));
    }

    @Test
    void emptyList() {
        expectAll(List.of(), 3, List.of());
    }

    @Test
    void allCancelled() {
        expectAll(List.of(input.get(1), new Pickup("G", LocalTime.NOON, false)), 3, List.of());
    }

    @Test
    void fewerThanRequested() {
        expectAll(input, 8, List.of("E", "C", "F", "A", "D"));
    }

    @Test
    void idBreaksTiesEvenAtTheCutoff() {
        var tied = List.of(new Pickup("Z", LocalTime.NOON, true),
                           new Pickup("G", LocalTime.NOON, true));
        expectAll(tied, 2, List.of("G", "Z"));
        assertEquals(List.of("G"), Schedule.sortFirst(tied, 1));
        assertEquals(List.of("G"), Schedule.withLoop(tied, 1));
        assertEquals(List.of("Z"), Schedule.limitFirst(tied, 1));
    }

    @Test
    void zeroLimit() {
        expectAll(input, 0, List.of());
    }

    @Test
    void negativeLimitIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> Schedule.withLoop(input, -1));
        assertThrows(IllegalArgumentException.class, () -> Schedule.limitFirst(input, -1));
        assertThrows(IllegalArgumentException.class, () -> Schedule.sortFirst(input, -1));
    }

    @Test
    void sourceStaysInInputOrder() {
        var mutable = new ArrayList<>(input);
        Schedule.withLoop(mutable, 3);
        assertEquals(input, mutable);
        Schedule.limitFirst(mutable, 3);
        assertEquals(input, mutable);
        Schedule.sortFirst(mutable, 3);
        assertEquals(input, mutable);
    }

    @Test
    void resultIsUnmodifiable() {
        var ids = Schedule.sortFirst(input, 3);
        assertThrows(UnsupportedOperationException.class, () -> ids.add("X"));
    }

    @Test
    void changingTheInputOrderCanChangeOnlyTheFirstSelection() {
        var reversed = input.reversed();
        assertEquals(List.of("E", "F", "D"), Schedule.limitFirst(reversed, 3));
        assertEquals(List.of("E", "C", "F"), Schedule.sortFirst(reversed, 3));
    }

    @Test
    void offlineDemoContainsExactlyTheJavaResults() throws IOException {
        var page = Files.readString(DemoData.FILE);
        assertEquals(page, DemoData.updated(page), "Refresh the demo data with the JAR");
    }
}
