# [06] Reportar un animal perdido o encontrado

| Campo | Valor |
|---|---|
| Estado | Hecha y adaptada al backend actual (21 nov 2026). Falta solo la subida de fotos con éxito contra Cloudinary real y medir el tiempo |
| Sprint | S3 (después de la spec 10) |
| Figma | 6B "Crear Reporte" node-id `71:1459` como referencia de estilo. 6A (asistente) queda fuera de alcance. |
| Endpoints | R2 `POST /api/reports` y `POST /api/reports/{id}/photos` (ver `api-contract.md`). R1 (IA) queda fuera de alcance. |

## Objetivo
Que un adoptante reporte un animal perdido o encontrado en menos de un minuto: elige fotos, escribe qué vio
y dónde, y el reporte aparece en el Feed.

## Historia de usuario
Como **adoptante** quiero **reportar un animal perdido o encontrado con sus fotos** para **que la comunidad
y los albergues puedan ayudarlo**.

## Qué cambió respecto a la v1
La v1 asumía un asistente con IA que prellenaba especie, tamaño, color y urgencia desde la foto. El backend
real no tiene nada de eso (`GeminiService` vacío, ver `api-contract.md` → R1) y solo guarda
`{título, descripción, ubicación en texto, tipo Perdido/Encontrado}` más las fotos. Esta versión construye
exactamente eso y deja el resto como futuro.

## Backend real (revisión 21 nov 2026)
- `POST /api/reports` (JSON): `title` (obligatorio, ≤150), `description` (obligatoria, ≤1000),
  `location` (obligatoria, texto ≤200), **`latitude` y `longitude` (obligatorias, -90..90 y -180..180)** y
  `type` (`LOST` | `FOUND`). Devuelve el reporte con su `idReport` y `status` (`OPEN` | `CLOSED`).
  (Desde el commit `162aa4f` del 18 nov; sin coordenadas responde 400.)
- `POST /api/reports/{idReport}/photos` (multipart, campo **`file`**, una foto por llamada, 10 MB máx.).
  Solo el dueño del reporte puede subirlas.
- **Solo el rol `USER`** puede crear reportes y subir sus fotos; `SHELTER` y `ADMIN` reciben 403.
- No hay endpoint para borrar un reporte entero (solo `DELETE /api/reports/photos/{id}`) ni límite de fotos.
- Las fotos se suben **después** de crear el reporte: puede quedar creado con algunas fotos que fallaron.

## Elementos de la pantalla
Una sola pantalla desplazable con el estilo de 6B (tarjetas blancas, botón degradado):
1. **Cabecera:** botón atrás, título "Reportar animal".
2. **Tipo** (obligatorio): chips **Perdido / Encontrado**, sin valor por defecto.
3. **Fotos** (obligatorio, de 1 a 5): cuadrícula de miniaturas con "Agregar fotos" (Photo Picker) y una ✕ por foto.
4. **Título** (obligatorio, máx. 150), con contador. Ejemplo: "Perro perdido en Miraflores".
5. **Descripción** (obligatoria, máx. 1000), con contador. Ayuda: "Color, tamaño, collar, estado…".
6. **Última ubicación vista:**
   - Texto de referencia (obligatorio, máx. 200). Ayuda: "Calle, parque o referencia".
   - Botón **"Usar mi ubicación actual"** (obligatorio): pide el permiso de ubicación del sistema y obtiene la
     latitud y la longitud. Muestra "Obteniendo ubicación…" y luego "Ubicación obtenida" con las coordenadas.
     Sin el permiso o sin GPS muestra el motivo; no se usan coordenadas inventadas.
7. **Barra inferior fija:** botón **"Publicar reporte"**.

## Estados de UI
- **Edición:** el botón se habilita solo con todo lo obligatorio válido.
- **Enviando:** formulario bloqueado; el texto avanza por "Preparando fotos…" → "Publicando reporte…" →
  "Subiendo foto 2 de 3…".
- **Éxito:** vuelve al Feed con "Reporte publicado".
- **Publicado con fotos pendientes:** el reporte ya existe pero alguna foto falló. Se muestra "Tu reporte se
  publicó, pero no se pudieron subir N fotos" con **"Reintentar fotos"** y **"Ahora no"**.
- **Error al crear:** el formulario conserva todos los datos y las fotos; se puede reintentar.
- **Vacío:** no aplica.

## Datos necesarios
- Dominio: `NewReport(type, title, description, location)` + lista ordenada de `Uri` de las fotos.
- `ReportRepository.createReport(report): ApiResult<Long>` (devuelve `idReport`) y
  `uploadReportPhoto(reportId, photo): ApiResult<Unit>`. Las fotos pasan por `ImageCompressor` (spec 09).
- UI: `CreateReportUiState` con campos, fotos, errores por campo, fase de envío (`Idle`, `CompressingPhotos`,
  `CreatingReport`, `UploadingPhotos(current, total)`) y, si falló alguna, la lista de fotos pendientes.

## Criterios de aceptación
- **REP_CA01** — Dado un usuario con rol `USER`, cuando toca el botón central, entonces se abre este formulario
  directamente. Un usuario `SHELTER` no llega aquí: su botón central va a "Publicar mascota" (spec 10, PUB_CA01).
  Un `ADMIN` también llega, pero el backend le responde 403 y verá "Tu cuenta no puede crear reportes."
  (REP_CA07).
- **REP_CA02** — Dado el formulario incompleto, entonces "Publicar reporte" está deshabilitado. Hace falta: tipo,
  de 1 a 5 fotos, título (≤150), descripción (≤1000), ubicación en texto (≤200) y **las coordenadas obtenidas
  con el botón de ubicación** (REP_CA11), todos los textos sin contar espacios al inicio y al final. Los campos con texto demasiado largo muestran "Máximo N caracteres".
- **REP_CA03** — Dadas las fotos, cuando el usuario agrega o quita, entonces la lista se actualiza en ese orden;
  no se pueden tener más de 5 ni publicar sin al menos 1.
- **REP_CA04** — Dado un formulario válido, cuando toca "Publicar reporte", entonces se comprimen **todas** las
  fotos primero; si alguna no se puede leer, no se crea nada y se muestra "No se pudo leer una de las fotos.
  Elige otra." (ver `ApiError.InvalidImage`).
- **REP_CA05** — Dadas las fotos comprimidas, entonces se llama una sola vez a `POST /api/reports` con los datos
  sin espacios sobrantes, y con el `idReport` devuelto se suben las fotos **una por una, en orden**, cada
  una como JPEG en el campo `file`. Un segundo toque mientras envía no hace nada.
- **REP_CA06** — Dadas todas las fotos subidas, entonces se vuelve al Feed y se muestra "Reporte publicado".
- **REP_CA07** — Dado un error al crear el reporte, entonces no se sube ninguna foto, se conservan los datos y
  las fotos, y se muestra el mensaje según el error: red/5xx "No pudimos publicar. Revisa tu conexión e
  inténtalo de nuevo."; 400 con `validations` debajo de cada campo (`title`, `description`, `location`);
  403 "Tu cuenta no puede crear reportes."
- **REP_CA08** — Dado que el reporte se creó pero fallaron N fotos, entonces se muestra el estado "Publicado con
  fotos pendientes". "Reintentar fotos" vuelve a subir **solo** las que fallaron, al mismo `idReport`, sin crear
  otro reporte. Si todas suben, ocurre REP_CA06. "Ahora no" vuelve al Feed con "Tu reporte se publicó sin
  algunas fotos".
- **REP_CA09** — (v2, 21 nov) Mismo borrador que PUB_CA10: se guardan al editar **solo los textos y el tipo, no las
  fotos**; al volver a abrir la pantalla se ofrece "Recuperar" o "Descartar" ("Vuelve a elegir las fotos"). Se borra
  al publicar, al descartar (REP_CA10) y al cerrar sesión; una sesión vencida (401) lo conserva. Si el reporte ya se
  creó (sus textos ya están publicados), el borrador se borra y las fotos pendientes se pierden si la app se cierra.
- **REP_CA11** — Dado el formulario, cuando el usuario toca "Usar mi ubicación actual", entonces se pide el permiso
  de ubicación y, si se concede, se obtiene la ubicación (estado "Obteniendo ubicación…"). Con éxito se guardan la
  latitud y la longitud y se muestra "Ubicación obtenida"; sin permiso se muestra "Necesitamos el permiso de
  ubicación…" y si no hay señal o el GPS está apagado, "No pudimos obtener tu ubicación…". Sin coordenadas no se puede
  publicar. Al crear el reporte se envían `latitude` y `longitude`. Las coordenadas **no** se guardan en el borrador
  (REP_CA09): hay que volver a obtenerlas.
- **REP_CA10** — Dado un formulario con algún dato o foto, cuando el usuario toca atrás, entonces se pide
  confirmar "¿Descartar reporte?"; con el formulario vacío sale directo.

## Tests previstos
| ID | Test | Capa |
|---|---|---|
| REP_CA02 | `ReportFormValidatorTest` (una regla por test) | Unitario (lógica pura) |
| REP_CA11 | `CreateReportViewModelTest` con un proveedor de ubicación falso; `RemoteReportRepositoryTest` (el JSON lleva `latitude` y `longitude`) | ViewModel y datos |
| REP_CA02–CA05, CA07 | `CreateReportViewModelTest` con repositorio y compresor falsos | ViewModel |
| REP_CA06, CA08 | `CreateReportViewModelTest` (éxito total, fallo parcial y reintento solo de las fallidas) | ViewModel |
| REP_CA05, CA07, CA08 | `RemoteReportRepositoryTest` (MockWebServer: JSON, luego multipart `file` por foto, 403 y 400) | Datos |
| — | `ReportMapperTest` (`NewReport` → DTO, enum `LOST`/`FOUND`) | Datos |
| REP_CA09 | `DraftStoreTest` (DataStore) y los casos de borrador de `CreateReportViewModelTest` | Datos y ViewModel |
| REP_CA03, CA08, CA10 | `CreateReportScreenTest` (miniaturas, estado de fotos pendientes, diálogo de descarte) | UI (Compose) |

## Implementación (21 nov 2026)
- `feature/report`: `ReportForm` y `ReportFormValidator`, `CreateReportViewModel`, `CreateReportScreen` (con y sin estado).
- `data`: `ReportApi`, `RemoteReportRepository` (`createReport` y `uploadPhoto`), DTO y mapper. Las fotos se comprimen en el
  ViewModel (no en el repositorio) para poder reintentar solo las fallidas sin volver a comprimir.
- Comparten con Publicar mascota: `PhotoList`, `PhotoPickerSection`, `rememberPhotoPickerLauncher`, `ChoiceChips`,
  `FormComponents` y `FieldError`.
- El botón central de `USER`/`ADMIN` abre este formulario como pantalla completa **sin barra inferior**
  (`shouldShowBottomBar` oculta la pestaña Reportar). Al terminar, el Feed se recarga con el aviso.
- Capturas de todos los estados: `docs/specs/capturas/06-reporte/`.
- **Probado en emulador contra el backend local** (con una URL de Cloudinary falsa para no subir archivos a una cuenta ajena):
  el flujo completo con el Photo Picker real. El reporte se crea una sola vez, la foto falla, la app ofrece "Reintentar
  fotos" y "Ahora no"; reintentar no crea otro reporte (3 reportes antes y después) y "Ahora no" vuelve al Feed con
  "Tu reporte se publicó sin algunas fotos".
- **Sin probar:** la subida de fotos con éxito contra Cloudinary real (caso REP_CA06 de punta a punta); está cubierto por
  tests con el backend simulado.
- **Borrador (REP_CA09, v2):** el mismo mecanismo que Publicar mascota (`core/draft`): solo textos y tipo, no fotos. Se
  borra también cuando el reporte ya se creó (sus textos ya están publicados). Captura: `07-con-borrador.png`.

## Ubicación con GPS (backend `162aa4f`, 21 nov 2026)
- `core/location`: `LocationProvider` (`AndroidLocationProvider` con `LocationManager`, sin Play Services), el permiso con
  `rememberLocationPermissionRequester` y `LocationSection` (el botón y su estado), compartidos con Publicar mascota.
- Probado en el emulador contra el backend actual con una ubicación simulada (`adb emu geo fix`): sin permiso se muestra el
  motivo con "Abrir ajustes" y se vuelve a pedir al reintentar; con permiso se obtiene "Ubicación obtenida
  (-12.12110, -77.02970)" y el reporte llega al backend con `latitude -12.1211` y `longitude -77.0297`.
- Capturas de los estados nuevos: `docs/specs/capturas/06-reporte/08` a `10`.

## Fuera de alcance
- **Análisis de la foto con IA (R1)** y los campos que prellenaba (especie, tamaño, color, condición, collar).
- **Asistente conversacional (6A)** y su conmutador "Ver Ficha / Ver Chat".
- Mini mapa para elegir o ajustar el punto (necesita una API key de Maps).
- Nivel de urgencia y la nota "Se notificará a los rescatistas cercanos": el backend no los tiene.
- Pantalla de detalle del reporte (`ReportDetailRoute` sigue provisional) y "Mis reportes" (R3).
- Editar o borrar un reporte.

## Decisiones (21 nov 2026)
1. **Cuentas de albergue:** el backend responde 403 a `SHELTER` al reportar. Su botón central va directo a
   "Publicar mascota" (sin hoja de opciones) y se pregunta a Stefany si permitirá que los albergues reporten
   (pregunta 11 del contrato). Si lo permite, se vuelve a abrir la hoja con las dos opciones.
2. **Máximo de fotos:** 5, igual que Publicar.
3. **Fotos pendientes:** si la app se cierra con fotos sin subir, se pierden y el reporte queda publicado sin ellas.
   Solo el borrador por 401 las conserva.
