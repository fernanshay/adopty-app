#!/usr/bin/env bash
# Crea datos de prueba en el backend local levantado con backend-local.sh: un albergue, un usuario, dos mascotas en
# adopción y dos reportes, alrededor de la coordenada que indiques (para verlos cerca de ti en el mapa).
# Uso:  scripts/datos-de-prueba.sh [latitud longitud]        (por defecto, Miraflores, Lima)
set -euo pipefail

LAT="${1:--12.1211}"
LNG="${2:--77.0297}"
BASE=http://localhost:8080
CONTAINER=adopty-mysql-pruebas
ENV_FILE="${ADOPTY_ENV:-$HOME/.config/adopty/backend.env}"
PASSWORD=secreta123 # solo para cuentas de prueba en tu base local
# shellcheck disable=SC1090
source "$ENV_FILE"

curl -sf -m 5 -o /dev/null "$BASE/api/reports/type?type=LOST" || { echo "El backend no responde en $BASE"; exit 1; }

STAMP=$(date +%H%M%S)
SHELTER="albergue$STAMP@prueba.com"
USER_MAIL="usuario$STAMP@prueba.com"

register() {
  curl -sf -m 15 -o /dev/null -X POST "$BASE/api/users" -H 'Content-Type: application/json' -d \
    "{\"firstName\":\"$2\",\"lastName\":\"Prueba\",\"email\":\"$1\",\"password\":\"$PASSWORD\",\"hoursAwayPerDay\":6,\"hasChildren\":false,\"hasOtherPets\":false,\"housingType\":\"APARTMENT\",\"activityLevel\":\"MEDIUM\"}"
}
token() {
  curl -sf -m 15 -X POST "$BASE/api/auth/login" -H 'Content-Type: application/json' \
    -d "{\"email\":\"$1\",\"password\":\"$PASSWORD\"}" | sed -E 's/.*"accessToken":"([^"]+)".*/\1/'
}
post() { curl -sf -m 20 -X POST "$BASE$1" -H "Authorization: Bearer $2" -H 'Content-Type: application/json' -d "$3"; }
shift_coord() { awk -v v="$1" -v d="$2" 'BEGIN { printf "%.5f", v + d }'; }

register "$SHELTER" Albergue
register "$USER_MAIL" Lucia
# El backend no permite registrarse como albergue: se cambia el rol directamente en la base de pruebas.
docker exec -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" "$CONTAINER" \
  mysql -u root adopty -e "UPDATE users SET role='SHELTER' WHERE email='$SHELTER'"

SHELTER_TOKEN=$(token "$SHELTER")
USER_TOKEN=$(token "$USER_MAIL")

publish() { # nombre, raza, desplazamiento en latitud, desplazamiento en longitud
  local pet id
  pet=$(post /api/pets "$SHELTER_TOKEN" "{\"name\":\"$1\",\"breed\":\"$2\",\"age\":2,\"weight\":12.5,\"description\":\"Mascota de prueba\",\"vaccinated\":true,\"sterilized\":true,\"goodWithChildren\":true,\"goodWithOtherPets\":true,\"specie\":\"DOG\",\"gender\":\"FEMALE\",\"idealHousing\":\"APARTMENT\",\"energyLevel\":\"MEDIUM\"}")
  id=$(printf '%s' "$pet" | sed -E 's/.*"idPet":([0-9]+).*/\1/')
  post /api/publications "$SHELTER_TOKEN" "{\"idPet\":$id,\"title\":\"$1 busca hogar\",\"detail\":\"Publicación de prueba\",\"location\":\"Cerca de ti\",\"latitude\":$(shift_coord "$LAT" "$3"),\"longitude\":$(shift_coord "$LNG" "$4")}" >/dev/null
}
report() { # título, tipo, desplazamiento en latitud, desplazamiento en longitud
  post /api/reports "$USER_TOKEN" "{\"title\":\"$1\",\"description\":\"Reporte de prueba\",\"location\":\"Cerca de ti\",\"latitude\":$(shift_coord "$LAT" "$3"),\"longitude\":$(shift_coord "$LNG" "$4"),\"type\":\"$2\"}" >/dev/null
}

publish Canela Mestiza 0.002 0.001
publish Rocky Labrador -0.002 0.002
report "Perro perdido de prueba" LOST 0.001 -0.002
report "Gato encontrado de prueba" FOUND -0.001 -0.001

echo "Datos creados alrededor de $LAT, $LNG"
echo "  Adoptante: $USER_MAIL"
echo "  Albergue:  $SHELTER"
echo "  Contraseña de ambos: $PASSWORD"
