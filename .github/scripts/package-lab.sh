#!/usr/bin/env bash
# Packs one lab edition from its tag and tests the packed copy.
#
#   package-lab.sh resolve TAG      print lab, version and Java version for TAG
#   package-lab.sh pack TAG OUT_DIR write OUT_DIR/<lab>-<version>.zip and its .sha256
#
# TAG has the form <lab>-v<major>.<minor>.<patch>. The ZIP holds the folder
# labs/<lab> exactly as it is at the tag, under a top-level folder named <lab>.
# The extracted ZIP is then built and tested with build-lab.sh, so the file that
# is released is the file that was tested. With GITHUB_OUTPUT set, the values are
# also written there for later workflow steps.
set -euo pipefail

script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)

die() {
    printf '%s\n' "$*" >&2
    exit 1
}

emit() {
    local name
    for name in "$@"; do
        printf '%s=%s\n' "$name" "${!name}"
        if [[ -n ${GITHUB_OUTPUT-} ]]; then
            printf '%s=%s\n' "$name" "${!name}" >>"$GITHUB_OUTPUT"
        fi
    done
}

resolve() {
    tag=$1
    [[ $tag =~ ^([a-z0-9]+(-[a-z0-9]+)*)-v([0-9]+\.[0-9]+\.[0-9]+)$ ]] \
        || die "Tag $tag does not match <lab>-v<major>.<minor>.<patch>."
    lab=${BASH_REMATCH[1]}
    version=${BASH_REMATCH[3]}

    git cat-file -e "refs/tags/$tag^{commit}" 2>/dev/null \
        || die "Tag $tag is not available in this checkout."
    git cat-file -e "refs/tags/$tag:labs/$lab" 2>/dev/null \
        || die "Tag $tag has no folder labs/$lab."

    if git cat-file -e "refs/tags/$tag:labs/$lab/pom.xml" 2>/dev/null; then
        local pom_version
        pom_version=$(git show "refs/tags/$tag:labs/$lab/pom.xml" | python3 -c '
import sys
import xml.etree.ElementTree as ET

root = ET.parse(sys.stdin).getroot()
namespace = root.tag[: root.tag.index("}") + 1] if root.tag.startswith("{") else ""
element = root.find(namespace + "version")
print("" if element is None or element.text is None else element.text.strip())
')
        [[ $pom_version == "$version" ]] \
            || die "labs/$lab/pom.xml has version '$pom_version', the tag says $version."
    fi

    java=21
    if git cat-file -e "refs/tags/$tag:labs/$lab/.java-version" 2>/dev/null; then
        java=$(git show "refs/tags/$tag:labs/$lab/.java-version" | tr -d '[:space:]')
    fi
    [[ $java =~ ^[1-9][0-9]*$ ]] \
        || die "labs/$lab/.java-version must contain a Java major version, such as 21."
}

pack() {
    resolve "$1"
    local out_dir=$2 work
    mkdir -p "$out_dir"
    out_dir=$(cd "$out_dir" && pwd)
    zip_name="$lab-$version.zip"

    git archive --format=zip --prefix="$lab/" --output="$out_dir/$zip_name" "refs/tags/$tag:labs/$lab"

    work=$(mktemp -d)
    unzip -q "$out_dir/$zip_name" -d "$work"
    bash "$script_dir/build-lab.sh" "$work/$lab"

    (cd "$out_dir" && sha256sum "$zip_name" >"$zip_name.sha256")
    # shellcheck disable=SC2034 # read by emit through indirect expansion
    sha256=$(cut -d ' ' -f 1 <"$out_dir/$zip_name.sha256")
}

case "${1-}" in
resolve)
    (( $# == 2 )) || die "Usage: ${0##*/} resolve TAG"
    resolve "$2"
    emit lab version java
    ;;
pack)
    (( $# == 3 )) || die "Usage: ${0##*/} pack TAG OUT_DIR"
    pack "$2" "$3"
    emit lab version zip_name sha256
    ;;
*)
    die "Usage: ${0##*/} resolve TAG | pack TAG OUT_DIR"
    ;;
esac
