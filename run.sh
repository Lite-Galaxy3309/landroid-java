#!/usr/bin/env sh
set -eu
DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
if [ ! -f "$DIR/target/landroid.jar" ]; then
  echo "target/landroid.jar not found. Building Landroid Java..."
  (
    cd "$DIR"
    mvn clean package
  )
fi
exec java -jar "$DIR/target/landroid.jar" "$@"
