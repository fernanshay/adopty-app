# Sprint 4 — Backend actual, solicitud de adopción y mensajes (7–13 dic)

> Plan provisional escrito el 21 nov (el proyecto va adelantado). Se confirma al empezar.

## Meta
La app funciona contra el backend `master` actual (commit `162aa4f`) y el adoptante puede solicitar una adopción. El
contacto con el albergue y los mensajes siguen con datos falsos porque el backend no tiene mensajería.

Ramas: `feature/s4-integracion-backend-actual`, `feature/s4-solicitud-adopcion`, `feature/s4-mensajes`.
Cada tarea ≤ medio día.

## Por qué cambió el plan
El 21 nov se levantó el backend actual (descargado de `StefanyConsuelo/AdoptyBackend`) en un MySQL aparte y se probó
cada endpoint. Varias cosas que la app ya usaba cambiaron (ver `api-contract.md` → "Backend `master`"). El peor caso:
el Feed "Todos" llamaba a `GET /api/reports`, que ya no existe, y el 401 **cerraba la sesión del usuario**.

## H0 — Adaptar la app al backend actual
- [x] 🔴🟢 Feed: "Todos" pide perdidos y encontrados por separado (`RemoteFeedRepositoryTest`).
- [x] 🔴🟢 Feed: los reportes cerrados (`status = CLOSED`) no se muestran.
- [x] 🔴🟢 Feed: la `location` de la publicación se muestra como distrito.
- [x] Puerto por defecto 8080 (el 8081 era de otra rama).
- [x] La etiqueta "Reporte: Encontrado" no se aplasta con un título largo (`PostCardTest`).
- [ ] **Reportar:** `latitude` y `longitude` son obligatorias (400 sin ellas). Falta decidir cómo se obtiene la ubicación
  (spec 06 v3).
- [ ] **Publicar:** el formulario multipart ahora son campos planos (`pet.name`, …) y exige `location`, `latitude` y
  `longitude` (spec 10 v3).
- [x] 🔴🟢 **Compatibilidad (P2) (hecha: puntaje, motivo y recomendación; oculta para albergue):** existe `GET /api/compatibility/{idPet}` → `{score, reason, recommendation}`, generado por una
  IA externa (Groq). Hay que adaptar la tarjeta (spec 02).
- [ ] **Roles:** solo `USER` puede reportar. Qué hace el botón central de un `ADMIN`.

## H1 — Solicitud de adopción (spec 07 v2, pendiente de reescribir)
- [ ] Reescribir la spec 07: resumen del perfil (`GET /api/users/me`) y "Enviar solicitud" con `{idPet}`; sin repetir las
  preguntas del Figma (el backend no las guarda).
- [ ] 🔴🟢 `RemoteAdoptionRepositoryTest`: `POST /api/adoption-requests`, `GET /api/adoption-requests/mine`, 404 y 409.
- [ ] 🔴🟢 ViewModel del perfil: botón "Solicitud enviada" si ya existe (`mine`); 409 → "Ya enviaste una solicitud".
- [ ] UI del modal con previews y capturas.
- [ ] Prueba real: sembrar una mascota con publicación (`POST /api/pets` y `POST /api/publications`, sin Cloudinary).

## H2 — Contacto con el albergue y mensajes (specs 08 y 04) con datos falsos
- [ ] Marcar C1–C4 como `PENDIENTE` y preguntar a Stefany si habrá mensajería o se recorta del MVP.
- [ ] `FakeConversationRepository` y las pantallas (lista, chat, modal de contacto) con tests.

## Cierre
- [ ] `./gradlew testDebugUnitTest`, `lint` y `assembleDebug` en verde; tests de UI en emulador.
- [ ] Prueba manual contra el backend actual.
