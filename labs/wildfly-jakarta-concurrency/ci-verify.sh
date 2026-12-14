#!/usr/bin/env bash
set -euo pipefail

test -s target/workshop.war
wildfly_version=42.0.1.Final
wildfly_sha256=58bf4e41f8667a18611faedaa52f52668c21508d0ee1f67a039b5be96b7373ee
work_dir=$(mktemp -d "$PWD/target/wildfly-ci.XXXXXXXX")
archive="$work_dir/wildfly-$wildfly_version.zip"
server_log="$work_dir/wildfly.log"

curl --fail --location --silent --show-error --retry 3 --max-time 180 \
    --output "$archive" \
    "https://github.com/wildfly/wildfly/releases/download/$wildfly_version/wildfly-$wildfly_version.zip"
printf '%s  %s\n' "$wildfly_sha256" "$archive" | sha256sum --check
unzip -q "$archive" -d "$work_dir"
export JBOSS_HOME="$work_dir/wildfly-$wildfly_version"
cli="$JBOSS_HOME/bin/jboss-cli.sh"
controller=--controller=127.0.0.1:10090

config_dir="$JBOSS_HOME/standalone/configuration"
cp "$config_dir/standalone.xml" "$config_dir/workshop.xml"
"$cli" --file=configure.cli

"$JBOSS_HOME/bin/standalone.sh" -c workshop.xml -b 127.0.0.1 -bmanagement 127.0.0.1 \
    -Djboss.socket.binding.port-offset=100 >"$server_log" 2>&1 &
server_pid=$!
cleanup() {
    local status=$?
    if (( status != 0 )); then
        tail -n 120 "$server_log" >&2 || true
    fi
    timeout 15s "$cli" --connect "$controller" --command=shutdown >/dev/null 2>&1 \
        || kill "$server_pid" 2>/dev/null || true
    wait "$server_pid" 2>/dev/null || true
}
trap cleanup EXIT

ready=false
for ((attempt = 0; attempt < 60; attempt++)); do
    if curl --fail --silent --max-time 2 --output /dev/null http://127.0.0.1:8180/; then
        ready=true
        break
    fi
    if ! kill -0 "$server_pid" 2>/dev/null; then
        break
    fi
    sleep 1
done
if [[ "$ready" != true ]]; then
    printf '%s\n' 'WildFly did not become ready on 127.0.0.1:8180.' >&2
    exit 1
fi

timeout 60s "$cli" --connect "$controller" "--command=deploy $PWD/target/workshop.war"
java Check.java all
