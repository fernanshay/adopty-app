# [12] Mensajes reales (HU-13) y notificaciones (HU-14)

| Campo | Valor |
|---|---|
| Estado | Implementada el 30 nov 2026; solo tests unitarios (sin emulador ni tests de UI) |
| Sprint | S5, ola 3 |
| Completa | Specs 04 (mensajes) y 08 (contacto), que usaban datos falsos |
| Endpoints | `GET /api/conversations/mine`, `POST /api/conversations/{otherUserId}`, `GET`/`POST /api/conversations/{id}/messages`, `PATCH /api/messages/{id}/read`, `GET /api/notifications`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all` |

## Criterios de aceptación
- **MSG_CA10** — El id propio es el claim `sub` del JWT; sin él no se muestran mensajes.
- **MSG_CA11** — La lista muestra el nombre de la otra persona, el último mensaje y cuántos mensajes ajenos están sin leer.
- **MSG_CA12** — Al abrir un chat, los mensajes ajenos sin leer se marcan como leídos; si eso falla, el chat se muestra igual.
- **MSG_CA13** — Enviar usa el backend y el mensaje queda del lado propio.
- **MSG_CA14** — El campo del chat no pasa de 2000 caracteres.
- **CON_CA06** — "Contactar" busca el `userId` de la publicación de la mascota, crea o reutiliza la conversación y envía el mensaje.
- **CON_CA07** — Sin `userId`, o si la publicación es propia (409), se avisa que el contacto no está disponible y no se permite reintentar.
- **NOT_CA01** — La campana del Feed abre la lista de notificaciones, de la más reciente a la más antigua.
- **NOT_CA02** — La lista cubre Cargando / Éxito / Vacío / Error con "Reintentar".
- **NOT_CA03** — Tocar una notificación sin leer la marca como leída; si falla, vuelve a quedar sin leer.
- **NOT_CA04** — "Marcar todas" las marca como leídas; si falla, se restauran.

## Límites
- El backend no relaciona la conversación con una mascota: no se muestran "Mascota: X" ni la tarjeta "Ficha" (MSG_CA08).
- No hay conteo de no leídos por conversación: la lista pide los mensajes de cada una.
- El chat consulta cada 5 s (MSG_CA06); la lista de notificaciones se actualiza al entrar.
- Fuera de alcance: notificaciones push, abrir el chat desde una notificación y los puntos de "sin leer" del Feed y de la barra inferior.
