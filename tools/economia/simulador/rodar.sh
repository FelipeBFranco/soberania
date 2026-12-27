#!/bin/sh
# Sobe a cópia de teste, manda comandos, espera cada "[economia] FIM" e desliga. Uso: sh rodar.sh <pasta do servidor> <saída> "comando 1" "comando 2" ...
S="$1"; O="$2"; shift 2; cd "$S" || exit 1
: > "$O"; sh subir.sh "$O" & P=$!
i=0; until grep -q 'Done (' "$O" || [ $i -ge 420 ] || ! kill -0 $P 2>/dev/null; do sleep 1; i=$((i+1)); done
echo "no ar em ${i}s"; n=0
for c in "$@"; do
  printf '%s\n' "$c" > entrada; n=$((n+1)); i=0
  until [ "$(grep -c '\[economia\] \(FIM\|ERRO\)' "$O")" -ge $n ] || [ $i -ge "${LIMITE:-900}" ] || ! kill -0 $P 2>/dev/null; do sleep 1; i=$((i+1)); done
  echo "$c: ${i}s"; sleep "${PAUSA:-2}"
done
sleep 20; printf 'neoforge tps\n' > entrada; sleep 5   # tempo de tique em descanso, para o registro
printf 'stop\n' > entrada; i=0; while kill -0 $P 2>/dev/null && [ $i -lt 90 ]; do sleep 1; i=$((i+1)); done
kill -0 $P 2>/dev/null && { pkill -P $P; echo "forçado"; }
grep '\[economia\]' "$O"
