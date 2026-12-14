#!/usr/bin/env bash
# Builds and tests one lab the way its README tells readers to: with the lab's
# Maven Wrapper when it has one, otherwise with the Maven on PATH. A lab can add
# ci-verify.sh for checks that need a running server; it runs after Maven succeeds.
#
# Maven Central answers shared addresses such as CI runners with HTTP 429, at
# times for minutes. With MAVEN_CENTRAL_MIRROR set to the base URL of a mirror of
# Maven Central, the wrapper downloads Maven from there and Maven resolves all
# dependencies and plugins from there. The wrapper still checks the Maven
# distribution against the SHA-256 sum of the lab, and Maven fails on checksum
# mismatches. Readers keep using Maven Central.
#
# Usage: build-lab.sh LAB_DIRECTORY
set -euo pipefail

if (( $# != 1 )); then
    printf 'Usage: %s LAB_DIRECTORY\n' "${0##*/}" >&2
    exit 2
fi
cd "$1"

maven_args=(--batch-mode --no-transfer-progress --show-version --strict-checksums)
if [[ -n ${MAVEN_CENTRAL_MIRROR-} ]]; then
    mirror=${MAVEN_CENTRAL_MIRROR%/}
    export MVNW_REPOURL=$mirror
    settings=$(mktemp)
    cat >"$settings" <<EOF
<settings>
  <mirrors>
    <mirror>
      <id>central-mirror</id>
      <mirrorOf>central</mirrorOf>
      <url>$mirror</url>
    </mirror>
  </mirrors>
</settings>
EOF
    maven_args+=(--settings "$settings")
    printf 'Resolving Maven Central artifacts from %s\n' "$mirror"
fi

if [[ -f mvnw ]]; then
    maven=(bash ./mvnw)
    # The wrapper downloads Maven once and does not retry, so install Maven
    # through the wrapper first and retry that step with a growing pause.
    for attempt in 1 2 3 4; do
        if "${maven[@]}" --batch-mode --version; then
            break
        fi
        if (( attempt == 4 )); then
            printf '%s\n' 'The Maven Wrapper could not install Maven.' >&2
            exit 1
        fi
        pause=$(( attempt * 20 ))
        printf 'Maven Wrapper download failed, retrying in %d s.\n' "$pause" >&2
        sleep "$pause"
    done
else
    maven=(mvn)
fi

"${maven[@]}" "${maven_args[@]}" clean verify

if [[ -f ci-verify.sh ]]; then
    bash ./ci-verify.sh
fi
