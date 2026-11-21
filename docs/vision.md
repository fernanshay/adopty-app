# Visión del producto — Adopty

## Problema
En Lima hay miles de animales en abandono. Los rescatistas y albergues publican casos en redes sociales
generales donde se pierden entre otro contenido, y las adopciones fallan por falta de compatibilidad
entre el adoptante y la mascota (devoluciones).

## Propuesta
Una red social móvil enfocada en adopción responsable:
- Un **feed** de mascotas en adopción y de animales perdidos o avistados.
- **Perfiles de mascota** con un puntaje de **compatibilidad** según el estilo de vida del adoptante.
- **Reportes** de animales encontrados, asistidos por IA (detección de especie, tamaño, color).
- Un **mapa comunitario** con reportes y albergues cercanos.
- **Mensajería** con albergues y rescatistas verificados.
- **Solicitud de adopción** con un formulario que evalúa el hogar.

## Usuarios
| Rol | Qué hace |
|---|---|
| Adoptante | Explora mascotas, guarda favoritas, hace el test de adopción, solicita adopciones, chatea con albergues. |
| Rescatista / ciudadano | Reporta animales encontrados o perdidos. |
| Albergue (verificado) | Publica mascotas desde la app (decisión del 17 nov 2026: mascota + fotos + publicación, spec 09/10), responde mensajes, evalúa solicitudes. *(El resto de su panel de gestión queda fuera del alcance de la app móvil.)* |

## Alcance del MVP (frontend)
Pantallas del prototipo de Figma:

| # | Pantalla | Spec |
|---|---|---|
| 0 | Autenticación (login / registro) — **no está en el prototipo** | `specs/00-auth.md` |
| 1 | Feed principal + navegación inferior | `specs/01-home-feed.md` |
| 2 | Perfil detallado de mascota | `specs/02-pet-profile.md` |
| 3 | Mapa comunitario | `specs/03-map.md` |
| 4A/4B | Lista de conversaciones / chat | `specs/04-messages.md` |
| 5 | Perfil de usuario y compatibilidad IA | `specs/05-user-profile.md` |
| 6B | Reportar animal: formulario (el asistente 6A y la IA quedaron fuera, ver spec) | `specs/06-report.md` |
| 7 | Modal de solicitud de adopción | `specs/07-adoption-request.md` |
| 8 | Modal de contacto con albergue | `specs/08-contact-shelter.md` |
| — | Compresión de fotos antes de subirlas (sin pantalla) | `specs/09-photo-compression.md` |
| 10 | Publicar mascota en adopción (albergue) — **no está en el prototipo** | `specs/10-create-publication.md` |

## Fuera de alcance del frontend
- El cálculo de compatibilidad y el análisis de imágenes con IA: los hace el backend (o un servicio que el backend consume). La app solo muestra el resultado.
- Panel web de administración de albergues.

## Criterio de éxito del proyecto
Un usuario puede registrarse, ver el feed real del backend, abrir una mascota, ver su compatibilidad,
enviar una solicitud de adopción y reportar un animal encontrado con foto y ubicación.
