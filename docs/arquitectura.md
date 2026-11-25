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
│   ├── image/                   // compresión de fotos antes de subirlas (spec 09)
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
| Mapa | OpenStreetMap con MapLibre Native (sin API key; decidido el 24 nov, ver spec 03) |
| Cámara / galería | Photo Picker (`ActivityResultContracts.PickVisualMedia`) |
| Orientación de fotos | `androidx.exifinterface` (compresión antes de subir, spec 09) |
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
Valores leídos de los nodos del prototipo (Figma no define variables). Fuente de verdad en código: `ui/theme/`.
- Primario: terracota `#AC3509`, con degradado de 135° hacia coral `#FF7043` en botones principales.
- Fondo: marfil `#FAFAF5`; superficies grises `#F4F4EF`; bordes `#DADAD5`; texto `#1A1C19` y secundario `#59413A`.
- Tarjetas blancas con borde suave y esquinas de 24 dp; chips y botones en forma de píldora; etiquetas con esquinas de 6 dp.
- Tipografía: **Quicksand** (títulos, chips, botones) y **Plus Jakarta Sans** (texto), incluidas en `res/font`.
- Solo modo claro (el prototipo no tiene modo oscuro).
- Chips de estado: "En adopción" (verde `#D1FAE5`/`#065F46`), "Reporte: Encontrado/Perdido" (ámbar `#FEF3C7`/`#78350F`; en Figma dice "Avistado", ver spec 01 → Decisiones).
- Barra inferior: Inicio · Mapa · **Reportar** (botón central flotante) · Mensajes · Perfil.
- Ancho base de diseño: 390 px.
