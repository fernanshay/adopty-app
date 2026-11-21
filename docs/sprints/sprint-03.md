# Sprint 3 — Publicar mascota y Reportar (30 nov–6 dic)

> Plan provisional escrito el 21 nov (el sprint se adelantó). Se confirma al empezar.

## Meta
Un albergue publica una mascota con fotos (spec 10) y un adoptante reporta un animal perdido o encontrado (spec 06),
ambos contra el backend real. Las fotos se comprimen antes de subirse (spec 09).

Ramas: `feature/s3-publicar-mascota`, `feature/s3-reportar`. Cada tarea ≤ medio día.

## Antes de empezar
- [x] Aprobar spec 06 v2 y decidir qué pasa con `SHELTER` → el botón central de un albergue va directo a Publicar mascota (21 nov).
- [ ] Cuenta `SHELTER` de prueba (pregunta 1 a Stefany); sin ella no se puede probar PC1 de punta a punta.

## Piezas compartidas
- [x] Selector de fotos: `PhotoList` (máx. 5 y orden) y `PhotoPickerSection` compartidos (PUB_CA03, REP_CA03). El Photo Picker se lanza desde cada pantalla.
- [x] Borrador en DataStore **solo de textos** (decisión del 21 nov: las fotos se vuelven a elegir) (PUB_CA10, REP_CA09): `core/draft` y `DraftBanner`.
- [x] "Preparando fotos…" → "Publicando…" (Publicar, con `onPhotosPrepared`) y "Preparando fotos…" → "Publicando reporte…" → "Subiendo foto i de n…" (Reportar).

## H1 — Publicar mascota (spec 10)
- [x] 🔴🟢 `PublicationFormValidatorTest` (PUB_CA02) y `JwtRoleParser` ya existe (rol en la sesión).
- [x] 🔴🟢 `CreatePublicationViewModelTest` (PUB_CA02–CA09 y CA11) con un repositorio falso de prueba.
- [x] 🔴🟢 Mapeo de `validations` del backend (`pet.name` → Nombre, PUB_CA06): vive en el ViewModel y se prueba en `CreatePublicationViewModelTest`.
- [x] UI: formulario con previews de los estados y capturas en `docs/specs/capturas/10-publicacion/`.
- [x] Botón central según el rol: `SHELTER` → Publicar mascota; `USER`/`ADMIN` → Reportar (PUB_CA01, REP_CA01). Probado en emulador con una cuenta de cada rol.
- [x] 🔴🟢 `DraftStoreTest`, `DraftKeeperTest` y los casos de borrador de `CreatePublicationViewModelTest` (PUB_CA10).
- [x] Diálogo de descarte (PUB_CA11).
- [x] Recargar el Feed al publicar y "Ver ficha" (`FeedNotice`, probado en `FeedViewModelTest` y `FeedNoticeTest`).

## H2 — Reportar (spec 06 v2)
- [x] 🔴🟢 `ReportFormValidatorTest` (REP_CA02) y el mapper (`toDto`, en `RemoteReportRepositoryTest`).
- [x] 🔴🟢 `RemoteReportRepositoryTest`: `POST /api/reports` (JSON) y luego una llamada multipart `file` por foto.
- [x] 🔴🟢 `CreateReportViewModelTest`: éxito total, error al crear, foto ilegible, fallo parcial y reintento solo de las fallidas (REP_CA04–CA08).
- [x] UI: formulario y estado "Publicado con fotos pendientes", con previews y capturas en `docs/specs/capturas/06-reporte/`.
- [x] 🔴🟢 Borrador (REP_CA09): casos de borrador de `CreateReportViewModelTest`.
- [x] Diálogo de descarte (REP_CA10). Con fotos pendientes, "atrás" equivale a "Ahora no".

## Decisiones pendientes
- ~~**Borrador (PUB_CA10 y REP_CA09)**~~ **Decidido el 21 nov:** se guardan solo los textos y las fotos se eligen de nuevo.
  Motivo original: las specs pedían guardar textos y fotos, pero las `Uri` del Photo Picker son permisos
  temporales y no está confirmado que se puedan conservar tras cerrar sesión. Propuesta: guardar solo los textos y pedir
  elegir las fotos de nuevo. Hay que aprobar el cambio en las dos specs antes de programarlo.

## Cierre
- [x] `./gradlew testDebugUnitTest`, `lint` y `assembleDebug` en verde; tests de UI en emulador (21 nov: 292 unitarios, 99 de UI, lint sin errores).
- [ ] Prueba manual contra el backend local; medir el tiempo de PC1 con fotos comprimidas (IMG_CA10).
- [x] Actualizar `api-contract.md` (R2) y las specs 06 y 10. PC1 queda sin probar de punta a punta (Cloudinary real).

## Fuera de este sprint
- Mapa (S5, solo si hay M1), análisis de foto con IA (R1), detalle de reporte y "Mis reportes".
