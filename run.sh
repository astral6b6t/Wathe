#!/usr/bin/env bash
# Builds the Wathe mod (with the Jester role) using a Nix-provided JDK 21.
# Usage: ./run.sh            -> build the mod jar
#        ./run.sh clean      -> clean first, then build
# Output: build/libs/wathe-<version>.jar
set -euo pipefail

cd "$(dirname "$0")"
chmod +x ./gradlew

TASKS="build"
if [[ "${1:-}" == "clean" ]]; then
    TASKS="clean build"
fi

nix-shell -p jdk21 --run "
    export JAVA_HOME=\$(dirname \$(dirname \$(readlink -f \$(which java))))
    ./gradlew $TASKS --no-daemon
"

echo
echo "Built jar(s):"
ls -1 build/libs/*.jar | grep -v -- '-sources.jar' || true
