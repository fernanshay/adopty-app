# Arquitectura del frontend

## Vista general
```
┌──────────────────────── App Android (este repo) ────────────────────────┐
│  UI (Compose)  →  ViewModel (StateFlow)  →  Repository  →  ApiService    │
│                                               │              (Retrofit)  │
│                                               └→ Fake (datos de prueba)  │
└────────────────────────────────────────────────────────┬────────────────┘
                                                         │ HTTP + JSON (+ token JWT)
                                     ┌───────────────────▼──────────────────┐
                                     │ API REST Spring Boot (repo Stefany)  │
                                     │            → MySQL                    │
                                     └──────────────────────────────────────┘
```

## Patrón: MVVM + repositorios
- **Screen (Composable):** dibuja el `UiState` y emite eventos (clics, texto). Sin lógica.
- **ViewModel:** recibe eventos, llama al repositorio, actualiza el `UiState`. Aquí se concentra el TDD.
- **Repository (interfaz):** contrato de datos. Dos implementaciones:
  - `FakeXxxRepository`: datos en memoria, para avanzar sin backend y para tests.
  - `RemoteXxxRepository`: llama a la API con Retrofit y convierte DTO → modelo.
- **ApiService:** interfaz Retrofit que refleja `docs/api-contract.md`.

Con Hilt se elige qué implementación usar. Cambiar de Fake a Remote es cambiar un solo binding.

## Estructura de paquetes
```
app/src/main/java/<paquete>/
├── AdoptyApp.kt                 // @HiltAndroidApp
├── MainActivity.kt
├── core/
│   ├── network/                 // Retrofit, OkHttp, interceptor del token, Result/ApiError
│   ├── session/                 // guardar token (DataStore)
│   └── ui/                      // componentes reutilizables: PetCard, Chip, EstadoError, Cargando…
├── ui/theme/                    // Color.kt, Type.kt, Theme.kt
├── navigation/                  // AdoptyNavHost, rutas, BottomNavBar
├── domain/model/                // Pet, Report, User, Conversation, Message, AdoptionRequest…
├── data/
│   ├── remote/ApiService.kt
│   ├── remote/dto/              // DTOs = forma exacta del JSON
│   ├── mapper/                  // DTO → modelo (con tests)
│   └── repository/              // interfaces + Remote + Fake
└── feature/
    ├── auth/  feed/  petprofile/  map/  messages/
    ├── profile/  report/  adoption/  contact/
        └── (cada una) XxxScreen.kt · XxxViewModel.kt · XxxUiState.kt
```

## Librerías
| Necesidad | Librería |
|---|---|
| UI | Jetpack Compose + Material 3 |
| Navegación | Navigation Compose |
| DI | Hilt (+ hilt-navigation-compose) |
| Red | Retrofit + OkHttp (+ logging-interceptor) |
| JSON | kotlinx.serialization (o Gson) |
| Imágenes | Coil (coil-compose) |
| Sesión | DataStore Preferences |
| Mapa | Maps Compose (Google Maps) — requiere API key, ver sprint 3 |
| Cámara / galería | Photo Picker (`ActivityResultContracts.PickVisualMedia`) |
| Ubicación | Fused Location Provider |
| Tests | JUnit4, MockK, kotlinx-coroutines-test, Turbine, Compose UI Test, MockWebServer |

## Estrategia de pruebas (TDD)
| Capa | Tipo de test | Herramientas | ¿TDD estricto? |
|---|---|---|---|
| Mappers DTO → modelo | Unitario | JUnit | Sí |
| ViewModels | Unitario con repositorio falso | JUnit, coroutines-test, Turbine | Sí |
| Repositorios remotos | Integración con servidor simulado | MockWebServer | Sí |
| Validaciones de formularios | Unitario | JUnit | Sí |
| Pantallas | UI test de los criterios clave | Compose UI Test | Recomendado (1–2 por pantalla) |

## Diseño visual (desde Figma)
Valores aproximados leídos del prototipo; confirmar con las variables de Figma al implementar el tema:
- Primario: naranja terracota (~`#C2541E`), con degradado hacia `#F07A45` en botones principales.
- Fondo: crema claro (~`#FBF5EF`); tarjetas blancas con esquinas redondeadas (~16dp).
- Chips de estado: "En adopción" (verde), "Reporte: Avistado/Perdido" (rojo/naranja suave).
- Barra inferior: Inicio · Mapa · **Reportar** (botón central flotante) · Mensajes · Perfil.
- Ancho base de diseño: 390 px.
