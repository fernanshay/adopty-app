# Sprint 2 — Login y conexión real (23–29 nov)

## Meta
La app consume el backend real: el Feed (publicaciones + reportes) y el Perfil de mascota muestran datos
de la API, y el usuario puede registrarse, iniciar sesión y mantener su sesión. Lo que el backend aún no
tiene (likes, compatibilidad, albergue, favoritos) sigue con Fake.

Ramas: `feature/s2-compresion-fotos` (#4), `feature/s2-login` (este plan + red + Feed/Perfil reales), `feature/s2-auth`.
Cada tarea ≤ medio día. Se adelantó al 17 nov.

## Historias y tareas

### H0 — Fotos más livianas para PC1 (spec 09, adelantada el 17 nov)
- [x] Aprobar spec 09 y decidir el alcance → la app **sí** crea publicaciones (rol `SHELTER`).
- [x] 🔴🟢 `ImageResizeCalculatorTest` (IMG_CA01–03, CA06) y `JpegQualityStrategyTest` (IMG_CA05).
- [x] 🔴🟢 `RemotePublicationRepositoryTest` (IMG_CA08, CA09) y `PublicationMapperTest` con MockWebServer.
- [x] `AndroidImageCompressor` + `ImageModule`; `AndroidImageCompressorTest` en emulador (IMG_CA01, 03, 04, 07, 08).
- [x] Enlazar `PublicationRepository` → `RemotePublicationRepository` cuando exista el `NetworkModule` (hecho en H1).
- [x] Redactar spec 10: pantalla de creación de publicación (albergue), con el estado "Preparando fotos…". → Aprobada el 17 nov (diseño con previews de Compose; se implementa en S3).
- [ ] IMG_CA10: medir en celular el peso de la petición y el nuevo tiempo del backend; anotarlo en la spec 09.
- [ ] Enviar a Stefany la pregunta 9 del contrato (subida en paralelo, transformación en Cloudinary, límite de 2 MB).

### H1 — Red base
- [x] `NetworkModule` (Hilt): OkHttp con logging solo en debug, Retrofit + kotlinx.serialization (`ignoreUnknownKeys`), timeouts.
- [x] `BASE_URL` por defecto en debug → `http://10.0.2.2:8081/` (puerto del backend desde `eb0e697`).
- [x] Enlazar `PublicationRepository` → `RemotePublicationRepository` (pendiente de H0).

- [x] Permiso `ACCESS_LOCAL_NETWORK` solo en debug (Android 17 bloquea a las apps el acceso a 10.0.2.2 sin él); se pide al abrir la app.

### H2 — Feed real (spec 01, F1)
- [x] 🔴🟢 DTOs y mappers: publicación + mascota → `FeedPost` (ADOPTION), reporte → `FeedPost` (REPORT); fechas sin zona del backend.
- [x] 🔴🟢 `RemoteFeedRepositoryTest` (MockWebServer): `ADOPTION` = `/api/publications/type` + `/api/pets/{id}` en paralelo; `LOST`/`FOUND` = `/api/reports/type`; `ALL` = ambos ordenados por fecha; una sola página (`hasMore = false`); "me gusta" en memoria (F2 PENDIENTE).
- [x] Binding de Hilt a `RemoteFeedRepository`.

### H3 — Perfil de mascota real (spec 02, P1)
- [x] 🔴🟢 `PetMapperTest`: `PetResponseDto` → `Pet` (foto principal primero, luego `displayOrder`).
- [x] 🔴🟢 `RemotePetRepositoryTest`: P1 real; similares con `/api/pets/status?petStatus=AVAILABLE` (misma especie, sin la actual); compatibilidad y favorito siguen en Fake.
- [x] Binding de Hilt a `RemotePetRepository`; prueba manual con el backend local. → Probado el 17 nov en emulador API 37: el Feed muestra los reportes reales (la base local no tiene mascotas ni publicaciones).

### H4 — Autenticación (spec 00 v2, **requiere aprobación**)
- [x] Aprobar spec 00 v2 (registro en 2 pasos, rol desde el JWT, diseño con previews de Compose).
- [x] 🔴🟢 `CredentialsValidator`, `JwtRoleParser`, `SessionRepository` (DataStore).
- [x] 🔴🟢 `AuthInterceptor` + manejo global de 401 (AUTH_CA05, CA06).
- [x] 🔴🟢 `RemoteAuthRepository` (A1, A2) con MockWebServer.
- [x] 🔴🟢 `LoginViewModel` + `LoginScreen` (previews de los estados).
- [x] 🔴🟢 `RegisterViewModel` + `RegisterScreen` en 2 pasos (previews).
- [x] 🔴🟢 `StartViewModel` + ruta inicial; cerrar sesión (AUTH_CA07, botón provisional en Perfil).

### Cierre
- [x] `./gradlew testDebugUnitTest`, `lint` y `assembleDebug` en verde; tests de UI en emulador (21 nov: 179 unitarios, 47 de UI, lint sin errores).
- [x] Prueba manual contra el backend local (Docker + `mvn spring-boot:run`) en emulador API 37: registro de 2 pasos, login, credenciales incorrectas, sesión guardada al reabrir, cerrar sesión y Feed con reportes reales. **Sin probar:** perfil de mascota real (la base no tiene mascotas) y el 401 por token vencido (tarda 15 min; solo cubierto por tests).
- [x] Actualizar `api-contract.md` (estados de A1, A2, U1, F1, P1) y specs 00, 01 y 02.

## Demo del sprint
Registrarse, iniciar sesión, ver el Feed con publicaciones y reportes reales y abrir el perfil de una mascota.
