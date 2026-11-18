# Sprint 2 — Login y conexión real (23–29 nov)

> Plan detallado pendiente: se completa al iniciar el sprint (23 nov). La tarea de compresión de fotos
> se adelantó el 17 nov por un pedido nuevo: la creación de publicación (PC1) tardaba 2,46 s en el backend.

Ramas: `feature/s2-compresion-fotos`, …

## Historias y tareas

### H0 — Fotos más livianas para PC1 (spec 09, adelantada el 17 nov)
- [x] Aprobar spec 09 y decidir el alcance → la app **sí** crea publicaciones (rol `SHELTER`).
- [x] 🔴🟢 `ImageResizeCalculatorTest` (IMG_CA01–03, CA06) y `JpegQualityStrategyTest` (IMG_CA05).
- [x] 🔴🟢 `RemotePublicationRepositoryTest` (IMG_CA08, CA09) y `PublicationMapperTest` con MockWebServer.
- [x] `AndroidImageCompressor` + `ImageModule`; `AndroidImageCompressorTest` en emulador (IMG_CA01, 03, 04, 07, 08).
- [ ] Enlazar `PublicationRepository` → `RemotePublicationRepository` cuando exista el `NetworkModule` (con login).
- [x] Redactar spec 10: pantalla de creación de publicación (albergue), con el estado "Preparando fotos…". → Aprobada el 17 nov (diseño con previews de Compose; se implementa en S3).
- [ ] IMG_CA10: medir en celular el peso de la petición y el nuevo tiempo del backend; anotarlo en la spec 09.
- [ ] Enviar a Stefany la pregunta 9 del contrato (subida en paralelo, transformación en Cloudinary, límite de 2 MB).

### Pendiente de planificar (roadmap)
- Login/registro (spec 00), `NetworkModule` con token, Feed y Perfil consumiendo la API (A1, A2, U1, F1, P1).
