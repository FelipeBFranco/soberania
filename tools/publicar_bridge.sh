#!/bin/sh
# Compila, publica o bridge da branch atual e aponta o pack. Uso: publicar_bridge.sh "notas"  (rodar na raiz do repositório, com tudo commitado)
set -e
V=$(sed -n 's/^mod_version=//p' bridge/gradle.properties); J=bridge/build/libs/soberania_bridge-$V.jar
(cd bridge && sh ./gradlew build --no-daemon -q 2>&1 | grep -E "error|FAILED" && exit 1 || true); [ -f "$J" ]
unzip -p "$J" META-INF/neoforge.mods.toml | grep -q "version=\"$V\""
gh release create "bridge-v$V" "$J" --prerelease --target "$(git rev-parse HEAD)" --title "Soberania Bridge $V" --notes "$1

Distribuído pelo próprio modpack; não é preciso instalar à parte."
H=$(shasum -a 256 "$J" | cut -d' ' -f1); for i in 1 2 3 4 5; do R=$(curl -sL "https://github.com/FelipeBFranco/soberania/releases/download/bridge-v$V/soberania_bridge-$V.jar" | shasum -a 256 | cut -d' ' -f1); [ "$R" = "$H" ] && break; sleep 2; done
[ "$R" = "$H" ] || { echo "hash publicado não bate"; exit 1; }
sed -i '' -E -e "s/soberania_bridge-[0-9.]+\.jar/soberania_bridge-$V.jar/g" -e "s/bridge-v[0-9.]+/bridge-v$V/" -e "s/^hash = .*/hash = \"$H\"/" mods/soberania-bridge.pw.toml; cat mods/soberania-bridge.pw.toml
