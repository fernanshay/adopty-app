# [06] Reportar un animal perdido o encontrado

| Campo | Valor |
|---|---|
| Estado | Borrador v2 (21 nov 2026), reescrita según el backend real; **pendiente de aprobación** |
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
  `location` (obligatoria, texto ≤200), `type` (`LOST` | `FOUND`). Devuelve el reporte con su `idReport`.
- `POST /api/reports/{idReport}/photos` (multipart, campo **`file`**, una foto por llamada, 10 MB máx.).
  Solo el dueño del reporte (o un `ADMIN`) puede subirlas.
- **Solo los roles `USER` y `ADMIN`** pueden crear reportes y subir sus fotos; `SHELTER` recibe 403.
- No hay endpoint para borrar un reporte entero (solo `DELETE /api/reports/photos/{id}`) ni límite de fotos.
- Las fotos se suben **después** de crear el reporte: puede quedar creado con algunas fotos que fallaron.

## Elementos de la pantalla
Una sola pantalla desplazable con el estilo de 6B (tarjetas blancas, botón degradado):
1. **Cabecera:** botón atrás, título "Reportar animal".
2. **Tipo** (obligatorio): chips **Perdido / Encontrado**, sin valor por defecto.
3. **Fotos** (obligatorio, de 1 a 5): cuadrícula de miniaturas con "Agregar fotos" (Photo Picker) y una ✕ por foto.
4. **Título** (obligatorio, máx. 150), con contador. Ejemplo: "Perro perdido en Miraflores".
5. **Descripción** (obligatoria, máx. 1000), con contador. Ayuda: "Color, tamaño, collar, estado…".
6. **Última ubicación vista** (obligatoria, texto de máx. 200). Ayuda: "Calle, parque o referencia".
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
- **REP_CA01** — Dado un usuario con rol `USER` (o `ADMIN`), cuando toca el botón central, entonces se abre
  este formulario directamente. (Para `SHELTER`, ver pregunta abierta 1.)
- **REP_CA02** — Dado el formulario incompleto, entonces "Publicar reporte" está deshabilitado. Hace falta: tipo,
  de 1 a 5 fotos, título (≤150), descripción (≤1000) y ubicación (≤200), todos sin contar espacios al inicio
  y al final. Los campos con texto demasiado largo muestran "Máximo N caracteres".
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
- **REP_CA09** — Dado un 401 (token vencido, dura 15 min), entonces el borrador (textos y fotos) se guarda antes
  de volver al Login (AUTH_CA06) y al volver a entrar se ofrece "Recuperar borrador". Si el 401 llega con el
  reporte ya creado, solo se guardan las fotos pendientes y se ofrece reintentarlas. Usa el mismo mecanismo
  de borrador que PUB_CA10.
- **REP_CA10** — Dado un formulario con algún dato o foto, cuando el usuario toca atrás, entonces se pide
  confirmar "¿Descartar reporte?"; con el formulario vacío sale directo.

## Tests previstos
| ID | Test | Capa |
|---|---|---|
| REP_CA02 | `ReportFormValidatorTest` (una regla por test) | Unitario (lógica pura) |
| REP_CA02–CA05, CA07 | `CreateReportViewModelTest` con repositorio y compresor falsos | ViewModel |
| REP_CA06, CA08 | `CreateReportViewModelTest` (éxito total, fallo parcial y reintento solo de las fallidas) | ViewModel |
| REP_CA05, CA07, CA08 | `RemoteReportRepositoryTest` (MockWebServer: JSON, luego multipart `file` por foto, 403 y 400) | Datos |
| — | `ReportMapperTest` (`NewReport` → DTO, enum `LOST`/`FOUND`) | Datos |
| REP_CA09 | `ReportDraftStoreTest` (comparte el mecanismo de `PublicationDraftStoreTest`) | Unitario |
| REP_CA03, CA08, CA10 | `CreateReportScreenTest` (miniaturas, estado de fotos pendientes, diálogo de descarte) | UI (Compose) |

## Fuera de alcance
- **Análisis de la foto con IA (R1)** y los campos que prellenaba (especie, tamaño, color, condición, collar).
- **Asistente conversacional (6A)** y su conmutador "Ver Ficha / Ver Chat".
- Latitud y longitud, "Usar mi ubicación actual" y mini mapa: el backend solo guarda la ubicación como texto.
- Nivel de urgencia y la nota "Se notificará a los rescatistas cercanos": el backend no los tiene.
- Pantalla de detalle del reporte (`ReportDetailRoute` sigue provisional) y "Mis reportes" (R3).
- Editar o borrar un reporte.

## Preguntas abiertas
1. **Cuentas de albergue:** `SHELTER` recibe 403 al reportar. Propuesta: para `SHELTER` el botón central va
   directo a "Publicar mascota" (sin hoja de opciones) y se le pregunta a Stefany si puede permitir que los
   albergues reporten. **Esto cambia PUB_CA01 de la spec 10**, que hoy pide una hoja con las dos opciones.
2. **Máximo de fotos:** se propone 5 (igual que Publicar). El backend no tiene límite.
3. **Reintento tras cerrar la app:** si la app se cierra con fotos pendientes, esas fotos se pierden (el reporte
   queda publicado sin ellas). Solo el borrador por 401 las conserva. ¿Alcanza para el MVP?
