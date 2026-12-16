# Berlin night pickup · Java 25

Companion to [Java Date and Time for Beginners: When 02:30 Happens Twice](https://www.homannsoftware.com/2026/12/16/java-date-time-booking/).
Edition `java-date-time-booking-v1.0.0` · [MIT License](LICENSE).

This console exercise resolves a pickup time. It does not save reservations or check availability.
Every run uses Europe/Berlin and the rules in your JDK. No system clock or network time is needed.

## Run on Windows PowerShell, macOS or Linux

Install a **JDK 25** and Apache Maven 3.9.x (tested with 3.9.11).
Point JAVA_HOME at that JDK and add its bin directory and Maven's bin directory to PATH.
The first build needs access to Maven Central. Open a terminal in the extracted
`java-date-time-booking` folder, or in `labs/java-date-time-booking` from the repository.
The same commands work in PowerShell, Bash and zsh. Check that both version reports show Java 25.

```sh
java -version
mvn -version
mvn clean verify
java -jar target/pickup.jar defaults
```

Type `2027-03-28 02:30` and press Enter. The preview shifts to 03:30.
Run the last command again with `2027-10-31 02:30` to see the earlier occurrence.
The preview never confirms a reservation.

For a booking, omit the argument. Run this command once per confirmation.

```sh
java -jar target/pickup.jar
```

| Enter | Next step | Result |
| --- | --- | --- |
| 2027-03-27 02:30 | None | +01:00, 01:30 UTC |
| 2027-03-28 02:30 | Try 2027-03-28 03:00 | Gap, then +02:00, 01:00 UTC |
| 2027-10-31 02:30 | Enter 1 | +02:00, 00:30 UTC |
| 2027-10-31 02:30 | Enter 2 | +01:00, 01:30 UTC |

Enter a date, one space and a 24-hour time. Try `2027-02-29 12:00` to see a parsing error.
At a choice prompt, only a listed number selects a pickup. Ctrl+C stops the program.

## Test

`mvn clean verify` runs the tests and builds the JAR. To rerun just the tests with two JVM defaults,
use these commands on all three platforms. Keep the quotes in PowerShell.

```sh
mvn "-Duser.timezone=UTC" test
mvn "-Duser.timezone=America/New_York" test
```

Check the “Test JVM zone” line. Both runs must report ten passing tests with the same Berlin results.
Read [Pickup.java](src/main/java/Pickup.java) alongside [PickupTest.java](src/test/java/PickupTest.java).
The dates are fixed examples under the 2027 EU schedule. If time-zone rules change,
check your JDK's zone database and the expected dates.
