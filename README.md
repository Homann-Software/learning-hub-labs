# Homann Software Learning Hub Labs

[![Maven labs](https://github.com/Homann-Software/learning-hub-labs/actions/workflows/maven.yml/badge.svg)](https://github.com/Homann-Software/learning-hub-labs/actions/workflows/maven.yml)

Runnable examples for articles in the [Homann Software Learning Hub](https://www.homannsoftware.com/d41d8-blog/).

Start with the article. Its **Download lab (ZIP)** link opens the tested ZIP for that edition. Its **View source on GitHub** link opens the source of exactly that edition. Each lab README explains the prerequisites, how to run the example, and how to run its tests.

## Labs

| Lab | Article | Edition | Stack |
| --- | --- | --- | --- |
| [java-streams-pickup-schedule](labs/java-streams-pickup-schedule) | [Java Streams for Beginners: Why the First Three Aren’t the Earliest Three](https://www.homannsoftware.com/2027/01/01/java-streams-pickup-schedule/) | [1.0.0](https://github.com/Homann-Software/learning-hub-labs/releases/tag/java-streams-pickup-schedule-v1.0.0) | Java 25, Maven, JUnit Jupiter, HTML5 |
| [java-date-time-booking](labs/java-date-time-booking) | [Java Date and Time for Beginners: When 02:30 Happens Twice](https://www.homannsoftware.com/2026/12/16/java-date-time-booking/) | [1.0.0](https://github.com/Homann-Software/learning-hub-labs/releases/tag/java-date-time-booking-v1.0.0) | Java 25, Maven, JUnit Jupiter |
| [angular-vs-react](labs/angular-vs-react) | [Angular vs. React for Beginners: Same App, Different Defaults](https://www.homannsoftware.com/2026/12/14/angular-vs-react/) | [1.0.0](https://github.com/Homann-Software/learning-hub-labs/releases/tag/angular-vs-react-v1.0.0) | Angular 22, React 19, React Router 8, Vite 8, TypeScript 6 |
| [wildfly-jakarta-concurrency](labs/wildfly-jakarta-concurrency) | [Concurrency vs. Parallelism in Jakarta EE: One WAR, Two Tasks](https://www.homannsoftware.com/2026/12/14/wildfly-jakarta-concurrency/) | [1.0.0](https://github.com/Homann-Software/learning-hub-labs/releases/tag/wildfly-jakarta-concurrency-v1.0.0) | Java 21, Jakarta EE 11, WildFly 42.0.1 |

Labs for articles published before 14 December 2026 remain available as downloads on their article pages.

Browse all [published lab releases](https://github.com/Homann-Software/learning-hub-labs/releases).

## Editions and main

Each release is one edition of one lab. Its tag, `<lab>-v<version>`, marks the exact source of the ZIP, and the release lists the SHA-256 checksum of the ZIP. `main` can contain later corrections that will appear in the next edition.

## Problems with a lab

If a lab does not run as described, please [open an issue](https://github.com/Homann-Software/learning-hub-labs/issues/new/choose) with the lab, its edition and the output you see. Corrections go into the next edition. There is no guaranteed response time. For security concerns, see the [security policy](https://github.com/Homann-Software/learning-hub-labs/security/policy).

## License

Original lab code and accompanying lab documentation in this repository are available under the [MIT License](LICENSE). Third-party material retains its applicable license notices.

## Lab build checks

The [Maven labs workflow](.github/workflows/maven.yml) runs on pushes and pull requests that touch `labs/`, `.github/scripts/` or the workflow, once a month and on demand. It discovers labs with a `pom.xml` in the root of their own folder and runs [build-lab.sh](.github/scripts/build-lab.sh) for each one. The script builds with the lab's Maven Wrapper, as readers do, or with the Maven on the runner if a lab has no wrapper, and runs `clean verify`. Maven Central answers shared runner addresses with HTTP 429, at times for minutes, so CI resolves the Maven distribution, dependencies and plugins from Google's mirror of Maven Central. The wrapper still checks the Maven distribution against the lab's SHA-256 sum, and Maven fails on checksum mismatches. Readers keep using Maven Central.

Java 21 is the default. Add a `.java-version` file with a major version such as `25` to a lab that needs a different JDK. For tests that need a running server, a lab can supply a `ci-verify.sh` script. It runs from that lab's folder after Maven succeeds.

## Releasing a lab edition

1. Set the edition's version in the lab's `pom.xml` and merge the lab into `main`.
2. Push the tag `<lab>-v<version>`, for example `wildfly-jakarta-concurrency-v1.1.0`.
3. The [Lab release workflow](.github/workflows/release.yml) packs the lab folder at that tag into `<lab>-<version>.zip`, extracts it, builds and tests the extracted copy and attaches the tested ZIP with its SHA-256 checksum to a draft release.
4. Review the draft, add the article link and publish it. The workflow never changes an existing release.
