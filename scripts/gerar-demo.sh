#!/usr/bin/env bash
# Sobe o Rastro, chama a API REST (as mesmas consultas das tools MCP) e salva o resultado em
# docs/dados.json, que a página de demonstração (docs/index.html) lê no GitHub Pages.
# Uso: bash scripts/gerar-demo.sh
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -q -B -DskipTests package
java -jar target/rastro-*.jar --server.port=8089 > target/demo.log 2>&1 &
PID=$!
trap 'kill $PID 2>/dev/null || true' EXIT
for _ in $(seq 1 60); do curl -s localhost:8089/api/creators/ANA/saldo > /dev/null && break; sleep 1; done

API=localhost:8089/api/creators/ANA
{
  echo '{'
  echo '"vendas":';            curl -s "$API/vendas?dias=30";                      echo ','
  echo '"saldo":';             curl -s "$API/saldo";                               echo ','
  for p in RS-1043 RS-1050 RS-1047 RS-1031 RS-1049; do
    echo "\"$p\":";            curl -s "$API/pedidos/$p/rastreio";                 echo ','
  done
  echo '"dossie":'
  curl -s -X POST "$API/dossies" -H 'Content-Type: application/json' \
       --data-binary @scripts/dossie-exemplo.json
  echo '}'
} > docs/dados.json
echo "docs/dados.json gerado"
