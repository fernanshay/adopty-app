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
- [x] 🔴🟢 **Reportar:** `latitude` y `longitude` son obligatorias. Botón "Usar mi ubicación actual" con GPS (REP_CA11, spec 06):
  probado en el emulador contra el backend actual.
- [x] 🔴🟢 **Publicar:** campos planos (`pet.name`, …) y `location`, `latitude`, `longitude` con GPS (PUB_CA12 y CA13, spec 10).
  Falta probar la publicación con éxito de punta a punta (Cloudinary real).
- [x] 🔴🟢 **Compatibilidad (P2) (hecha: puntaje, motivo y recomendación; oculta para albergue):** existe `GET /api/compatibility/{idPet}` → `{score, reason, recommendation}`, generado por una
  IA externa (Groq).
- [x] **Roles:** solo `USER` puede reportar. El botón central de un `ADMIN` se queda como está: el backend responde 403 y se muestra "Tu cuenta no puede crear reportes."

## H1 — Solicitud de adopción (spec 07 v2)
- [x] Reescribir la spec 07: resumen del perfil (`GET /api/users/me`) y "Enviar solicitud" con `{idPet}`; sin repetir las
  preguntas del Figma (el backend no las guarda).
- [x] 🔴🟢 `RemoteAdoptionRepositoryTest`, `AdoptionMapperTest`: `POST /api/adoption-requests`, `GET /api/adoption-requests/mine`, `GET /api/users/me`, 404, 403 y 409.
- [x] 🔴🟢 `AdoptionRequestViewModelTest` (ADP_CA01–CA08): botón "Solicitud enviada" si ya existe (`mine`); 409 → "Ya enviaste una solicitud".
- [x] UI del modal y del botón del perfil, con tests de UI y capturas.
- [x] Prueba real: mascota con publicación sembrada por API; el modal carga el resumen desde `users/me` y el envío da 201.
- [ ] **Bug del backend** (ver spec 07): la solicitud se guarda a nombre del albergue → `mine` vacío y solo una solicitud por publicación. Avisar a Stefany.

## H2 — Contacto con el albergue y mensajes (specs 08 y 04) con datos falsos
- [ ] Marcar C1–C4 como `PENDIENTE` y preguntar a Stefany si habrá mensajería o se recorta del MVP.
- [ ] `FakeConversationRepository` y las pantallas (lista, chat, modal de contacto) con tests.

## Cierre
- [ ] `./gradlew testDebugUnitTest`, `lint` y `assembleDebug` en verde; tests de UI en emulador.
- [ ] Prueba manual contra el backend actual.
