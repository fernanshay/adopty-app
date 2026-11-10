# [01] Feed principal + navegación inferior

| Campo | Valor |
|---|---|
| Estado | Borrador |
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
`FeedPost(id, type, author, pet, district, createdAt, description, tags, hashtags, compatibilityScore?, aiBadge?, lastSeenText?, reportStatus?, likeCount, commentCount, likedByMe, savedByMe)`

## Criterios de aceptación
- **FEED_CA01** — Dado que el repositorio devuelve publicaciones, cuando se abre la pantalla, entonces se muestra la lista en el orden recibido.
- **FEED_CA02** — Dado que el repositorio tarda, cuando se abre la pantalla, entonces el estado es `Cargando` hasta recibir respuesta.
- **FEED_CA03** — Dado que el repositorio devuelve lista vacía, entonces el estado es `Vacío`.
- **FEED_CA04** — Dado que el repositorio falla, entonces el estado es `Error` y al pulsar "Reintentar" se vuelve a pedir el feed.
- **FEED_CA05** — Cuando se selecciona el chip "En adopción", entonces se pide el feed con `filter=ADOPTION` y el chip queda marcado.
- **FEED_CA06** — Cuando el usuario pulsa ♥ en una publicación no marcada, entonces el corazón se marca y el contador sube en 1 inmediatamente (actualización optimista); si la API falla, se revierte.
- **FEED_CA07** — Cuando se llega al final de la lista y hay más páginas, entonces se pide la página siguiente y se agrega al final.
- **FEED_CA08** — La insignia de compatibilidad solo aparece en publicaciones de tipo `ADOPTION` con `compatibilityScore` no nulo.
- **FEED_CA09** — Al pulsar "Ver ficha", se navega al perfil de mascota con su `petId`. Al pulsar "Ver reporte", al detalle del reporte.
- **NAV_CA01** — La barra inferior permite ir a Inicio, Mapa, Reportar, Mensajes y Perfil, y marca la pestaña activa.

## Tests previstos
| ID | Test | Capa |
|---|---|---|
| FEED_CA01–05, 07 | `FeedViewModelTest` | ViewModel |
| FEED_CA06 | `FeedViewModelTest.FEED_CA06_likeOptimistaSeRevierteSiFalla` | ViewModel |
| FEED_CA08 | `PostCardTest` | Compose UI |
| — | `FeedMapperTest` (DTO → FeedPost) | Mapper |
| — | `RemoteFeedRepositoryTest` con MockWebServer | Datos |

## Fuera de alcance
Pantalla de comentarios completa (solo contador en S1), notificaciones, filtros avanzados (botón visible pero sin acción en el MVP).

## Preguntas abiertas
- ¿El backend ya tiene un modelo de "publicación" que una mascotas y reportes, o son tablas separadas? (Define si F1 es un solo endpoint o dos.)
- ¿Hay likes y comentarios en el backend? Si no, quedan para una versión posterior.

## Diferencias con Figma y backend (revisión 9 nov 2026)
- El 4.º chip es "Rescatados" (cortado por el scroll horizontal).
- En la tarjeta de adopción (Canela) la acción de la derecha es 💬 con contador; en la de reporte (Pelusa) es 🔖 guardar. Se respeta el Figma por tipo de tarjeta.
- Backend real: no hay feed unificado, likes ni comentarios (ver `api-contract.md`). S1 usa Fake.
