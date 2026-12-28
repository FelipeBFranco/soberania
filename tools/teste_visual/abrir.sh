# abrir.sh <log> <largura> <altura> [mundo]
# SOBERANIA_TESTE: pasta de teste, fora do projeto, com cli/ (o jogo) e build.gradle.orig (cópia do bridge/build.gradle).
S="${SOBERANIA_TESTE:?diga a pasta de teste em SOBERANIA_TESTE}"; R="$(cd "$(dirname "$0")/../.." && pwd)"
D="$S/cli"; command -v cygpath >/dev/null && D="$(cygpath -m "$D")"; P="$(command -v python3 || command -v python)"
echo '{"id":'$RANDOM'}' > "$S/cli/kubejs/controle.json"
cd "$R/bridge" && "$P" -I - "$D" "$@" <<'PY' || exit 1
import pathlib,sys
d=sys.argv.pop(1)
q=f"'--quickPlaySingleplayer', '{sys.argv[4]}', " if len(sys.argv)>4 else ''
p=pathlib.Path('build.gradle'); t=p.read_text(); assert 'gameDirectory = file' not in t
p.write_text(t.replace("            client()\n",f"            client()\n            gameDirectory = file('{d}')\n            programArguments.addAll {q}'--width', '{sys.argv[2]}', '--height', '{sys.argv[3]}'\n            jvmArgument '-Xmx9G'\n",1))
PY
: > "$S/cli/$1"; (./gradlew runClient --console=plain -q > "$S/cli/$1" 2>&1 &); sleep 25; cp "$S/build.gradle.orig" build.gradle; git diff --quiet build.gradle && echo "build.gradle ok"
