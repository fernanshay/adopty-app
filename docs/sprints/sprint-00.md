# Sprint 0 — Base del proyecto (9–15 nov)

## Meta
Al terminar, la app (ya en Compose) abre, muestra el tema de Adopty y permite navegar entre 5 pantallas vacías con la barra inferior; hay tests pasando y el contrato de API está revisado contra el backend real.

Rama: `feature/s0-base`. Cada tarea ≤ medio día.

## Tareas

### 1. Documentación
- [x] Revisar `api-contract.md` contra el backend (commit `4675fbd`; actualizado con `eb0e697` el 10 nov) y llenar "Diferencias detectadas".
- [x] Anotar en las specs las diferencias con Figma y con el backend.
- [x] Versionar `CLAUDE.md` y `docs/` en el repo.

### 2. Migrar la plantilla a Compose
- [x] Plugin del compilador de Compose, Compose BOM, Material 3, activity-compose, ui-tooling (preview).
- [x] `MainActivity` → `ComponentActivity` + `setContent`; borrar `activity_main.xml`, appcompat, constraintlayout y el tema XML de Material Components (dejar un tema base sin barra).
- [x] Reemplazar los tests de ejemplo en Java por tests en Kotlin. `assembleDebug` en verde.

### 3. Inyección de dependencias
- [x] KSP + Hilt (verificar compatibilidad con AGP 9.5; si falla, proponer alternativa antes de cambiar nada).
- [x] `AdoptyApp` con `@HiltAndroidApp`, `MainActivity` con `@AndroidEntryPoint`.

### 4. Dependencias
- [x] Catálogo: Navigation Compose, hilt-navigation-compose, Retrofit, OkHttp + logging, kotlinx.serialization, Coil, DataStore.
- [x] Tests: MockK, Turbine, kotlinx-coroutines-test, MockWebServer.

### 5. Red y configuración
- [x] `BuildConfig.BASE_URL` por tipo de build (debug → `http://10.0.2.2:8080/`).
- [x] Permiso `INTERNET`; `network_security_config` con cleartext solo en debug.

### 6. Tema visual
- [x] Extraer colores, tipografía y radios de los nodos de Figma (no hay variables definidas).
- [x] `ui/theme`: `Color.kt`, `Type.kt`, `Theme.kt`, `Dimens.kt`.

### 7–8. Componentes base (`core/ui`), con previews
- [x] `AdoptyTopBar`, `StatusChip`, `FilterChipRow`, `PrimaryGradientButton`.
- [x] `LoadingState`, `EmptyState`, `ErrorState`.

### 9. Navegación
- [x] 🔴🟢 NAV_CA01: test de la lógica de pestañas (pestaña activa según ruta).
- [x] Rutas `feed`, `map`, `report`, `messages`, `profile`, `pet/{petId}`; `BottomNavBar` con botón central "Reportar"; pantallas placeholder.

### 10. Tests e infraestructura de red
- [x] `MainDispatcherRule` para tests de ViewModel.
- [x] 🔴🟢 `ApiError`: parsear el error real `{timestamp, status, error, message, validations?}` (test con MockWebServer).

### 11. Cierre
- [x] `./gradlew testDebugUnitTest` y `./gradlew assembleDebug` en verde. Verificado también en emulador (API 37): navegación por las 5 pestañas.
- [ ] Revisión del sprint antes de empezar S1.

### Coordinación con backend (en paralelo)
- [ ] Enviar a Stefany las preguntas de `api-contract.md` → "Preguntas para Stefany".
- [ ] Confirmar que la copia local del backend está al día y cómo levantarlo (README: Docker + `mvn spring-boot:run`, puerto 8081 desde `eb0e697`).
- [ ] Pedir Swagger (springdoc-openapi) si es posible.

## Demo del sprint
Video corto: abrir la app, navegar por las 5 pestañas, mostrar los tests pasando.
