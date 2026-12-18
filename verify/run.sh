#!/usr/bin/env bash
# Compiles the pure-Kotlin product engine and runs 55+ checks. Needs only kotlinc (no Android SDK).
set -euo pipefail
cd "$(dirname "$0")/.."
kotlinc app/src/main/java/com/saathi/core/*.kt verify/CoreCheck.kt -include-runtime -d /tmp/saathi-check.jar
java -Dfile.encoding=UTF-8 -jar /tmp/saathi-check.jar
