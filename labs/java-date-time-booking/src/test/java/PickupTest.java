import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PickupTest {
    private static final String NORMAL = "2027-03-27 02:30";
    private static final String GAP = "2027-03-28 02:30";
    private static final String TWICE = "2027-10-31 02:30";

    private String session(boolean preview, String... lines) {
        var bytes = new ByteArrayOutputStream();
        Pickup.run(new Scanner(String.join("\n", lines)), new PrintStream(bytes), preview);
        return bytes.toString().replace("\r\n", "\n");
    }

    private void checkReceipt(String result, String local, String offset, String instant) {
        assertTrue(result.endsWith("Pickup confirmed\nLocal:  " + local +
                "\nZone:   Europe/Berlin\nOffset: " + offset + "\nUTC:    " + instant + "\n"), result);
    }

    @Test void normalTimeNeedsNoChoice() {
        System.out.println("Test JVM zone = " + ZoneId.systemDefault());
        String result = session(false, NORMAL);
        assertFalse(result.contains("Choose"));
        checkReceipt(result, NORMAL, "+01:00", "2027-03-27T01:30:00Z");
    }

    @Test void defaultsShiftTheGap() {
        assertTrue(session(true, GAP).contains("2027-03-28 03:30 +02:00"));
    }

    @Test void defaultsSelectTheFirstOccurrence() {
        assertTrue(session(true, TWICE).contains("2027-10-31 02:30 +02:00\nUTC: 2027-10-31T00:30:00Z"));
    }

    @Test void gapNeedsAnotherTime() {
        String result = session(false, GAP);
        assertTrue(result.contains("Please enter a different time."));
        assertFalse(result.contains("confirmed"));
        checkReceipt(session(false, GAP, "2027-03-28 03:00"),
                "2027-03-28 03:00", "+02:00", "2027-03-28T01:00:00Z");
    }

    @Test void overlapRequiresExplicitChoice() {
        String result = session(false, TWICE);
        assertTrue(result.contains("1) +02:00  2027-10-31T00:30:00Z\n2) +01:00  2027-10-31T01:30:00Z"));
        assertTrue(result.contains("No booking made."));
        assertFalse(result.contains("confirmed"));
    }

    @Test void firstPickup() {
        checkReceipt(session(false, TWICE, "1"), TWICE, "+02:00", "2027-10-31T00:30:00Z");
    }

    @Test void secondPickup() {
        checkReceipt(session(false, TWICE, "2"), TWICE, "+01:00", "2027-10-31T01:30:00Z");
    }

    @Test void badChoiceDoesNotBook() {
        assertFalse(session(false, TWICE, "0", "3", "abc").contains("confirmed"));
        checkReceipt(session(false, TWICE, "x", "2"), TWICE, "+01:00", "2027-10-31T01:30:00Z");
    }

    @Test void invalidOffsetFails() {
        var local = LocalDateTime.parse(TWICE, Pickup.FORMAT);
        assertEquals(List.of(ZoneOffset.ofHours(2), ZoneOffset.ofHours(1)),
                Pickup.options(local, Pickup.BERLIN));
        assertThrows(DateTimeException.class, () -> Pickup.resolve(local, ZoneOffset.UTC, Pickup.BERLIN));
    }

    @Test void badInputIsDifferentFromAGap() {
        for (String line : List.of("31/10/2027", "2027-02-29 12:00", "2027-03-28 25:00")) {
            String result = session(false, line);
            assertTrue(result.contains("Invalid date or time."));
            assertFalse(result.contains("skips"));
            assertFalse(result.contains("confirmed"));
            checkReceipt(session(false, line, NORMAL), NORMAL, "+01:00", "2027-03-27T01:30:00Z");
        }
    }
}
