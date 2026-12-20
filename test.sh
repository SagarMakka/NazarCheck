#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
t=$(mktemp -d)
trap 'rm -rf "$t"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -d "$t" src/in/nazarcheck/app/{Engine,LogCheck}.java tests/EngineTest.java
java -cp "$t" in.nazarcheck.app.EngineTest
