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
- [ ] Selector de fotos (Photo Picker) + modelo de fotos elegidas, con máx. 5 y orden (PUB_CA03, REP_CA03).
- [ ] Borrador en DataStore con permiso persistente de las `Uri` (PUB_CA10, REP_CA09).
- [ ] Mensaje "Preparando fotos…" / progreso de subida (spec 09).

## H1 — Publicar mascota (spec 10)
- [ ] 🔴🟢 `PublicationFormValidatorTest` (PUB_CA02) y `JwtRoleParser` ya existe (rol en la sesión).
- [ ] 🔴🟢 `CreatePublicationViewModelTest` (PUB_CA03–CA09) con `FakePublicationRepository`.
- [ ] 🔴🟢 `ValidationErrorMapperTest` (`pet.name` → campo Nombre, PUB_CA06).
- [ ] UI: formulario con previews de los estados (edición, errores, "Preparando fotos…", "Publicando…", error de envío).
- [ ] Botón central según el rol: `SHELTER` → Publicar mascota; `USER`/`ADMIN` → Reportar (PUB_CA01, REP_CA01).
- [ ] 🔴🟢 `PublicationDraftStoreTest` (PUB_CA10) y diálogo de descarte (PUB_CA11).
- [ ] Recargar el Feed al publicar y "Ver ficha".

## H2 — Reportar (spec 06 v2)
- [ ] 🔴🟢 `ReportFormValidatorTest` (REP_CA02) y `ReportMapperTest`.
- [ ] 🔴🟢 `RemoteReportRepositoryTest`: `POST /api/reports` (JSON) y luego una llamada multipart `file` por foto.
- [ ] 🔴🟢 `CreateReportViewModelTest`: éxito total, error al crear, foto ilegible, fallo parcial y reintento solo de las fallidas (REP_CA04–CA08).
- [ ] UI: formulario y estado "Publicado con fotos pendientes", con previews.
- [ ] Borrador y diálogo de descarte (REP_CA09, CA10).

## Cierre
- [ ] `./gradlew testDebugUnitTest`, `lint` y `assembleDebug` en verde; tests de UI en emulador.
- [ ] Prueba manual contra el backend local; medir el tiempo de PC1 con fotos comprimidas (IMG_CA10).
- [ ] Actualizar `api-contract.md` (PC1, R2) y las specs 06 y 10.

## Fuera de este sprint
- Mapa (S5, solo si hay M1), análisis de foto con IA (R1), detalle de reporte y "Mis reportes".
