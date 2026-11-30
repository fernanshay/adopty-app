# Contrato de API — Adopty

> **Estado: BORRADOR propuesto desde el prototipo, revisado contra el backend el 9 nov 2026**
> (commit `4675fbd` de `StefanyConsuelo/AdoptyBackend`, rama `master`) y actualizado el 10 nov 2026
> con el commit `eb0e697` (ver "Cambios del backend tras la revisión"). Ver la sección "Diferencias detectadas":
> ningún endpoint coincide exactamente con el borrador. Hasta acordar cambios con Stefany, el frontend
> programa contra **lo que el backend tiene hoy** (columna "Backend tiene") y usa repositorios Fake para el resto.
> Este documento se escribió antes de poder leer el código del backend. Cada endpoint debe validarse contra el backend real (Swagger o controladores
> de Spring Boot) y marcarse como `CONFIRMADO`, `DIFERENTE` o `PENDIENTE`.
> El frontend programa contra lo que diga este archivo, así que se actualiza **antes** de cambiar código.

## Convenciones
- URL base: `BuildConfig.BASE_URL` (emulador: `http://10.0.2.2:8080/`; se fija con `adopty.baseUrl` en `local.properties`).
- Prefijo: `/api`.
- JSON con campos en `camelCase`. Fechas en ISO-8601 (`2026-11-09T14:30:00Z`).
- Autenticación: `Authorization: Bearer <jwt>` en todos los endpoints salvo los de `/api/auth`.
- Paginación: `?page=0&size=20` → respuesta `{ "content": [...], "page": 0, "totalPages": 5 }` (formato `Page` de Spring).
- Errores: código HTTP + cuerpo `{ "status": 400, "message": "Texto legible", "errors": { "campo": "detalle" } }`.
- Imágenes: el backend devuelve URLs absolutas; la subida es `multipart/form-data`.

## Resumen de endpoints

| # | Método y ruta | Uso en la app | Spec | Estado |
|---|---|---|---|---|
| A1 | `POST /api/auth/register` | Registro | 00 | DIFERENTE (conectado en S2: `POST /api/users`) |
| A2 | `POST /api/auth/login` | Inicio de sesión → token | 00 | DIFERENTE (conectado en S2) |
| U1 | `GET /api/users/me` | Mi perfil | 05 | DIFERENTE (conectado en S5) |
| U2 | `PUT /api/users/me/lifestyle` | Editar perfil de compatibilidad | 05 | DIFERENTE (conectado en S5: `PUT /api/users/me`) |
| F1 | `GET /api/feed?filter=ALL\|ADOPTION\|LOST\|FOUND&q=&page=&size=` | Feed principal | 01 | DIFERENTE (conectado en S2 combinando publicaciones + mascotas + reportes) |
| F2 | `POST /api/posts/{id}/like` · `DELETE /api/posts/{id}/like` | Me gusta | 01 | PENDIENTE |
| F3 | `GET /api/posts/{id}/comments` · `POST /api/posts/{id}/comments` | Comentarios | 01 | PENDIENTE |
| P1 | `GET /api/pets/{id}` | Perfil de mascota | 02 | DIFERENTE (conectado en S2) |
| P2 | `GET /api/compatibility/{idPet}` | Compatibilidad (puntaje, motivo, recomendación) | 02 | DIFERENTE |
| P3 | `GET /api/pets/{id}/similar` | Mascotas similares | 02 | PENDIENTE (S2: se aproxima con `GET /api/pets/status?petStatus=AVAILABLE`) |
| P4 | `POST /api/pets/{id}/favorite` · `DELETE …` | Guardar en favoritos | 02, 05 | PENDIENTE |
| P5 | `GET /api/users/me/favorites` | Pestaña Favoritos | 05 | PENDIENTE |
| M1 | `GET /api/map/markers?lat=&lng=&radiusKm=&filter=` | Mapa comunitario | 03 | PENDIENTE (no se usa: el mapa arma los marcadores en la app) |
| S1 | `GET /api/shelters/{id}` | Datos del albergue | 02, 08 | PENDIENTE |
| PC1 | `POST /api/publications/creation` (multipart: `data` JSON + `photos[]`) | Crear mascota + fotos + publicación en una llamada (rol `SHELTER`) | 09, 10 | CONFIRMADO (existe en backend; no estaba en el borrador) |
| R1 | `POST /api/reports/analyze-image` (multipart) | Análisis IA de la foto | 06 | PENDIENTE (fuera de alcance del MVP, 21 nov) |
| R2 | `POST /api/reports` (multipart) | Crear reporte | 06 | DIFERENTE (conectado en S3: JSON + una llamada `POST /api/reports/{id}/photos` con el campo `file` por foto) |
| R3 | `GET /api/users/me/reports` | Pestaña Mis reportes | 05 | PENDIENTE |
| T1 | `GET /api/adoption-test/questions` | Test de adopción | 05 | PENDIENTE |
| T2 | `POST /api/adoption-test/answers` | Enviar test | 05 | PENDIENTE |
| AD1 | `POST /api/adoption-requests` | Solicitud de adopción | 07 | DIFERENTE |
| AD2 | `GET /api/users/me/adoption-requests` | Seguimiento de solicitudes | 05 | DIFERENTE |
| C1 | `GET /api/conversations/mine` | Lista de conversaciones | 04, 11 | CONFIRMADO |
| C2 | `POST /api/conversations/{otherUserId}` | Crear o reutilizar la conversación (el mensaje va por C4) | 08, 11 | CONFIRMADO |
| C3 | `GET /api/conversations/{id}/messages` | Hilo de chat (sin paginación); `PATCH /api/messages/{id}/read` marca leído | 04, 11 | CONFIRMADO |
| C4 | `POST /api/conversations/{id}/messages` | Enviar mensaje `{content}` | 04, 11 | CONFIRMADO |

## Detalle de los endpoints principales

### A2 — Login
`POST /api/auth/login`
```json
{ "email": "mariana@mail.com", "password": "********" }
```
200:
```json
{ "token": "eyJhbGciOi...", "user": { "id": 7, "fullName": "Mariana Gómez", "email": "mariana@mail.com", "avatarUrl": null, "role": "ADOPTER" } }
```
401: credenciales inválidas.

### A1 — Registro
`POST /api/auth/register` → `{ "fullName", "email", "password", "phone", "district" }` → misma respuesta que login (201).

### F1 — Feed
`GET /api/feed?filter=ALL&page=0&size=10`
```json
{
  "content": [
    {
      "id": 101,
      "type": "ADOPTION",
      "author": { "id": 3, "name": "Albergue Huellitas de Amor", "avatarUrl": "https://…", "verified": true },
      "pet": {
        "id": 12, "name": "Canela", "species": "DOG", "breed": "Mestiza (Golden Retriever mix)",
        "ageText": "2 años", "size": "MEDIUM", "photoUrls": ["https://…"]
      },
      "district": "Miraflores, Lima",
      "createdAt": "2026-11-09T12:00:00Z",
      "description": "Canela es una perrita super cariñosa…",
      "tags": ["Esterilizada", "Vacunas completas"],
      "hashtags": ["AdoptaNoCompres", "Mestiza"],
      "compatibilityScore": 96,
      "aiBadge": null,
      "likeCount": 48, "commentCount": 12, "likedByMe": false, "savedByMe": false
    },
    {
      "id": 102,
      "type": "REPORT",
      "reportStatus": "SIGHTED",
      "author": { "id": 9, "name": "Pelusa", "avatarUrl": "https://…", "verified": false },
      "pet": { "id": null, "name": "Pelusa", "species": "CAT", "breed": "Siamés mix", "photoUrls": ["https://…"] },
      "district": "Surco, Lima",
      "lastSeenText": "Avistado cerca al Parque Loma Amarilla",
      "aiBadge": "Con collar detectado",
      "createdAt": "2026-11-09T09:00:00Z",
      "description": "Gato siamés mix avistado merodeando…",
      "tags": ["Collar celeste", "Siamés mix"],
      "likeCount": 29, "commentCount": 6, "likedByMe": false, "savedByMe": false
    }
  ],
  "page": 0, "totalPages": 4
}
```
`type`: `ADOPTION | REPORT`. `reportStatus`: `LOST | SIGHTED | FOUND | INJURED`.

### P1 — Perfil de mascota
`GET /api/pets/12`
```json
{
  "id": 12, "name": "Canela", "species": "DOG", "breed": "Mestiza (Golden Retriever mix)",
  "ageText": "2 años", "size": "MEDIUM", "weightKg": 14, "energyLevel": "MODERATE", "sex": "FEMALE",
  "status": "AVAILABLE", "district": "Miraflores, Lima",
  "photoUrls": ["https://…", "https://…"],
  "traits": ["Esterilizado", "Vacunas completas", "Apto para departamento", "Sociable con niños"],
  "description": "Canela es una perrita super cariñosa, obediente…",
  "shelter": { "id": 3, "name": "Albergue Huellitas de Amor", "district": "Miraflores, Lima", "verified": true, "lat": -12.12, "lng": -77.03 }
}
```

### P2 — Compatibilidad
`GET /api/compatibility/12` (rol `USER`; un albergue recibe 403)
```json
{ "score": 87, "reason": "Vives en departamento y Canela es tranquila.", "recommendation": "Pasea 2 veces al día." }
```
La genera una IA externa (Groq): puede tardar o fallar (el backend responde error y la app muestra un mensaje discreto). Sustituye al desglose `items` del diseño original.

### R1 — Análisis IA de la foto
`POST /api/reports/analyze-image` · multipart, campo `image`
```json
{ "species": "DOG", "breed": "Mestizo", "size": "MEDIUM", "colors": ["Marrón", "Blanco"], "condition": "HEALTHY", "features": ["Collar rojo"], "confidence": 0.91 }
```

### R2 — Crear reporte
`POST /api/reports` · multipart: `image` + parte `data` (JSON):
```json
{
  "status": "FOUND", "condition": "HEALTHY", "urgency": "MEDIUM",
  "species": "DOG", "size": "MEDIUM", "colors": ["Marrón", "Blanco"],
  "description": "Perrito dócil y tranquilo esperando cerca de los juegos infantiles…",
  "lat": -12.135, "lng": -77.02, "addressText": "Parque Loma Amarilla, Surco"
}
```
201 → el reporte creado con `id`.

### AD1 — Solicitud de adopción
`POST /api/adoption-requests`
```json
{
  "petId": 12,
  "housingType": "APARTMENT",
  "hasSafetyNets": true,
  "hasOtherPets": false,
  "hoursAlonePerDay": "FOUR_TO_SIX",
  "previousExperience": true,
  "message": "Opcional"
}
```
201 → `{ "id": 55, "status": "PENDING", "createdAt": "…" }`.

### C2 — Iniciar conversación (contacto rápido)
`POST /api/conversations` → `{ "shelterId": 3, "petId": 12, "message": "¡Hola! Me encantó Canela. ¿Sigue disponible?" }` → la conversación creada (o la existente) con `id`.

### C1 / C3 / C4 — Mensajes
```json
// C1 item
{ "id": 4, "title": "Albergue Huellitas de Amor", "avatarUrl": "…", "verified": true, "petName": "Buddy",
  "lastMessage": "Buddy fue evaluado por el veterinario y ya…", "lastMessageAt": "…", "unreadCount": 2 }
// C3 item
{ "id": 901, "senderId": 3, "mine": false, "text": "…", "sentAt": "…" }
```
Para el MVP los mensajes se actualizan consultando cada X segundos (polling). WebSocket queda como mejora.

## Diferencias detectadas con el backend real
Revisión del 9 nov 2026 contra el código (controladores, DTOs, seguridad y manejador de errores).

### Por endpoint
| # | Contrato dice | Backend tiene | Estado | Decisión |
|---|---|---|---|---|
| A1 | `POST /api/auth/register` `{fullName,email,password,phone,district}` → token + user | `POST /api/users` (público) `{firstName, lastName, email, phone?, password (8+), hoursAwayPerDay, hasChildren, hasOtherPets, housingType, activityLevel}` → 201 `UserResponseDTO` (sin token). Siempre rol `USER` | DIFERENTE | Usar el del backend; tras registrar, hacer login. Pregunta a Stefany: ¿distrito? |
| A2 | `POST /api/auth/login` → `{token, user}` | Misma ruta → `{tokenType, accessToken, expiresIn}` (sin user). Token de **15 min, sin refresh** | DIFERENTE | Usar el del backend; luego `GET /api/users/me`. Pedir token más largo o refresh. |
| U1 | `GET /api/users/me` | Existe → `{firstName, lastName, email, phone, hoursAwayPerDay, hasChildren, hasOtherPets, housingType, activityLevel, registrationDate}` (sin id, rol, distrito ni avatar) | DIFERENTE | Usar el del backend; pedir `idUser`, `role`, `district`. |
| U2 | `PUT /api/users/me/lifestyle` | `PUT /api/users/me` con el perfil completo (incluye estilo de vida). Extra: `PATCH /api/users/me/password` | DIFERENTE | Usar el del backend. **Conectado y probado el 24 nov contra `162aa4f` (spec 05).** Body `{firstName, lastName, phone?, hoursAwayPerDay, hasChildren, hasOtherPets, housingType, activityLevel}` (sin correo), misma respuesta que U1. Sin campos de preferencias (especie, tamaño, edad): pedirlos a Stefany. La ficha toma la ubicación aproximada de `location` en `GET /api/publications/type` (spec 02). |
| F1 | `GET /api/feed?filter&page&size` mixto y paginado | Solo `GET /api/publications/type?publicationType=ADOPTION` → lista sin paginar `{title, detail, publicationDate, publicationType, petId}` (sin id de publicación ni datos de la mascota). Reportes aparte: `GET /api/reports`, `GET /api/reports/type?type=LOST\|FOUND`. `GET /api/publications` está permitido en seguridad pero no existe en el controlador | DIFERENTE | Fake en S1. En S2, combinar publicaciones + `/api/pets/{id}` + reportes. Pedir id, mascota embebida y paginación. |
| F2, F3 | Likes y comentarios | No existe | PENDIENTE | Fake. |
| P1 | `GET /api/pets/{id}` | Existe (público) → `{idPet, name, breed, age (int), weight, description, vaccinated, sterilized, goodWithChildren, goodWithOtherPets, healthCondition, specie, gender, petStatus, idealHousing, energyLevel, createdAt, photos[{idPhotoPet, imageUrl, primaryPhoto, displayOrder}]}`. Sin tamaño, distrito ni albergue | DIFERENTE | Usar el del backend; tamaño y albergue quedan Fake/ocultos. |
| P2–P5 | Compatibilidad, similares, favoritos | No existen. Extras: `GET /api/pets/search?name=`, `GET /api/pets/status?petStatus=` | PENDIENTE | Fake. |
| M1 | Marcadores del mapa | No existe | PENDIENTE | No se usa (spec 03): `GET /api/reports/type?type=LOST\|FOUND`, `GET /api/publications/type?publicationType=ADOPTION` y `GET /api/pets/{id}` al tocar una adopción. |
| S1 | `GET /api/shelters/{id}` | No existe (albergue es solo un rol de usuario) | PENDIENTE | Fake. |
| R1 | Análisis IA de la foto | No existe (`GeminiService` vacío) | PENDIENTE | Fake; la app permite llenar a mano (REP_CA03). |
| R2 | `POST /api/reports` multipart con lat/lng y rasgos | `POST /api/reports` **JSON** `{title, description, location (texto ≤200), type LOST\|FOUND}` → luego `POST /api/reports/{id}/photos` (multipart, campo `file`). Solo rol `USER`/`ADMIN` | DIFERENTE | Usar el del backend (2 llamadas). Pedir lat/lng, especie, tamaño, colores, condición, urgencia. |
| R3 | `GET /api/users/me/reports` | No existe | PENDIENTE | Fake. |
| PC1 | (no estaba en el borrador) | `POST /api/publications/creation` multipart: parte `data` = `{title (≤150), detail (≤500), pet: PetRequestDTO}` y parte `photos` (1..n archivos, obligatoria). Solo rol `SHELTER`. Crea la mascota, **sube cada foto a Cloudinary en serie dentro de la misma petición** y crea la publicación; si algo falla borra las fotos subidas. → 201 `PublicationResponseDTO`. Visto en la copia local (commit `53f39f5`, código del 3 nov) | CONFIRMADO | Medido: **2,46 s** por creación. El frontend comprime cada foto antes de enviarla (spec 09). Ver pregunta 9. |
| T1, T2 | Test de adopción | No existe (el estilo de vida va en el registro y en `PUT /api/users/me`) | PENDIENTE | Fake / usar datos de U1. |
| AD1 | `POST /api/adoption-requests` con respuestas del hogar | Existe, body solo `{idPet}` → 201 `{idAdoptionRequest, adoptionRequestStatus, requestDate, idPet}`. Solo rol `USER`/`ADMIN`. Desde `eb0e697`: 409 si el usuario ya pidió esa mascota en la publicación vigente; 404 si la mascota no tiene publicación activa | DIFERENTE | Usar el del backend; respuestas del formulario sin destino hasta que Stefany decida. | **Conectado el 21 nov (spec 07), pero ver el bug de la pregunta 12: la solicitud se guarda a nombre del albergue.**
| AD2 | `GET /api/users/me/adoption-requests` | `GET /api/adoption-requests/mine` | DIFERENTE | Usar el del backend. | **Conectado, pero devuelve `[]` por el mismo bug (pregunta 12).**
| C1–C4 | Conversaciones y mensajes | Existen desde la copia local `8823d53` (30 nov). Ver "Mensajería y notificaciones (30 nov)" | CONFIRMADO | Real (spec 11). |

### Diferencias transversales
| Tema | Contrato dice | Backend tiene |
|---|---|---|
| Fechas | ISO-8601 con zona (`…Z`) | `LocalDateTime` sin zona (`2026-11-09T14:30:00`) |
| Errores | `{status, message, errors}` | `{timestamp, status, error, message, validations?}` (también en 401/403) |
| IDs | `id` | `idPet`, `idAdoptionRequest`, `idReport`, `idPhotoPet`… |
| Paginación | `Page` de Spring | Listas simples, sin paginación |
| Roles | `ADOPTER`… | `ADMIN`, `SHELTER`, `USER` |
| Enums | — | `Specie {DOG, CAT}`, `Gender {MALE, FEMALE}`, `PetStatus {AVAILABLE, ADOPTED}`, `ActivityLevel {LOW, MEDIUM, HIGH}`, `HousingType {APARTMENT, HOUSE, HOUSE_WITH_GARDEN, FARM, SHELTER, OTHER}`, `ReportType {LOST, FOUND}`, `AdoptionRequestStatus {PENDING, APPROVED, REJECTED, NOT_SELECTED}` |
| Subida de archivos | Máx. no definido | 10 MB por archivo, 11 MB por petición |

### Cambios del backend tras la revisión (commit `eb0e697`, 9 nov 2026 23:19)
| Cambio | Impacto en el frontend |
|---|---|
| `server.port=8081` en `application.properties` (antes 8080 por defecto). **21 nov: solo estaba en otra rama; `master` usa 8080** | El valor por defecto de `BASE_URL` en debug (`:8080`) ya no apunta al backend. Mientras se confirma (pregunta 7), usar `adopty.baseUrl=http://10.0.2.2:8081/` en `local.properties`. |
| La solicitud de adopción ahora se liga a la **publicación activa** de la mascota, no a la mascota | AD1: nuevo 404 "La mascota no tiene una publicación activa" y 409 "Ya existe una solicitud de adopción para esta mascota y publicación" (cubre ADP_CA04). El body sigue siendo `{idPet}`. |
| `PATCH /api/adoption-requests/{id}/status` se reemplaza por `PATCH …/{id}/approve` y `PATCH …/{id}/reject` (sin body), solo `SHELTER`/`ADMIN` dueño de la publicación | Sin impacto: la app del adoptante no resuelve solicitudes. |
| Una mascota solo puede tener una publicación activa (`POST /api/publications` → 409 si ya existe) | En el feed real no debería haber publicaciones duplicadas de la misma mascota. |
| Al aprobar una solicitud: la mascota pasa a `ADOPTED`, las demás pendientes a `NOT_SELECTED` y la publicación se cierra | Coherente con PET_CA06 y con el seguimiento de solicitudes (AD2). |

### Verificado contra el backend real (21 nov 2026, copia local `53f39f5`, puerto 8080)
| Tema | Resultado |
|---|---|
| `expiresIn` del login | Viene en **segundos** (`900`). El JWT trae `{iss, sub, role, exp, iat}`; `sub` es el id del usuario y `role` es `USER`/`SHELTER`/`ADMIN`. |
| Registro (A1) | 201 con el usuario (sin id ni rol, y `phone: null`). Correo repetido → **409** `"Ya existe un usuario registrado con el correo: …"`. |
| Errores de validación | 400 con `validations` cuyas claves son los nombres del DTO (`firstName`, `email`, `password`…). Los mensajes llegan en español. |
| Contraseña | El límite real es **8 a 32** (33 da 400), pero el mensaje dice "entre 8 y 255 caracteres". Es un error de texto en `UserValidateMessage.PASSWORD_LENGTH`. |
| Reportes (R2) | Probado el 21 nov: `POST /api/reports` crea el reporte y el Feed lo muestra enseguida. Las fotos se suben aparte, y si la subida falla el reporte queda creado **sin fotos** (no hay forma de borrarlo). Ese caso se probó con una URL de Cloudinary falsa. |
| Token inválido o vencido | Un `Authorization: Bearer` malo devuelve **401 incluso en endpoints públicos** (`GET /api/reports`). Por eso la app nunca envía un token que ya venció localmente. |

### Backend `master` (commit `162aa4f`, 21 nov 2026): cambios que afectan a la app
Verificado levantando el backend actual y llamando a cada endpoint (no solo leyendo el código).

| Tema | Antes (copia `53f39f5`) | Ahora (`master`) | Estado en la app |
|---|---|---|---|
| Puerto | 8080 (algunas ramas, 8081) | **8080** | Corregido: `BASE_URL` por defecto en 8080. |
| Lista de reportes | `GET /api/reports` | **Ya no existe** (401 sin token). Solo `GET /api/reports/type?type=LOST\|FOUND` | **Corregido**: "Todos" pide los dos tipos. Antes el 401 cerraba la sesión del usuario. |
| Reportes cerrados | No había estado | La respuesta trae `status` `OPEN`\|`CLOSED`; `PATCH /api/reports/{id}/close` (dueño `USER`, 409 si ya está cerrado). La lista incluye los cerrados | **Corregido**: el Feed oculta los cerrados. |
| Crear reporte (R2) | `{title, description, location, type}` | Además **`latitude` y `longitude` obligatorios** (-90..90 y -180..180): sin ellos, 400 | **Corregido (21 nov)**: botón "Usar mi ubicación actual" con GPS; envía `latitude` y `longitude`. Probado contra el backend. |
| Quién reporta | `USER` y `ADMIN` | **Solo `USER`** (`SHELTER` y `ADMIN` reciben 403; también las fotos y cerrar) | Decidido: el botón central de un `ADMIN` se queda igual; recibe 403 y la app muestra "Tu cuenta no puede crear reportes." |
| Publicaciones | `{title, detail}` | Además **`location` (≤200), `latitude`, `longitude`**, también en la respuesta | El Feed ya muestra `location` como distrito. Publicar corregido (ver abajo). |
| Crear publicación (PC1) | `POST /api/publications/creation` con parte JSON `data` + `photos` | La misma ruta ahora recibe **campos de formulario planos** (`@ModelAttribute`): `title`, `detail`, `location`, `latitude`, `longitude`, `pet.name`, `pet.breed`, … y `photos`. La parte `data` da 400 | **Corregido (21 nov)**: campos planos y ubicación con GPS. Verificado contra el backend hasta la validación; falta probar con un Cloudinary real. |
| Detalle de publicación | No existía | `GET /api/publications/{id}/detail` (`USER`): `{publication, pet, photos, compatibility}` | Sin usar todavía. |
| Compatibilidad (P2) | PENDIENTE | **Existe**: `GET /api/compatibility/{idPet}` (`USER`) → `{score, reason, recommendation}`; la genera una IA externa (Groq) | Hoy la tarjeta muestra error (501 falso). Hay que adaptar la pantalla: ya no hay desglose por vivienda, familia, tiempo y preferencias. |
| Recomendaciones | No existía | `GET /api/compatibility/recommendations?idPublication=` → `[{idPet, idPublication, petName, primaryPhotoUrl, score, shortReason}]` | Podría reemplazar "mascotas similares". |
| Solicitud de adopción (AD1) | `POST` con `{idPet}` | Igual; **solo `USER`**. Aprobar y rechazar: `PATCH …/{id}/approve` y `…/reject` (`SHELTER`). `GET /api/adoption-requests/**` para `USER` y `SHELTER` | Pendiente de implementar (S4). |
| Mensajería (C1–C4) | No existe | **Sigue sin existir** | Fake (S4). |
| Sin cambios | | Login, registro, errores, JWT de 15 min, `GET /api/users/me`, mascotas públicas | |

### Preguntas para Stefany
1. Feed: agregar `idPublication`, mascota embebida (nombre, foto principal) y paginación; implementar `GET /api/publications`.
2. Token: ¿alargar a 24 h en desarrollo o agregar refresh token?
3. `GET /users/me` y login: agregar `idUser`, `role`, `district`.
4. Reportes: ¿lat/lng, especie, tamaño, colores, condición, urgencia? ¿Análisis IA (R1)?
5. Solicitud de adopción: ¿guardar las respuestas del formulario o tomarlas del perfil?
6. ¿Albergue como entidad ligada a la mascota, compatibilidad, favoritos y mensajería? ¿Orden y fechas?
7. Puerto: ¿el `8081` es definitivo o solo de tu máquina? (El frontend usaba `8080` por defecto.) **17 nov:** la app usa `8081` por defecto, pero la copia local del backend (rama `chore/entorno-local-errores-postman`, `53f39f5`) arranca en `8080` porque no tiene `server.port`; para probarla se usa `adopty.baseUrl=http://10.0.2.2:8080/` en `local.properties`.
8. Reportes: el prototipo tiene "Avistado" además de perdido/encontrado. ¿Se agregará `SIGHTED` a `ReportType`?
9. Creación de publicación (PC1, 2,46 s): el frontend enviará fotos JPEG de máx. 1080 px y ~500 KB (spec 09). En el backend, ¿se pueden subir las fotos a Cloudinary en paralelo, agregar una transformación entrante (`width: 1080, crop: limit, quality: auto`) y bajar `max-file-size` a ~2 MB?
10. Contraseña: el mensaje de validación dice "entre 8 y 255 caracteres" pero el límite real es 8–32 (`UserConstant.PASSWORD_MAX_LENGTH`). ¿Corriges el texto, o el límite correcto es 255?
11. Reportes: hoy solo `USER` y `ADMIN` pueden crear reportes y subir sus fotos (`SHELTER` recibe 403). ¿Puede un albergue reportar un animal? Además, ¿hay un límite de fotos por reporte y se puede agregar `DELETE /api/reports/{id}`?
   **21 nov:** `master` (commit `162aa4f`) usa 8080; la app volvió al 8080 por defecto.
12. **Solicitudes de adopción (bug, 21 nov, `162aa4f`):** `AdoptionRequestMapperImpl.toEntity` asigna `user = publication.getUser()` (el albergue) en vez del usuario que envía. Efectos verificados con una base limpia: `GET /api/adoption-requests/mine` devuelve `[]` aunque la solicitud exista, y un segundo usuario recibe 409 para una mascota que nunca pidió (solo cabe una solicitud por publicación). ¿Se corrige con `@Mapping(target = "user", source = "user")`? Además, tras un rechazo (`REJECTED`) el mismo usuario no puede volver a solicitar: ¿es lo deseado?
13. **Mensajería (C1–C4):** el backend actual no la tiene. La app ya tiene las pantallas (specs 04 y 08) con un repositorio falso en memoria. ¿Habrá mensajería en el MVP? Si sí, la app espera: `GET /api/conversations` → `[{id, title, verified, petId, petName, lastMessage, lastMessageAt, unreadCount}]`; `POST /api/conversations` con `{petId, message}` → `{id}` (reutiliza la conversación si ya existe para esa mascota; **sin `shelterId`**: el backend debería deducir el albergue desde la publicación, porque la app no lo recibe); `GET /api/conversations/{id}/messages` → `[{id, text, mine, sentAt}]` (abrirla la marca como leída); `POST /api/conversations/{id}/messages` con `{text}` → el mensaje guardado. La app consulta los mensajes cada 5 s mientras el chat está a la vista.
14. **Respuestas de Stefany (24 nov):** mensajería en desarrollo (todavía no en `master`, `162aa4f`); los bugs de solicitudes (pregunta 12) se corrigen **después** de la HU-13; sí habrá notificaciones, favoritos, "me gusta" y comentarios; el análisis de fotos está en evaluación. **Por pedir** cuando publique: formato de cada endpoint nuevo, enlace público para compartir una publicación (HU-15), y datos del solicitante en las solicitudes que ve el albergue (HU-11: hoy la respuesta solo trae `idPet`).

### Mensajería y notificaciones (30 nov)
Leído en la copia local `~/development/adopty-backend-8823d53`. Reemplaza lo propuesto en las secciones de C1–C4.
- Conversación: `{idConversation, userId, userName, lastMessage, lastMessageDate}`. Sin mascota ni no leídos; `lastMessage` y la fecha pueden ser nulos.
- Mensaje: `{idMessage, senderId, content, sentAt, read}`. El id propio es el `sub` del JWT.
- Notificaciones: `GET /api/notifications` → `[{idNotification, title, message, type, read, createdAt}]`; `PATCH …/{id}/read` y `…/read-all` → 204.
- `PublicationResponseDTO.userId` (dueño): agregado el 30 nov **solo en la copia local**; falta subirlo al repositorio del backend. Sin él, "Contactar" no está disponible.
