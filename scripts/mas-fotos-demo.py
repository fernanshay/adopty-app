#!/usr/bin/env python3
"""Agrega fotos a las mascotas de la base de demostración para que la ficha tenga galería (3 por mascota).

Las imágenes salen de servicios públicos (dog.ceo, por raza, y thecatapi): son animales de la misma raza o especie,
no la misma mascota. Solo para la demo con la base LOCAL. Uso, con el backend levantado:  python3 scripts/mas-fotos-demo.py
"""
import json
import os
import subprocess
import urllib.request

CONTAINER = os.environ.get('ADOPTY_DB_CONTAINER', 'adopty-mysql-demo')
TARGET = 3
# Palabra en la raza (en español o inglés) -> raza de dog.ceo
BREEDS = [('beagle', 'beagle'), ('labrador', 'labrador'), ('golden', 'retriever/golden'), ('shih', 'shihtzu'),
          ('shitz', 'shihtzu'), ('pequin', 'pekinese'), ('husky', 'husky'), ('poodle', 'poodle/standard'),
          ('caniche', 'poodle/toy'), ('pastor', 'germanshepherd'), ('bulldog', 'bulldog/french'), ('pug', 'pug'),
          ('chihuahua', 'chihuahua'), ('boxer', 'boxer'), ('schnauzer', 'schnauzer/miniature'), ('cocker', 'spaniel/cocker'),
          ('dalmat', 'dalmatian'), ('salchicha', 'dachshund'), ('dachshund', 'dachshund'), ('collie', 'collie/border')]


def sql(query):
    cmd = ('source ~/.config/adopty/backend.env; docker exec -i -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" %s '
           'mysql -u root --default-character-set=utf8mb4 -N adopty' % CONTAINER)
    p = subprocess.run(['bash', '-c', cmd], input=query, capture_output=True, text=True, check=True)
    return [line.split('\t') for line in p.stdout.splitlines()]


def get_json(url):
    request = urllib.request.Request(url, headers={'User-Agent': 'demo-local'})
    with urllib.request.urlopen(request, timeout=20) as response:
        return json.load(response)


def works(url):
    code = subprocess.run(['curl', '-sL', '-m', '15', '-o', '/dev/null', '-w', '%{http_code} %{content_type}', url],
                          capture_output=True, text=True).stdout
    return code.startswith('200 image')


def candidates(specie, breed, amount):
    if specie == 'CAT':
        return [get_json('https://api.thecatapi.com/v1/images/search?mime_types=jpg&size=med')[0]['url']
                for _ in range(amount)]
    kind = next((api for word, api in BREEDS if word in breed.lower()), 'retriever/golden' if 'gold' in breed.lower() else 'mix')
    return get_json('https://dog.ceo/api/breed/%s/images/random/%d' % (kind, amount))['message']


pets = sql('SELECT p.id_pet, p.specie, p.breed, p.name, COUNT(f.id_photo_pet) FROM pets p '
           'LEFT JOIN photo_pets f ON f.pet_id = p.id_pet GROUP BY p.id_pet, p.specie, p.breed, p.name')
inserted = 0
for pet_id, specie, breed, name, have in pets:
    missing = TARGET - int(have)
    if missing <= 0:
        continue
    try:
        urls = [u for u in candidates(specie, breed, missing + 2) if len(u) <= 255 and works(u)][:missing]
    except Exception as error:  # un servicio caído no debe frenar al resto
        print('  sin fotos para %s: %s' % (name, error))
        continue
    for offset, url in enumerate(urls):
        safe = url.replace("'", "''")
        sql("INSERT INTO photo_pets (display_order, photo_url, primary_photo, pet_id) VALUES (%d, '%s', b'0', %s);"
            % (int(have) + offset, safe, pet_id))
        inserted += 1
    print('  %-10s %-28s +%d' % (name[:10], breed[:28], len(urls)))
total = sql('SELECT COUNT(*) FROM photo_pets')[0][0]
print('Fotos agregadas: %d · total en la base: %s' % (inserted, total))
