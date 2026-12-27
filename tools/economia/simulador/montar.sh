#!/bin/sh
# Compila a sonda (só para teste) contra um servidor NeoForge 1.21.1 já instalado. Uso: sh montar.sh <pasta do servidor>
set -e
AQUI="$(cd "$(dirname "$0")" && pwd)"; S="$(cd "$1" && pwd)"; J="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"; T="$(mktemp -d)"
# primeiro as classes remendadas do NeoForge, depois o Minecraft com nomes, depois o resto
CP="$(ls "$S"/libraries/net/neoforged/neoforge/*/neoforge-*-server.jar "$S"/libraries/net/neoforged/neoforge/*/neoforge-*-universal.jar "$S"/libraries/net/minecraft/server/*/server-*-srg.jar | tr '\n' ':')$(find "$S/libraries" -name '*.jar' ! -name '*installer*' ! -path '*net/minecraft/server*' | tr '\n' ':')"
"$J/bin/javac" -nowarn -proc:none --release 21 -cp "$CP" -d "$T" "$AQUI"/src/economia/*.java
mkdir -p "$T/META-INF"
cat > "$T/META-INF/neoforge.mods.toml" <<'T'
modLoader="javafml"
loaderVersion="[1,)"
license="MIT"
[[mods]]
modId="economia_sonda"
version="1.0"
displayName="Sonda da economia (teste)"
T
(cd "$T" && "$J/bin/jar" cf "$S/mods/economia_sonda.jar" .)
rm -r "$T"; echo "pronto: $S/mods/economia_sonda.jar"
