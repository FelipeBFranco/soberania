#!/bin/sh
# Atalho de sempre para o bridge. Uso: publicar_bridge.sh "notas"
exec sh "$(dirname "$0")/publicar_mod.sh" bridge "$@"
