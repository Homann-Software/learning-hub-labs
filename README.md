# Homann Software Learning Hub Labs

Runnable examples for articles in the [Homann Software Learning Hub](https://www.homannsoftware.com/d41d8-blog/).

Start with the article. Its **Download lab (ZIP)** link opens the tested ZIP for that edition. Its **View source on GitHub** link opens the corresponding source. Each lab README explains the prerequisites, how to run the example, and how to run its tests.

Browse the [published lab releases](https://github.com/Homann-Software/learning-hub-labs/releases).

## License

Original lab code and accompanying lab documentation in this repository are available under the [MIT License](LICENSE). Third-party material retains its applicable license notices.

## Lab build checks

The [Maven labs workflow](.github/workflows/maven.yml) runs on pushes and pull requests that touch `labs/` or the workflow. It discovers labs with a `pom.xml` in the root of their own folder, then runs `clean verify` for each one. CI uses the Maven installation on the GitHub-hosted runner and records its version in the build log.

Java 21 is the default. Add a `.java-version` file with a major version such as `25` to a lab that needs a different JDK. For tests that need a running server, a lab can supply a `ci-verify.sh` script. The workflow runs it from that lab's folder after Maven succeeds.
