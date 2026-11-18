# CLAUDE.md — Adopty (frontend Android)

Este archivo le explica a Claude Code cómo trabajar en este repositorio. Léelo completo antes de cualquier tarea.

## Qué es Adopty
App Android tipo red social para impulsar la adopción de mascotas en estado de abandono (Lima, Perú).
Este repo es **solo el frontend**. El backend (Java + Spring Boot + MySQL) vive en otro repositorio
(`StefanyConsuelo/AdoptyBackend`) y se consume como API REST.

- Visión y alcance: `docs/vision.md`
- Arquitectura y stack: `docs/arquitectura.md`
- Contrato de API (fuente de verdad del frontend): `docs/api-contract.md`
- Specs de cada funcionalidad: `docs/specs/`
- Plan de trabajo: `docs/sprints/roadmap.md` y `docs/sprints/sprint-XX.md`
- Prototipo: Figma, archivo `n3gO3m6yocFvbuGIuHcln8` (cada spec indica el node-id de su pantalla)

## Forma de trabajo obligatoria: SDD + TDD
Sigue `docs/workflow-sdd-tdd.md`. Resumen:

1. **Nada se programa sin spec.** Si la tarea no tiene un archivo en `docs/specs/` con criterios de aceptación, primero redacta la spec y pide aprobación.
2. **Test primero.** Para ViewModels, repositorios, mappers y casos de uso: escribe el test, verifica que falla, luego implementa lo mínimo para que pase, luego refactoriza.
3. **Un criterio de aceptación = al menos un test.** Nombra los tests con el ID del criterio (ej. `FEED_CA01_muestraListaDeMascotas`).
4. Al terminar una tarea, marca la casilla en el `sprint-XX.md` correspondiente.

## Stack (no cambiar sin actualizar `docs/arquitectura.md`)
- Kotlin, Jetpack Compose, Material 3
- Arquitectura MVVM + capa de datos con repositorios (UI → ViewModel → Repository → ApiService)
- Navegación: Navigation Compose
- Red: Retrofit + OkHttp + kotlinx.serialization (o Gson si ya está configurado)
- Inyección de dependencias: Hilt
- Imágenes: Coil
- Asincronía: Coroutines + StateFlow
- Tests: JUnit4, kotlinx-coroutines-test, MockK, Turbine; UI con Compose UI Test

## Reglas de código
- Paquete por funcionalidad: `feature/feed`, `feature/petprofile`, `feature/report`, etc. (ver `docs/arquitectura.md`).
- Cada pantalla tiene: `XxxScreen.kt` (Composable sin lógica), `XxxViewModel.kt`, `XxxUiState.kt`.
- El estado de UI es una `data class` o `sealed interface` inmutable expuesta como `StateFlow`.
- Los Composables reciben estado y lambdas; nunca llaman a la API ni al repositorio directamente.
- Los DTOs de red (`data/remote/dto`) son distintos de los modelos de dominio (`domain/model`); se convierten con mappers testeados.
- Toda pantalla maneja los estados **Cargando / Éxito / Vacío / Error**.
- Textos visibles en `res/values/strings.xml` (español).
- Colores y tipografía solo desde `ui/theme`, nunca valores sueltos en las pantallas.
- Nada de secretos ni URLs fijas en el código: la URL base va en `BuildConfig.BASE_URL`.

## Backend durante el desarrollo
- Emulador → `http://10.0.2.2:8081/` · Celular físico → `http://<IP-de-la-PC>:8081/` (puerto del backend desde el commit `eb0e697`; se configura con `adopty.baseUrl` en `local.properties`)
- Android 17 (API 37) exige `ACCESS_LOCAL_NETWORK` para conectarse a la red local. Está declarado solo en `src/debug/AndroidManifest.xml` y la app lo pide al abrirse; si se niega, el Feed se queda sin conexión (conceder con `adb shell pm grant com.adopty.app android.permission.ACCESS_LOCAL_NETWORK`).
- Si el endpoint aún no existe en el backend, usa el repositorio falso (`FakeXxxRepository`) y marca el endpoint como `PENDIENTE` en `docs/api-contract.md`.
- Si encuentras diferencias entre `docs/api-contract.md` y el backend real, **no inventes**: anota la diferencia en la sección "Diferencias detectadas" del contrato y avisa.

## Comandos
- Tests unitarios: `./gradlew testDebugUnitTest`
- Tests de UI (requiere emulador): `./gradlew connectedDebugAndroidTest`
- Lint: `./gradlew lint`
- Compilar: `./gradlew assembleDebug`

Antes de dar una tarea por terminada: los tests unitarios pasan y el proyecto compila.

## Git
- Rama por tarea: `feature/<sprint>-<nombre-corto>` (ej. `feature/s1-feed-ui`).
- Commits en español, en imperativo: `Agrega FeedViewModel con estados de carga`.
- No hagas push a `main` directamente; abre Pull Request.
