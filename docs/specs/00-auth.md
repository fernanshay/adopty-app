# [00] Autenticación (login y registro)

| Campo | Valor |
|---|---|
| Estado | Hecha (21 nov 2026); el 401 por token vencido solo está probado con tests, no tras 15 min reales |
| Sprint | S2 |
| Figma | No existe. Se aprueba con previews de Compose (mismo criterio que la spec 10), con el estilo del prototipo: tarjetas blancas, botón degradado naranja (`PrimaryGradientButton`), solo colores de `ui/theme`. |
| Endpoints | A1 `POST /api/users`, A2 `POST /api/auth/login`, U1 `GET /api/users/me` |

## Objetivo
Permitir crear una cuenta e iniciar sesión para obtener el token que exigen los endpoints protegidos
(solicitar adopción, publicar, reportar, perfil).

## Historia de usuario
Como **persona que quiere adoptar o ayudar** quiero **crear mi cuenta e iniciar sesión** para **solicitar
adopciones, reportar animales y, si soy albergue, publicar mascotas**.

## Backend real (revisión del 17 nov 2026, copia local `53f39f5`)
- **A2 Login** `POST /api/auth/login` `{email, password}` → 200 `{tokenType, accessToken, expiresIn}`.
  El JWT dura **15 min** (`PT15M`), no hay refresh y trae el rol en el claim **`role`** (`USER`, `SHELTER`, `ADMIN`).
- **A1 Registro** `POST /api/users` (público) → 201, **sin token** y siempre con rol `USER`:
  `firstName` (≤100), `lastName` (≤100), `email` (válido, ≤150), `phone` (opcional, `^[+]?\d{7,20}$`),
  `password` (8–32), `hoursAwayPerDay` (0–24), `hasChildren`, `hasOtherPets`, `housingType`, `activityLevel`.
  No pide distrito.
- **U1** `GET /api/users/me` → datos del perfil (sin id, rol ni distrito).
- El Feed y el perfil de mascota son públicos; no necesitan token.

## Elementos de la pantalla
- **Splash:** logo sobre fondo del tema. Decide a dónde ir (AUTH_CA08).
- **Login:** logo y lema; correo; contraseña con mostrar/ocultar; botón "Ingresar"; enlace "¿No tienes
  cuenta? Crear cuenta".
- **Registro, paso 1 de 2 "Tu cuenta":** nombre, apellido, correo, teléfono (opcional), contraseña,
  confirmar contraseña; botón "Continuar". Indicador "Paso 1 de 2".
- **Registro, paso 2 de 2 "Tu estilo de vida"** (sirve para la compatibilidad): horas fuera de casa al día
  (selector 0–24), "¿Hay niños en casa?" (Sí/No), "¿Tienes otras mascotas?" (Sí/No), tipo de vivienda
  (6 valores de `HousingType`), nivel de actividad (Bajo/Medio/Alto); botón "Crear cuenta".
  "Atrás" vuelve al paso 1 sin perder datos.
- **Cerrar sesión:** botón **provisional** en la pestaña Perfil (correo del usuario + "Cerrar sesión") hasta
  que la spec 05 lo reemplace.

## Estados de UI
- Cargando: botón con indicador y formulario bloqueado.
- Éxito: navegación al Feed, borrando Login/Registro de la pila (no se vuelve con atrás).
- Error: mensaje bajo el botón o bajo cada campo; los datos escritos se conservan.
- Vacío: no aplica.

## Datos necesarios
- `Session(token, role, expiresAt)` y el último correo usado, guardados en DataStore (`core/session`).
  `expiresIn` del backend viene en **segundos**.
- `NewAccount` (paso 1 + paso 2) → `UserRequestDto`.
- `Role { USER, SHELTER, ADMIN }` leído del claim `role` del JWT (sin validar la firma: solo se usa para
  mostrar u ocultar opciones; el backend vuelve a validar en cada petición).

## Criterios de aceptación
- **AUTH_CA01** — "Ingresar" está deshabilitado si el correo no es válido o la contraseña está vacía.
- **AUTH_CA02** — Con credenciales correctas se guarda la sesión (token, rol y vencimiento =
  ahora + `expiresIn`) y se navega al Feed sin poder volver al Login.
- **AUTH_CA03** — Con 401 se muestra "Correo o contraseña incorrectos"; con error de red, el mensaje
  general de conexión.
- **AUTH_CA04** — En el paso 1 del registro: nombre y apellido obligatorios (≤100), correo válido (≤150),
  teléfono vacío o con 7 a 20 dígitos (con `+` opcional), contraseña de 8 a 32 caracteres y ambas contraseñas
  iguales. "Continuar" se habilita solo si todo es válido.
- **AUTH_CA05** — Todas las peticiones con sesión llevan `Authorization: Bearer <token>` (interceptor);
  sin sesión no se agrega la cabecera.
- **AUTH_CA06** — Si un endpoint protegido responde 401, se borra la sesión y se vuelve al Login con el
  mensaje "Tu sesión expiró. Vuelve a ingresar." (Publicar guarda su borrador antes, PUB_CA10.) Un 401 del
  propio login no cuenta: significa credenciales incorrectas (AUTH_CA03). Tras volver a ingresar se va
  **siempre al Feed**, aunque el usuario estuviera en otra pantalla.
- **AUTH_CA07** — "Cerrar sesión" borra la sesión y vuelve al Login.
- **AUTH_CA08** — Al abrir la app: con sesión guardada y no vencida → Feed; si no hay sesión o ya venció →
  se borra y va al Login.
- **AUTH_CA09** — En el paso 2 todos los campos son obligatorios. Al tocar "Crear cuenta" se llama a A1;
  con 201 se inicia sesión automáticamente con el mismo correo y contraseña (A2) y se va al Feed.
- **AUTH_CA10** — Si A1 responde 400 con `validations`, cada mensaje se muestra en su campo y, si el campo es
  del paso 1, se vuelve a ese paso; si el correo ya existe (409 o 400 de correo), se muestra bajo "Correo".
- **AUTH_CA12** — Al iniciar sesión se guarda el correo usado; la próxima vez el Login lo muestra escrito.
  La contraseña nunca se guarda (solo vive en memoria durante el registro, para AUTH_CA09); el autocompletado
  del sistema puede sugerirla.
- **AUTH_CA13** — Si A1 responde 201 pero el login automático falla, se va al Login con "Cuenta creada. Ingresa con
  tu correo y contraseña." y el correo ya escrito; no se vuelve a pedir el registro.
- **AUTH_CA14** *(HU-01, aprobado 24 nov)* — Dado un registro correcto con inicio de sesión automático
  exitoso, entonces se ve la pantalla Principal (Feed) con la barra inferior, y "atrás" no regresa al registro ni al
  Login. La única excepción es AUTH_CA13.
- **AUTH_CA11** — El rol se obtiene del claim `role` del token; si falta o no se reconoce se toma `USER`.

## Tests previstos
| ID | Test | Capa |
|---|---|---|
| AUTH_CA01, CA04 | `CredentialsValidatorTest` (correo, contraseña, teléfono, nombres) | Unitario |
| AUTH_CA11 | `JwtRoleParserTest` | Unitario |
| AUTH_CA02, CA08, CA12 | `SessionRepositoryTest` (DataStore en archivo temporal, reloj inyectado) | Datos |
| AUTH_CA05, CA06 | `AuthInterceptorTest` (MockWebServer) | Datos |
| — | `RemoteAuthRepositoryTest` (MockWebServer: login y registro) | Datos |
| AUTH_CA01–CA03 | `LoginViewModelTest` | ViewModel |
| AUTH_CA04, CA09, CA10 | `RegisterViewModelTest` | ViewModel |
| AUTH_CA08 | `SplashViewModelTest` | ViewModel |
| AUTH_CA07, CA13 | `StartAndAccountViewModelTest`, `RegisterViewModelTest` (evento `AccountCreated`) | ViewModel |
| — | `AuthRoutesTest` (las pantallas de acceso no llevan barra inferior) | Navegación |
| AUTH_CA01, CA03, CA04, CA06, CA09, CA10, CA13 | `AuthScreensTest` (Compose en emulador) | UI |

| AUTH_CA14 | `RegisterNavigationTest` (la pantalla pide la navegación; requiere emulador). El destino en `AdoptyNavHost` se comprobó a mano el 24 nov (queda el Feed; "atrás" sale de la app) | UI |

## Implementación (21 nov 2026)
- `core/session`: `Session`, `JwtRoleParser`, `SessionRepository` (DataStore), `AuthInterceptor`, `SessionEvents`.
- `data`: `AuthApi`, `RemoteAuthRepository`, DTOs y mapper. `feature/auth`: validador, `LoginViewModel`,
  `RegisterViewModel`, `StartViewModel` y sus pantallas. `feature/profile`: `AccountScreen` (provisional, reemplazada el 24 nov por `ProfileScreen`, spec 05).
- Capturas de todos los estados para aprobar el diseño: `docs/specs/capturas/00-auth/` (se regeneran con
  `AuthScreenshotsTest`; ver su comentario).
- Probado en emulador contra el backend real: registro de 2 pasos, login, credenciales incorrectas, reabrir con
  sesión, cerrar sesión (los datos del paso 2 llegan correctos a `GET /api/users/me`).

## Fuera de alcance
- Recuperar contraseña, iniciar sesión con Google y verificar el correo.
- Refresh token (no existe en el backend; ver pregunta 2 a Stefany).
- Registrarse como albergue: el backend siempre crea `USER`; un `ADMIN` cambia el rol.

## Decisiones (21 nov 2026)
1. **Login obligatorio al abrir la app** (AUTH_CA08). No hay Feed sin cuenta. Costo conocido: el token dura 15 min
   sin refresh, así que hay que volver a ingresar seguido hasta que Stefany lo alargue (pregunta 2 del contrato).
2. **Distrito fuera del registro**: el backend no lo guarda (pregunta 3 a Stefany).
3. Registro en 2 pasos con inicio de sesión automático (AUTH_CA09) y rol leído del claim `role` del token (AUTH_CA11).
4. Diseño aprobado con previews de Compose (no hay pantalla en Figma). Antes de abrir el PR se muestran capturas
   del emulador (login, los 2 pasos del registro, errores y carga) para aprobar o pedir ajustes.
5. **Sesión vencida:** al volver a ingresar se va siempre al Feed; los formularios largos se protegen con borrador
   (PUB_CA10 y, en S3, Reportar).
6. **Qué se guarda:** token, rol, vencimiento y último correo; nunca la contraseña.
