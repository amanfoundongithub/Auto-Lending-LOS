#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$root"

services=()
tasks=()
for directory in apps/*/; do
    [[ -f "${directory}build.gradle" ]] || continue
    if [[ -d "${directory}src/main/java" ]] &&
        [[ -n "$(find "${directory}src/main/java" -name '*.java' -exec grep -l '@SpringBootApplication' {} +)" ]]; then
        service="${directory#apps/}"
        service="${service%/}"
        services+=("$service")
        tasks+=(":apps:${service}:bootJar")
    else
        echo "Skipping ${directory%/}: no Spring Boot application found."
    fi
done

if ((${#services[@]} == 0)); then
    echo "No runnable services found in apps/." >&2
    exit 1
fi

./gradlew "${tasks[@]}"

jars=()
for service in "${services[@]}"; do
    candidates=()
    for jar in "apps/$service/build/libs/$service"-*.jar; do
        [[ -f "$jar" && "$jar" != *-plain.jar ]] && candidates+=("$jar")
    done
    if ((${#candidates[@]} != 1)); then
        echo "Expected one executable JAR for $service; found ${#candidates[@]}. Remove stale JARs and retry." >&2
        exit 1
    fi
    jars+=("${candidates[0]}")
done

java_command="${JAVA_HOME:+$JAVA_HOME/bin/}java"
if ! command -v "$java_command" >/dev/null 2>&1; then
    echo "Java not found: $java_command" >&2
    exit 1
fi
pids=()
cleanup() {
    trap - EXIT INT TERM
    for pid in "${pids[@]}"; do
        kill "$pid" 2>/dev/null || true
    done
    for pid in "${pids[@]}"; do
        wait "$pid" 2>/dev/null || true
    done
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

for i in "${!services[@]}"; do
    echo "Starting ${services[$i]}..."
    "$java_command" -jar "${jars[$i]}" &
    pids+=("$!")
done
echo "Service processes launched; press Ctrl+C to stop them."

while true; do
    for i in "${!pids[@]}"; do
        if ! kill -0 "${pids[$i]}" 2>/dev/null; then
            status=0
            wait "${pids[$i]}" || status=$?
            unset 'pids[i]'
            echo "${services[$i]} exited with status $status; stopping all services." >&2
            exit 1
        fi
    done
    sleep 1
done
