# [01] Feed principal + navegación inferior

| Campo | Valor |
|---|---|
| Estado | Aprobada (10 nov 2026) |
| Sprint | S1 (con datos falsos) · S2 (con API) |
| Figma | node-id `70:2` |
| Endpoints | F1, F2, P4 (`api-contract.md`) |

## Objetivo
Pantalla de inicio: un feed vertical de publicaciones de mascotas en adopción y reportes de animales perdidos o avistados.

## Historia de usuario
Como **adoptante** quiero **ver un feed de mascotas y reportes cerca de mí** para **encontrar una mascota que adoptar o ayudar a un animal perdido**.

## Elementos de la pantalla
1. **Cabecera fija:** logo Adopty + ubicación ("Lima, Perú ▾"), botón de filtros, campana de notificaciones con indicador.
2. **Buscador:** "Buscar mascotas, reportes o refugios…".
3. **Chips de filtro (scroll horizontal):** Todos · En adopción · Perdidos · Rescatados/encontrados.
4. **Tarjeta de publicación (`PostCard`):**
   - Avatar, nombre, chip de estado ("En adopción" verde / "Reporte: Avistado" rojo), distrito y tiempo ("Hace 2 horas"), menú ⋮.
   - Foto grande con insignia superior: "✨ 96% compatible contigo" (adopción) o "IA: Con collar detectado" (reporte).
   - Insignia inferior sobre la foto: "2 años • Mestiza (…)" o "Avistado cerca al Parque…".
   - Acciones: ♥ contador, 💬 contador, compartir, guardar.
   - Descripción, hashtags, etiquetas (Esterilizada, Vacunas completas…), enlace "Ver ficha" / "Ver reporte".
5. **Barra inferior:** Inicio · Mapa · **Reportar** (botón central circular) · Mensajes (con indicador) · Perfil.

## Estados de UI
- **Cargando:** 2–3 tarjetas esqueleto (shimmer) o indicador circular.
- **Éxito:** lista con scroll infinito (carga la siguiente página al llegar al final).
- **Vacío:** ilustración + "No hay publicaciones con este filtro".
- **Error:** mensaje + botón "Reintentar".

## Datos necesarios
`FeedPost(id, type, author, pet, district, createdAt, description, tags, hashtags, compatibilityScore?, aiBadge?, lastSeenText?, reportType?, likeCount, commentCount, likedByMe, savedByMe)`. Para `ADOPTION`, `id` es el id de la publicación; para `REPORT`, el del reporte (tablas distintas en el backend: la clave única en la lista es `tipo + id`).

## Criterios de aceptación
- **FEED_CA01** — Dado que el repositorio devuelve publicaciones, cuando se abre la pantalla, entonces se muestra la lista en el orden recibido.
- **FEED_CA02** — Dado que el repositorio tarda, cuando se abre la pantalla, entonces el estado es `Cargando` hasta recibir respuesta.
- **FEED_CA03** — Dado que el repositorio devuelve lista vacía, entonces el estado es `Vacío`.
- **FEED_CA04** — Dado que el repositorio falla, entonces el estado es `Error` y al pulsar "Reintentar" se vuelve a pedir el feed.
- **FEED_CA05** — Cuando se selecciona un chip, entonces se pide el feed con el filtro correspondiente y el chip queda marcado: Todos → `ALL`, En adopción → `ADOPTION`, Perdidos → `LOST`, Rescatados → `FOUND`. (El filtro es del repositorio; en S2 `RemoteFeedRepository` lo traduce a `/api/publications/type` o `/api/reports/type`.)
- **FEED_CA06** — Cuando el usuario pulsa ♥ en una publicación no marcada, entonces el corazón se marca y el contador sube en 1 inmediatamente (actualización optimista); si la API falla, se revierte.
- **FEED_CA07** — Cuando se llega al final de la lista y hay más páginas, entonces se pide la página siguiente y se agrega al final.
- **FEED_CA08** — La insignia de compatibilidad solo aparece en publicaciones de tipo `ADOPTION` con `compatibilityScore` no nulo.
- **FEED_CA09** — Al pulsar "Ver ficha", se navega al perfil de mascota con su `petId`. Al pulsar "Ver reporte", se navega a `ReportDetailRoute(reportId)`, que en S1 es una pantalla provisional (el detalle del reporte no tiene spec todavía).
- **FEED_CA10** — Si falla la carga de la página siguiente, entonces se conservan las publicaciones ya cargadas, se muestra "Reintentar" al final de la lista y al volver a llegar al final (o pulsar "Reintentar") se vuelve a pedir esa página. *(Agregado el 10 nov 2026.)*
- **NAV_CA01** — La barra inferior permite ir a Inicio, Mapa, Reportar, Mensajes y Perfil, y marca la pestaña activa.

## Navegación entre pestañas (barra inferior) — corrección del 24 nov 2026
- **NAV_CA01** — Alternar pestañas no apila pantallas: desde cualquier pestaña, un "atrás" vuelve a Inicio y otro sale de la app.
- **NAV_CA02** — Tocar "Inicio" vuelve al Feed que ya estaba abierto, sin crear otro.
- **NAV_CA03** — Al volver a una pestaña se conserva su estado.
- **NAV_CA04** — Al cerrar sesión o vencer, no queda guardado el estado de ninguna pestaña: otra cuenta empieza de cero.
- Tests: `TabNavigationTest` (requiere emulador).

## Tests previstos
| ID | Test | Capa |
|---|---|---|
| FEED_CA01–05, 07, 10 | `FeedViewModelTest` | ViewModel |
| FEED_CA06 | `FeedViewModelTest.FEED_CA06_likeOptimistaSeRevierteSiFalla` | ViewModel |
| FEED_CA08 | `PostCardLogicTest` (regla) y `PostCardTest` (Compose UI) | Mapper / UI |
| FEED_CA09 | `FeedNavigationTest` | Unitario |
| FEED_CA01, 03–05, 10 | `FeedScreenTest` | Compose UI |
| — | `FeedMapperTest` (DTO → FeedPost) | Mapper |
| — | `RemoteFeedRepositoryTest` con MockWebServer | Datos |

## Fuera de alcance
Pantalla de comentarios completa (solo contador en S1), notificaciones, filtros avanzados (botón visible pero sin acción en el MVP), buscador funcional (visible pero sin acción en S1), detalle del reporte (necesita su propia spec).

## Preguntas resueltas (revisión del backend, 9–10 nov 2026)
- ~~¿Publicaciones y reportes en un solo modelo?~~ No: son tablas y endpoints separados (`/api/publications/type`, `/api/reports`). En S2 el repositorio remoto los combina y ordena por fecha.
- ~~¿Likes y comentarios?~~ No existen en el backend. Se mantienen con Fake; FEED_CA06 se prueba contra el Fake.
- Paginación (FEED_CA07): el backend devuelve listas sin paginar. El Fake sí pagina para dejar lista la UI; en S2 el remoto entrega una sola página hasta que Stefany agregue paginación.

## Decisiones
- **Tipo de reporte (10 nov 2026):** se usa el enum del backend `ReportType {LOST, FOUND}`. El "Reporte: Avistado" del Figma se muestra como "Reporte: Encontrado" (Pelusa en el Fake es `FOUND`) y "Reporte: Perdido" para `LOST`. Si Stefany agrega `SIGHTED` (pregunta 8), se suma al enum.

## Conexión real (S2, 17 nov 2026)
Implementada en `RemoteFeedRepository` (`RemoteFeedRepositoryTest`, `FeedMapperTest`):
- **Todos:** `GET /api/publications/type?publicationType=ADOPTION` (solo activas) + `GET /api/pets/{id}` de cada
  una en paralelo + `GET /api/reports`, ordenados por fecha descendente. **En adopción:** solo publicaciones.
  **Perdidos / Rescatados:** `GET /api/reports/type?type=LOST|FOUND`.
- Una sola página (`hasMore = false`); si la mascota de una publicación ya no existe (404), se omite.
- `id` de adopción = id de la mascota (el backend no envía id de publicación; una mascota tiene una sola activa).
- Sin dato en el backend → campo vacío, sin inventar: autor (`null`), distrito (`null`: la cabecera muestra
  solo el tiempo), etiquetas, hashtags, compatibilidad e insignia IA. En reportes: el título hace de nombre,
  la ubicación va en la insignia inferior ("última vez visto") y la especie queda `null`.
- "Me gusta" se guarda en memoria hasta que exista F2; comentarios en 0.

## Diferencias con Figma y backend (revisión 9 nov 2026)
- El 4.º chip es "Rescatados" (cortado por el scroll horizontal).
- En la tarjeta de adopción (Canela) el Figma muestra a la derecha 💬 con contador (capa "Guardar publicación"), y en la de reporte 🔖 guardar. **Decisión (10 nov 2026):** se usa 🔖 Guardar en ambas; el 💬 de adopción se considera un error del prototipo.
- Backend real: no hay feed unificado, likes ni comentarios (ver `api-contract.md`). S1 usa Fake.
