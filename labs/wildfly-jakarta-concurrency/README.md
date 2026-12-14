# One WAR, two tasks

[Concurrency vs. Parallelism in Jakarta EE: One WAR, Two Tasks](https://www.homannsoftware.com/2026/12/14/wildfly-jakarta-concurrency/).

Load the tool library's Equipment Catalog and recent loans from Lending. Compare two visitors, two reads for one visitor and two CPU calculations. The read-only fixtures and delays are synthetic. There is no database in this WAR. The earlier [checkout example](https://www.homannsoftware.com/2026/11/23/java-jakarta-ee-wildfly-modular-monolith/) covers persistence and rollback.

## Prerequisites

Use a full JDK 21 on PATH and set JAVA_HOME to that JDK. Set JBOSS_HOME to a **fresh, dedicated** [standard WildFly 42.0.1.Final distribution](https://github.com/wildfly/wildfly/releases/download/42.0.1.Final/wildfly-42.0.1.Final.zip). Keep the lab on loopback. The unauthenticated timing endpoints deliberately consume resources. Use available ports with offset 100, including HTTP 8180 and management 10090. Use the same OS account for server and CLI. Maven Central access is needed on the first build. If the wrapper stops with "Failed to fetch", Maven Central may be limiting requests from your address. Wait a minute and run the command again. Use short paths on Windows.

Tested on Windows 11 x64, Temurin 21.0.13.1+2, Maven Wrapper 3.3.4 (only-script), Apache Maven 3.9.11, Jakarta EE Web API 11.0.0 (provided), regular WildFly 42.0.1.Final. A platform-thread CPU clock enabled in the server JVM is required for case 3. Multiple available CPUs make a positive observation possible.

## Windows PowerShell

Start in this folder in both terminals. Replace the two paths and run these settings in **both** terminals.

```powershell
$env:JAVA_HOME = 'C:\tools\jdk-21.0.13.1+2'
$env:JBOSS_HOME = 'C:\tools\wildfly-42.0.1.Final'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:NOPAUSE = 'true'
$cli = "$env:JBOSS_HOME\bin\jboss-cli.bat"
$ctl = '--controller=127.0.0.1:10090'
```

In terminal 1, build, create a lab configuration once while the server is stopped and then start WildFly. On later starts reuse workshop.xml and run only the last command.

```powershell
.\mvnw.cmd -B -ntp -V clean verify
$cfg = "$env:JBOSS_HOME\standalone\configuration"
Copy-Item "$cfg\standalone.xml" "$cfg\workshop.xml"
& $cli --file=configure.cli
& "$env:JBOSS_HOME\bin\standalone.bat" -c workshop.xml -b 127.0.0.1 -bmanagement 127.0.0.1 "-Djboss.socket.binding.port-offset=100"
```

In terminal 2, after startup, deploy and run the live tests. The build alone only packages the WAR. Use --force only to replace this lab in its dedicated instance.

```powershell
& $cli --connect $ctl '--command=deploy target/workshop.war --force'
java Check.java visitors
java Check.java reads
java Check.java cpu
& $cli --connect $ctl --file=inspect.cli
```

Open [the overview](http://127.0.0.1:8180/workshop/) and try both buttons. Stop the lab from terminal 2 when done.

```powershell
& $cli --connect $ctl --command=shutdown
```

## Bash equivalent (Windows was tested by hand, Linux runs in CI)

Export JAVA_HOME and JBOSS_HOME as above, using local Unix paths in both shells. Put "$JAVA_HOME/bin" first on PATH. Use a fresh server directory.

```bash
# terminal 1
chmod +x mvnw
./mvnw -B -ntp -V clean verify
cfg="$JBOSS_HOME/standalone/configuration"
cp "$cfg/standalone.xml" "$cfg/workshop.xml"
"$JBOSS_HOME/bin/jboss-cli.sh" --file=configure.cli
"$JBOSS_HOME/bin/standalone.sh" -c workshop.xml -b 127.0.0.1 -bmanagement 127.0.0.1 -Djboss.socket.binding.port-offset=100
```

```bash
# terminal 2
cli="$JBOSS_HOME/bin/jboss-cli.sh"
ctl=--controller=127.0.0.1:10090
"$cli" --connect "$ctl" '--command=deploy target/workshop.war --force'
java Check.java all
"$cli" --connect "$ctl" --file=inspect.cli
# after testing
"$cli" --connect "$ctl" --command=shutdown
```

## Read the evidence

Run one test client at a time. `java Check.java all` runs the three checks in order. Predict before each run. Expected final lines include

```text
PASS two requests overlap, each reads in order
PASS two reads and waits overlap, all three payloads equal
PASS same two results, platform threads, windows and sums checked
```

1. Can two sequential requests be in progress together? Check.java sends two asynchronous GETs to `/workshop/overview?mode=visitors` before joining either. Only the two catalog reads share a barrier. Each visitor then reads loan history. Compare the larger start with the smaller end. The former must be earlier.
2. Can both reads begin before either returns? Compare `mode=sequential` with `mode=gated` (two workers meeting inside the read methods). The test checks both the read spans and the simulated waits, then verifies identical items and loans including the ordinary `mode=concurrent` call. Neither button uses barriers. The injected default executor is configured in workshop.xml via configure.cli for two platform workers and eight queue slots. inspect.cli shows the binding, capacity, runtime counts and deployment. The five-second test barrier fails if a partner cannot run. A lone visitors probe breaks that shared barrier on timeout. Redeploy before repeating. Barriers are test controls only.
3. Can the two calculations consume more CPU time than one elapsed window? `mode=cpu` runs the same two deterministic 64-bit mixing loops first in series, then together three times on managed platform threads. Each trial starts before the first submission and ends after both results return. The two ThreadMXBean deltas inside that window exclude barrier waiting and unrelated JVM threads. CPU nanoseconds are summed before conversion to microseconds. The serial discrepancy includes overhead. The largest of 12 positive CPU-clock steps sampled on the platform request thread estimates granularity. For every pair, require CPU sum minus elapsed time to exceed the largest of 100 ms, four sampled steps, twice the absolute serial discrepancy and 20% of elapsed time. This empirical filter is not a certified error bound. All three must clear it for `parallelism=OBSERVED`. Otherwise expect `INCONCLUSIVE`. An unavailable clock can cause a skip. A failed result check or invalid measurement fails the test. No speedup is promised.

Each response begins with an HTTP handler span followed by task lines, grouped by request ID rather than sorted by time. All start, released, resumed and end values are microseconds relative to the same servlet initialization. Released marks exit from the optional barrier and resumed marks return from the simulated sleep (catalog 180 ms, lending 120 ms). HTTP end is sampled before writing the response. No network round trip is measured.

## Files and licenses

Start at `src/main/java/com/homannsoftware/workshop/Overview.java`. The two module APIs accept a ReadDelay so each method can invoke its own test probe. CpuExperiment owns the synthetic CPU trial. Check.java is a separate Java 21 source-file client.

The original example code and accompanying lab documentation use the [repository MIT license](LICENSE). The Apache Maven Wrapper scripts are redistributed unchanged from [3.3.4 only-script](https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper-distribution/3.3.4/maven-wrapper-distribution-3.3.4-only-script.zip) under [Apache License 2.0](LICENSE-wrapper). See [NOTICE-wrapper](NOTICE-wrapper) and the original script headers. The JDK, server and Maven distribution are separate downloads.
