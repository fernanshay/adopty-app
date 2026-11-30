#!/usr/bin/env bash
# Levanta el backend de Adopty para pruebas locales, con su propia base de datos en Docker (no toca otras bases).
# Uso:  scripts/backend-local.sh          (Ctrl+C detiene el backend; la base se detiene con: docker stop adopty-mysql-pruebas)
#
# La primera vez crea ~/.config/adopty/backend.env con claves aleatorias y servicios externos FALSOS.
# Para probar fotos o compatibilidad de verdad, edita ese archivo (nunca lo subas al repositorio).
set -euo pipefail

BACKEND_DIR="${BACKEND_DIR:-$HOME/development/adopty-backend-8823d53}"
ENV_FILE="${ADOPTY_ENV:-$HOME/.config/adopty/backend.env}"
CONTAINER="${ADOPTY_DB_CONTAINER:-adopty-mysql-pruebas}"
DB_PORT=3308

[ -f "$BACKEND_DIR/pom.xml" ] || { echo "No encuentro el backend en $BACKEND_DIR (define BACKEND_DIR)"; exit 1; }
for tool in docker mvn openssl; do command -v "$tool" >/dev/null || { echo "Falta $tool"; exit 1; }; done
if curl -s -m 2 -o /dev/null http://localhost:8080; then echo "El puerto 8080 ya está ocupado: apaga el otro backend"; exit 1; fi

if [ ! -f "$ENV_FILE" ]; then
  mkdir -p "$(dirname "$ENV_FILE")"
  (umask 077; cat > "$ENV_FILE" <<EOF
export DB_USERNAME=adopty
export DB_PASS=$(openssl rand -hex 12)
export MYSQL_ROOT_PASSWORD=$(openssl rand -hex 12)
export JWT_SECRET_BASE64=$(openssl rand -base64 32)

# Fotos: con este valor falso, subir una foto falla. Para probarlas, pon tu CLOUDINARY_URL real.
export CLOUDINARY_URL=cloudinary://clave:secreto@nube-falsa-para-pruebas

# Compatibilidad: con estos valores falsos la ficha dice "No pudimos calcular tu compatibilidad".
# Para probarla: pon tu clave y modelo reales de Groq y BORRA la línea GROQ_ENDPOINT.
export GROQ_API_KEY=clave-falsa
export GROQ_MODEL=modelo-falso
# Modelo de visión para el análisis de fotos (backend desde 8823d53).
export GROQ_VISION_MODEL=modelo-falso
export GROQ_ENDPOINT=http://localhost:9/falso
EOF
  )
  echo "Creado $ENV_FILE"
fi
# shellcheck disable=SC1090
source "$ENV_FILE"
# Variables que el backend 8823d53 exige; un backend.env antiguo puede no tenerlas.
export GROQ_VISION_MODEL="${GROQ_VISION_MODEL:-modelo-falso}" PORT=8080 DB_PORT

# La base se conserva entre ejecuciones (así no pierdes tus datos de prueba).
if docker container inspect "$CONTAINER" >/dev/null 2>&1; then
  docker start "$CONTAINER" >/dev/null
else
  docker run -d --name "$CONTAINER" -p "127.0.0.1:$DB_PORT:3306" \
    -e MYSQL_ROOT_PASSWORD -e MYSQL_DATABASE=adopty -e MYSQL_USER="$DB_USERNAME" -e MYSQL_PASSWORD="$DB_PASS" \
    mysql:9.7.2 >/dev/null
fi
echo "Esperando a MySQL..."
for _ in $(seq 1 90); do
  docker exec "$CONTAINER" mysqladmin ping -h 127.0.0.1 -u root -p"$MYSQL_ROOT_PASSWORD" --silent >/dev/null 2>&1 && break
  sleep 2
done

echo "Arrancando el backend en http://localhost:8080 (tarda cerca de un minuto)..."
exec mvn -q -f "$BACKEND_DIR/pom.xml" spring-boot:run \
  "-Dspring-boot.run.arguments=--spring.datasource.url=jdbc:mysql://localhost:$DB_PORT/adopty --server.port=8080"
