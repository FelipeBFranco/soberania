# abrir.sh <log> <largura> <altura> [mundo]
S=/c/Users/felip/AppData/Local/Temp/claude/94e0fd55c851a19f/255620f1-4c1c-4db1-ace4-8a131e8723ba/scratchpad; echo '{"id":'$RANDOM'}' > $S/cli/kubejs/controle.json
cd /d/Projetos/Soberania/bridge && python -I - "$@" <<'PY'
import pathlib,sys
d='C:/Users/felip/AppData/Local/Temp/claude/94e0fd55c851a19f/255620f1-4c1c-4db1-ace4-8a131e8723ba/scratchpad/cli'
q=f"'--quickPlaySingleplayer', '{sys.argv[4]}', " if len(sys.argv)>4 else ''
p=pathlib.Path('build.gradle'); t=p.read_text(); assert 'gameDirectory = file' not in t
p.write_text(t.replace("            client()\n",f"            client()\n            gameDirectory = file('{d}')\n            programArguments.addAll {q}'--width', '{sys.argv[2]}', '--height', '{sys.argv[3]}'\n            jvmArgument '-Xmx9G'\n",1))
PY
: > $S/cli/$1; (./gradlew runClient --console=plain -q > $S/cli/$1 2>&1 &); sleep 25; cp $S/build.gradle.orig build.gradle; git diff --quiet build.gradle && echo "build.gradle ok"
