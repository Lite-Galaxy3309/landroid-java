#!/usr/bin/env sh
set -eu
DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
exec java -jar "$DIR/target/landroid.jar" "$@"
