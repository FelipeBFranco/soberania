#!/bin/sh
# Simula as nações do bridge sem abrir o jogo. Precisa de um JDK 21 (JAVA_HOME) e do gson, que o Gradle já baixou para compilar o bridge.
set -e
cd "$(dirname "$0")/../.."
J="${JAVA_HOME:+$JAVA_HOME/bin/}"; O=$(mktemp -d); trap 'rm -rf "$O"' EXIT
G=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'gson-2.*.jar' ! -name '*sources*' | sort | tail -1)
"${J}javac" -encoding UTF-8 -cp "$G" -d "$O" bridge/src/main/java/io/github/felipebfranco/soberania/bridge/nations/core/*.java tools/nacoes/Simular.java
"${J}java" -cp "$O:$G" Simular "$@"
