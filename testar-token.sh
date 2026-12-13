#!/bin/bash
# Testa o JWT da aplicação. Uso (no Git Bash, com a aplicação rodando):
#   ./testar-token.sh                  -> faz login como admin/admin123
#   ./testar-token.sh felipe 123456    -> faz login com outro usuário
#   ./testar-token.sh eyJ...           -> testa um token que você já tem

cd "$(dirname "$0")"
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.4.101-hotspot"
URL=localhost:8080/api

if [[ "$1" == eyJ* ]]; then
  token="$1"
else
  usuario="${1:-admin}"; senha="${2:-admin123}"
  echo "Fazendo login como $usuario..."
  token=$(curl -s -X POST -H "Content-Type: application/json" \
    -d "{\"usuario\":\"$usuario\",\"senha\":\"$senha\"}" $URL/auth/login \
    | grep -o '"token":"[^"]*"' | cut -d'"' -f4)
  if [ -z "$token" ]; then
    echo "Login falhou (usuário/senha errados ou aplicação fora do ar)."; exit 1
  fi
fi

echo
echo "=== TOKEN ==="
echo "$token"

echo
echo "=== CONTEÚDO ==="
p=$(echo "$token" | cut -d. -f2 | tr '_-' '/+'); while [ $(( ${#p} % 4 )) -ne 0 ]; do p="$p="; done
echo "$p" | base64 -d; echo
exp=$(echo "$p" | base64 -d | grep -o '"exp":[0-9]*' | cut -d: -f2)
echo "Expira em: $(date -d @$exp)"
if [ "$exp" -gt "$(date +%s)" ]; then
  echo "Status: VÁLIDO ($(( (exp - $(date +%s)) / 60 )) min restantes)"
else
  echo "Status: EXPIRADO"
fi

echo
echo "=== CHAMADAS ==="
echo "-- /secure/claim COM token:"
curl -s -w ' [%{http_code}]\n' -H "Authorization: Bearer $token" $URL/secure/claim
echo "-- /secure/claim SEM token:"
curl -s -w ' [%{http_code}]\n' $URL/secure/claim
echo "-- /carro COM token:"
curl -s -w ' [%{http_code}]\n' -H "Authorization: Bearer $token" $URL/carro

echo
echo "Para reusar este token no terminal:  token=\"$token\""
