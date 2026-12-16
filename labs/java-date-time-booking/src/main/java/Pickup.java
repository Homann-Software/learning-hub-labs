import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class Pickup {
    static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
    static final DateTimeFormatter FORMAT = DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    static List<ZoneOffset> options(LocalDateTime local, ZoneId zone) {
        return zone.getRules().getValidOffsets(local);
    }

    static ZonedDateTime resolve(LocalDateTime local, ZoneOffset offset, ZoneId zone) {
        return ZonedDateTime.ofStrict(local, offset, zone);
    }

    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("defaults"))) {
            System.out.println("Usage: java -jar target/pickup.jar [defaults]");
            return;
        }
        run(new Scanner(System.in), System.out, args.length == 1);
    }

    static void run(Scanner input, PrintStream out, boolean preview) {
        out.println(preview ? "atZone() preview | Europe/Berlin" : "Night pickup | Europe/Berlin");
        while (true) {
            out.print("Date and time: ");
            if (!input.hasNextLine()) {
                out.println("No booking made.");
                return;
            }
            LocalDateTime local;
            try {
                local = LocalDateTime.parse(input.nextLine(), FORMAT);
            } catch (DateTimeParseException e) {
                out.println("Invalid date or time.");
                out.println("Use YYYY-MM-DD HH:MM (24-hour).");
                continue;
            }

            if (preview) {
                ZonedDateTime result = local.atZone(BERLIN);
                out.println("atZone() gives");
                out.println(FORMAT.format(result) + " " + result.getOffset());
                out.println("UTC: " + result.toInstant());
                return;
            }

            List<ZoneOffset> offsets = options(local, BERLIN);
            if (offsets.isEmpty()) {
                out.println("Berlin skips this time.");
                out.println("Please enter a different time.");
                continue;
            }

            ZoneOffset selected = offsets.getFirst();
            if (offsets.size() > 1) {
                for (int i = 0; i < offsets.size(); i++) {
                    ZoneOffset offset = offsets.get(i);
                    out.println((i + 1) + ") " + offset + "  " + local.toInstant(offset));
                }
                int choice = readChoice(input, out, offsets.size());
                if (choice == 0) {
                    out.println("No booking made.");
                    return;
                }
                selected = offsets.get(choice - 1);
            }

            ZonedDateTime pickup = resolve(local, selected, BERLIN);
            out.println("Pickup confirmed");
            out.println("Local:  " + FORMAT.format(pickup));
            out.println("Zone:   " + pickup.getZone());
            out.println("Offset: " + pickup.getOffset());
            out.println("UTC:    " + pickup.toInstant());
            return;
        }
    }

    // Menu numbers start at 1. Zero means the input stream ended.
    private static int readChoice(Scanner input, PrintStream out, int count) {
        while (true) {
            out.print("Choose 1-" + count + ": ");
            if (!input.hasNextLine()) {
                return 0;
            }
            String answer = input.nextLine();
            for (int number = 1; number <= count; number++) {
                if (answer.equals(Integer.toString(number))) {
                    return number;
                }
            }
            out.println("Enter a listed number.");
        }
    }
}
