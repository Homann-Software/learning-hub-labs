# Java Streams for Beginners · Pickup schedule

A fictional Berlin workshop needs the keys for the next three confirmed pickups at 08:00. Predict what happens if you take three rows before sorting them. Then compare a loop and two Java streams with an interactive visualization.

[Read the Learning Hub article](https://www.homannsoftware.com/2027/01/01/java-streams-pickup-schedule/) · [Edition 1.0.0](https://github.com/Homann-Software/learning-hub-labs/releases/tag/java-streams-pickup-schedule-v1.0.0)

## Start with the demo

Open [demo/index.html](demo/index.html) in a browser with JavaScript enabled. It works offline, even before you install Java. Try **Limit first** with three pickups, then choose **Sort first**. Change the count to four. Which customer still disappears? Use Tab to move between radio groups and the arrow keys to change a selection.

The rows show logical results. Java may combine steps or avoid unnecessary work. The embedded data comes from the same Java methods you run below. There is no Java runtime in the page.

## Install and run

Install a [JDK 25](https://jdk.java.net/archive/) and [Apache Maven](https://maven.apache.org/install.html) on your PATH. Use a current Maven 3 distribution. This edition was checked with Microsoft OpenJDK 25.0.5.1 and Maven 3.10.3. Check that `mvn -version` also reports Java 25. Set JAVA_HOME to your JDK directory if Maven uses a different Java installation. The first build downloads plugins and JUnit Jupiter 6.1.3 from Maven Central. Running the JAR needs only Java. No database, credentials, subscription or web server is required.

Download the [edition ZIP](https://github.com/Homann-Software/learning-hub-labs/releases/download/java-streams-pickup-schedule-v1.0.0/java-streams-pickup-schedule-1.0.0.zip) into an empty directory and open a terminal there. If you already extracted the ZIP, start in the folder containing `pom.xml` and skip the first two commands.

### Windows PowerShell

```powershell
Expand-Archive -LiteralPath .\java-streams-pickup-schedule-1.0.0.zip -DestinationPath .
Set-Location .\java-streams-pickup-schedule
java -version
mvn -version
mvn clean verify
mvn test
java -jar target/pickups.jar
```

### macOS and Linux

```sh
unzip java-streams-pickup-schedule-1.0.0.zip
cd java-streams-pickup-schedule
java -version
mvn -version
mvn clean verify
mvn test
java -jar target/pickups.jar
```

`clean verify` removes previous build output, compiles, tests and packages the application. `mvn test` just runs through the test phase. Expect 20 tests with no failures, errors or skips and `BUILD SUCCESS`. To inspect one section, append one of `input`, `filter`, `loop`, `limit`, `sort` or `four` to the JAR command, for example `java -jar target/pickups.jar sort`.

## Expected console output

```text
Input order
A   10:30   Confirmed
B   08:15   Cancelled
C   09:00   Confirmed
D   11:15   Confirmed
E   08:30   Confirmed
F   09:30   Confirmed

After filter()
A   10:30   Confirmed
C   09:00   Confirmed
D   11:15   Confirmed
E   08:30   Confirmed
F   09:30   Confirmed

Loop, next three
[E, C, F]

limit(3) then sorted()
[C, A, D]

sorted() then limit(3)
[E, C, F]

Four pickups
Limit first  [E, C, A, D]
Sort first   [E, C, F, A]
```

| Limit | Limit first | Sort first and loop |
| --- | --- | --- |
| 1 | [A] | [E] |
| 2 | [C, A] | [E, C] |
| 3 | [C, A, D] | [E, C, F] |
| 4 | [E, C, A, D] | [E, C, F, A] |
| 5 | [E, C, F, A, D] | [E, C, F, A, D] |

These six rows are already restricted to the rest of one ordinary business day in Berlin. Every ID is unique. The methods take a non-null list of valid pickups. They compare wall times and break ties by ID. They never change the input. The limit is a maximum. Zero gives an empty list. A negative limit throws `IllegalArgumentException`. An empty or entirely cancelled schedule gives no IDs for a non-negative limit.

## Explore the files

- `pom.xml` and `.java-version` set the Maven build and the JDK for repository discovery.
- `src/main/java/Pickup.java` defines the record.
- `src/main/java/Schedule.java` contains the data, comparator, loop and streams. Start here.
- `src/main/java/Workshop.java` prints the demonstrations.
- `src/test/java/ScheduleTest.java` checks the schedule and the data in the offline demo against Java.
- `src/main/java/DemoData.java` builds the reference data for the fixed six-row example in `demo/index.html`.

## Try a change

In a test, pass `input.reversed()` to both pipelines. Predict which result will change before you run the test. Compare your prediction with `changingTheInputOrderCanChangeOnlyTheFirstSelection`.

To regenerate the reference data from the original schedule, run these commands from the lab root on any platform.

```sh
mvn -DskipTests package
java -jar target/pickups.jar refresh-demo
mvn clean verify
```

The middle command rewrites only the JSON block in the demo. The initial packaging step lets you regenerate stale data before verification. Always finish with the full tests. The demo labels and test answers describe this exact fixture, including E as the earliest confirmed pickup. If you invent a different story, update those assumptions too.

## License

The original lab code and documentation are under the [repository MIT License](LICENSE). Maven and the JDK are separate tools. [JUnit Jupiter](https://junit.org/) is used only for tests under the [Eclipse Public License 2.0](https://www.eclipse.org/legal/epl-2.0/). Maven resolves the build tools and dependencies separately. The source ZIP, standalone page and executable JAR redistribute no third-party libraries.
