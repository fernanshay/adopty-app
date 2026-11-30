#!/usr/bin/env bash
# Carga los datos de demostración en el backend local, con el backend YA levantado y la base vacía.
#   1. Carga el script SQL del equipo (no está en el repositorio: contiene hashes de contraseñas).
#   2. Pone fotos de servicios públicos a las mascotas y reportes que no tienen.
#   3. Deja la contraseña "secreta123" en todas las cuentas de esa base LOCAL, para poder entrar.
# Uso:  ADOPTY_DB_CONTAINER=adopty-mysql-demo scripts/cargar-datos-demo.sh [ruta-del-script.sql]
set -euo pipefail

SQL_FILE="${1:-$HOME/downloads/adopty-solo-datos.sql}"
CONTAINER="${ADOPTY_DB_CONTAINER:-adopty-mysql-demo}"
ENV_FILE="${ADOPTY_ENV:-$HOME/.config/adopty/backend.env}"
BASE=http://localhost:8080
PASSWORD=secreta123
# shellcheck disable=SC1090
source "$ENV_FILE"

[ -f "$SQL_FILE" ] || { echo "No existe $SQL_FILE"; exit 1; }
curl -sf -m 5 -o /dev/null "$BASE/api/reports/type?type=LOST" || { echo "El backend no responde en $BASE"; exit 1; }
db() { docker exec -i -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" "$CONTAINER" mysql -u root --default-character-set=utf8mb4 -N adopty "$@"; }

[ "$(db -e 'SELECT COUNT(*) FROM users')" = "0" ] || { echo "La base ya tiene usuarios: bórrala (docker rm -f -v $CONTAINER) y vuelve a empezar"; exit 1; }

# El hash de la contraseña de demostración lo genera el propio backend con una cuenta temporal.
curl -sf -m 20 -o /dev/null -X POST "$BASE/api/users" -H 'Content-Type: application/json' -d \
  "{\"firstName\":\"Temporal\",\"lastName\":\"Demo\",\"email\":\"temporal@demo.local\",\"password\":\"$PASSWORD\",\"hoursAwayPerDay\":1,\"hasChildren\":false,\"hasOtherPets\":false,\"housingType\":\"HOUSE\",\"activityLevel\":\"LOW\"}"
HASH=$(db -e "SELECT password FROM users WHERE email='temporal@demo.local'")
db -e "DELETE FROM users WHERE email='temporal@demo.local'"

db < "$SQL_FILE"

db <<SQL
UPDATE users SET password='$HASH';

INSERT INTO photo_pets (display_order, photo_url, primary_photo, pet_id)
SELECT 0,
       IF(p.specie = 'CAT',
          ELT(1 + MOD(p.id_pet, 9), 'https://cdn2.thecatapi.com/images/3e6.jpg', 'https://cdn2.thecatapi.com/images/455.jpg', 'https://cdn2.thecatapi.com/images/a2r.jpg', 'https://cdn2.thecatapi.com/images/a9d.jpg', 'https://cdn2.thecatapi.com/images/abl.jpg', 'https://cdn2.thecatapi.com/images/ae9.jpg', 'https://cdn2.thecatapi.com/images/bqs.jpg', 'https://cdn2.thecatapi.com/images/c5a.jpg', 'https://cdn2.thecatapi.com/images/dkd.jpg'),
          CONCAT('https://placedog.net/800/800?id=', p.id_pet)),
       b'1', p.id_pet
FROM pets p
WHERE NOT EXISTS (SELECT 1 FROM photo_pets f WHERE f.pet_id = p.id_pet);

INSERT INTO report_photos (display_order, image_url, primary_photo, report_id)
SELECT 0,
       IF(LOWER(r.title) LIKE '%gat%' OR LOWER(r.description) LIKE '%gat%',
          ELT(1 + MOD(r.id_report, 9), 'https://cdn2.thecatapi.com/images/3e6.jpg', 'https://cdn2.thecatapi.com/images/455.jpg', 'https://cdn2.thecatapi.com/images/a2r.jpg', 'https://cdn2.thecatapi.com/images/a9d.jpg', 'https://cdn2.thecatapi.com/images/abl.jpg', 'https://cdn2.thecatapi.com/images/ae9.jpg', 'https://cdn2.thecatapi.com/images/bqs.jpg', 'https://cdn2.thecatapi.com/images/c5a.jpg', 'https://cdn2.thecatapi.com/images/dkd.jpg'),
          CONCAT('https://placedog.net/800/800?id=', 40 + r.id_report)),
       b'1', r.id_report
FROM reports r
WHERE NOT EXISTS (SELECT 1 FROM report_photos f WHERE f.report_id = r.id_report);
SQL

echo "Datos cargados:"
db -e "SELECT CONCAT('  usuarios ', (SELECT COUNT(*) FROM users), ' · mascotas ', (SELECT COUNT(*) FROM pets),
  ' · publicaciones ', (SELECT COUNT(*) FROM publications), ' · reportes ', (SELECT COUNT(*) FROM reports),
  ' · mascotas sin foto ', (SELECT COUNT(*) FROM pets p WHERE NOT EXISTS (SELECT 1 FROM photo_pets f WHERE f.pet_id=p.id_pet)))"
echo "Contraseña de todas las cuentas: $PASSWORD"
echo "Cuentas útiles (la que más actividad tiene primero):"
db -e "SELECT CONCAT('  ', u.role, '  ', u.email) FROM users u
  ORDER BY FIELD(u.role,'USER','SHELTER','ADMIN'),
    (SELECT COUNT(*) FROM conversations c WHERE u.id_user IN (c.user_one_id, c.user_two_id)) +
    (SELECT COUNT(*) FROM notifications n WHERE n.user_id = u.id_user) +
    (SELECT COUNT(*) FROM favorites f WHERE f.user_id = u.id_user) DESC LIMIT 6" 2>/dev/null ||
db -e "SELECT CONCAT('  ', role, '  ', email) FROM users ORDER BY role DESC, id_user LIMIT 8"
