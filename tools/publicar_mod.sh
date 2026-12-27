#!/bin/sh
# Compila um mod próprio da branch atual, publica o release e aponta o pack para ele. Rodar com tudo commitado e a branch no GitHub.
# Uso: publicar_mod.sh <bridge|companheiros> "notas"
#      publicar_mod.sh --simular <pasta> <bridge|companheiros>    compila e grava o jar e o .pw.toml na pasta; não publica nem mexe no pack
set -eu
cd "$(dirname "$0")/.."
REPO=FelipeBFranco/soberania; SIMULA=
if [ "${1:-}" = --simular ]; then SIMULA=${2:?falta a pasta}; shift 2; mkdir -p "$SIMULA"; fi
M=${1:?falta o mod: bridge ou companheiros}
case $M in bridge|companheiros) ;; *) echo "mod desconhecido: $M"; exit 1;; esac
[ -f "$M/gradle.properties" ] || { echo "$M/ não está nesta branch"; exit 1; }
valor() { sed -n "s/^$1=//p" "$M/gradle.properties"; }
V=$(valor mod_version); ID=$(valor mod_id); NOME=$(valor mod_name)
TAG=$M-v$V; A=$ID-$V.jar; J=$M/build/libs/$A; PW=mods/soberania-$M.pw.toml
URL=https://github.com/$REPO/releases/download/$TAG/$A
PY=$(command -v python3.12 || command -v python3)

if [ -z "$SIMULA" ]; then
  NOTAS=${2:?faltam as notas}
  [ -z "$(git status --porcelain)" ] || { echo "há mudança sem commit"; exit 1; }
  git fetch -q origin; [ -n "$(git branch -r --contains HEAD)" ] || { echo "este commit ainda não está no GitHub: git push primeiro"; exit 1; }
  if gh release view "$TAG" -R "$REPO" >/dev/null 2>&1; then echo "$TAG já existe: suba mod_version em $M/gradle.properties"; exit 1; fi
fi

# O companheiros também compila com os jars de bridge/libs. O jar antigo sai antes, para nunca ir no lugar do novo.
ls bridge/libs/geckolib-*.jar >/dev/null 2>&1 || { echo "bridge/libs está vazia: ver bridge/README.md"; exit 1; }
LOG=$(mktemp); rm -f "$J"
(cd "$M" && sh ./gradlew build --no-daemon -q) > "$LOG" 2>&1 || { tail -40 "$LOG"; echo "a compilação falhou"; exit 1; }
[ -f "$J" ] || { echo "a compilação não gerou $J"; exit 1; }
unzip -p "$J" META-INF/neoforge.mods.toml | grep -q "version=\"$V\"" || { echo "a versão dentro do jar não é $V"; exit 1; }
"$PY" -I tools/mods_proprios.py "$J"
H=$(shasum -a 256 "$J" | cut -d' ' -f1)
apontar() { printf 'name = "%s"\nfilename = "%s"\nside = "both"\n\n[download]\nurl = "%s"\nhash-format = "sha256"\nhash = "%s"\n' "$NOME" "$A" "$URL" "$H"; }

if [ -n "$SIMULA" ]; then cp "$J" "$SIMULA/"; apontar > "$SIMULA/$(basename "$PW")"; echo "simulado: $TAG, $A, $H"; exit 0; fi

gh release create "$TAG" "$J" -R "$REPO" --prerelease --target "$(git rev-parse HEAD)" --title "$NOME $V" --notes "$NOTAS

Distribuído pelo próprio modpack; não é preciso instalar à parte."
R=; for i in 1 2 3 4 5; do R=$(curl -sL "$URL" | shasum -a 256 | cut -d' ' -f1); [ "$R" = "$H" ] && break; sleep 2; done
[ "$R" = "$H" ] || { echo "hash publicado não bate"; exit 1; }
apontar > "$PW"; cat "$PW"
