# Sprint 1 — Feed y Perfil de mascota con datos falsos (16–22 nov)

## Meta
El Feed (spec 01) y el Perfil de mascota (spec 02) se ven como en Figma, funcionan con `FakeRepository` y todos sus criterios de aceptación tienen test.

Ramas: `feature/s1-feed`, `feature/s1-pet-profile`. Cada tarea ≤ medio día.

## Antes de empezar
- [x] Aprobar specs 01 y 02 (ajustes del 10 nov) y decidir el tipo de reporte (`LOST/FOUND` del backend vs. "Avistado" del Figma). → Se usa `LOST/FOUND`.

## Historias y tareas

### H1 — Modelos y datos falsos
- [x] Modelos de dominio: `FeedPost`, `Pet`, `Shelter`, `Compatibility`, `CompatibilityItem` + enums alineados al backend real (`Specie`, `Gender`, `PetStatus`, `ActivityLevel`, `HousingType`, `ReportType`).
- [x] Interfaces `FeedRepository` y `PetRepository`; `FakeFeedRepository` y `FakePetRepository` (Canela, Pelusa, Buddy, Rocky) con retardo simulado y error forzable. Binding de Hilt a Fake.

### H2 — Feed (TDD)
- [x] 🔴 `FeedViewModelTest` FEED_CA01–CA04 → 🟢 `FeedUiState` + `FeedViewModel` (carga inicial, reintentar).
- [x] 🔴🟢 FEED_CA05 (filtros), FEED_CA07 (paginación) y FEED_CA10 (fallo al paginar, criterio agregado el 10 nov).
- [x] 🔴🟢 FEED_CA06 (like optimista con reversión).
- [x] UI `PostCard` variante adopción + preview.
- [x] UI `PostCard` variante reporte + UI test FEED_CA08.
- [x] `FeedScreen` (cabecera, buscador, chips, lista) con previews de los 4 estados; FEED_CA09 navegación al perfil y a `ReportDetailRoute` (provisional).

### H3 — Perfil de mascota (TDD)
- [x] 🔴 `PetProfileViewModelTest` PET_CA01, CA03, CA06 → 🟢 `PetProfileUiState` + `PetProfileViewModel`.
- [x] 🔴🟢 PET_CA02 (compatibilidad en paralelo, caso 409 "Haz el test" → `AdoptionTestRoute` provisional) y PET_CA04 (favorito optimista).
- [x] UI (1/2): carrusel de fotos, cabecera, chips de características, `CompatibilityCard`.
- [x] UI (2/2): descripción, tarjeta del albergue (imagen estática), similares (PET_CA07), barra inferior fija; PET_CA05 abre modales vacíos; previews de los 4 estados.

### Cierre
- [ ] Revisión visual contra Figma (nodes `70:2` y `71:2`).
- [x] `./gradlew testDebugUnitTest` y `assembleDebug` en verde (también `lint` sin errores y 19 tests de UI en emulador).
- [ ] Actualizar estado de specs 01 y 02 a "Hecha (falso)".

## Demo del sprint
Recorrer el feed, filtrar, dar like, abrir a Canela y ver su compatibilidad; mostrar el reporte de tests.
