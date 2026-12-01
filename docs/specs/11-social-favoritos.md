# [11] Interacción en publicaciones (HU-15) y favoritos (HU-16)

| Campo | Valor |
|---|---|
| Estado | Aprobada (recomendaciones aprobadas el 30 nov) |
| Sprint | S5 |
| Endpoints | backend `8823d53`: likes, comentarios y favoritos de publicaciones |

## Objetivo
Dar "me gusta", comentar, compartir y guardar publicaciones de adopción.

## Endpoints
- `GET /api/publications/type?publicationType=ADOPTION`: trae `idPublication`, `petId`, `likesCount`, `commentsCount`, `likedByCurrentUser`.
- `POST` / `DELETE /api/publications/{id}/like` (409 si ya existía).
- `GET` / `POST /api/publications/{id}/comments` (`{"content": "..."}`, máx. 1000).
- `POST` / `DELETE /api/favorites/{id}` (409 si ya existía) y `GET /api/favorites/mine`.
- `GET /api/publications/{id}`: publicaciones favoritas que ya se cerraron.

## Decisiones
- El corazón es "me gusta"; el marcador ("Guardar") es favorito.
- Los reportes no son publicaciones en el backend: solo se pueden compartir.
- Compartir envía texto (nombre, descripción y zona) con el menú del sistema; no hay enlace público.
- El Feed identifica la publicación por `petId` (una mascota tiene una sola publicación activa).
- Si falla la carga de likes y favoritos, el Feed se muestra igual, sin esas acciones.

## Criterios de aceptación
- **SOC_CA01** — Las adopciones muestran los likes, comentarios, "te gusta" y "guardado" del backend.
- **SOC_CA02** — Al pulsar el corazón cambia al instante y se envía; si falla, se deshace. Un 409 al marcar no es fallo.
- **SOC_CA03** — Al abrir comentarios se ven Cargando, Éxito, Vacío o Error con reintento.
- **SOC_CA04** — Al enviar un comentario no vacío se agrega a la lista y sube el contador; si falla, se conserva el texto.
- **SOC_CA05** — Compartir abre el menú del sistema con el texto de la publicación.
- **FAV_CA01** — "Guardar" marca o desmarca al instante y se guarda en el backend; si falla, se deshace.
- **FAV_CA02** — La lista de favoritos muestra Cargando, Éxito, Vacío o Error con reintento.
- **FAV_CA03** — Una publicación cerrada sigue en la lista, marcada como no disponible.
- **FAV_CA04** — Se puede quitar un favorito desde la lista; si falla, vuelve a aparecer.
- **FAV_CA05** — El corazón de la ficha refleja y guarda el favorito de la publicación activa de la mascota.
- **FAV_CA06** — Desde Perfil se abre la lista, y cada favorito disponible abre su ficha.

## Fuera de alcance
Borrar comentarios, ver quién dio like, paginación.
