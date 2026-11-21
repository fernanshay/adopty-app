# [04] Mensajes: lista de conversaciones (4A) y chat (4B)

| Campo | Valor |
|---|---|
| Estado | v2 — implementada el 21 nov 2026 **solo con datos falsos** (el backend no tiene mensajería); pendiente de aprobar el diseño (capturas en `docs/specs/capturas/04-mensajes/`) |
| Sprint | S4 (H2) |
| Figma | 4A node-id `71:1102` · 4B node-id `71:558` |
| Endpoints | C1, C3, C4 — `PENDIENTE` en el backend |

## Objetivo
Coordinar la adopción con el albergue después de contactarlo desde el perfil de la mascota.

## Elementos (MVP)
**4A — Lista (pestaña Mensajes):** cabecera "Mensajes", chips **Todos · Sin leer (n)**, conversaciones (avatar con inicial, nombre del albergue con insignia de verificado, "Mascota: X", último mensaje truncado, hora, contador de no leídos) y la tarjeta "Consejo de adopción segura".
**4B — Chat:** cabecera con ← y el nombre del albergue, tarjeta fija "Solicitud: {mascota}" con botón "Ficha", burbujas (propias a la derecha, del albergue a la izquierda) con hora, **respuestas rápidas**, campo "Escribe un mensaje…" y botón enviar.

## Criterios de aceptación
- **MSG_CA01** — La lista se ordena por último mensaje, del más reciente al más antiguo.
- **MSG_CA02** — Las conversaciones con no leídos muestran el contador y el texto en negrita. El chip "Sin leer (n)" filtra solo esas.
- **MSG_CA03** — Al abrir un chat se cargan los mensajes, la vista queda al final y la conversación pasa a leída.
- **MSG_CA04** — Al enviar, el mensaje aparece de inmediato como "Enviando…"; si la API responde queda confirmado; si falla se marca con "Reintentar".
- **MSG_CA05** — Enviar está deshabilitado si el texto está vacío o solo tiene espacios.
- **MSG_CA06** — Mientras el chat está a la vista se consultan mensajes nuevos cada 5 s; el sondeo se detiene al salir de la pantalla o enviar la app al fondo.
- **MSG_CA07** — La lista cubre los estados Cargando / Éxito / Vacío ("Aún no tienes conversaciones") / Error con "Reintentar".
- **MSG_CA08** — "Ficha" de la tarjeta abre el perfil de la mascota de la conversación.
- **MSG_CA09** — La hora de cada conversación se muestra como `HH:mm` si es de hoy, "Ayer" si fue ayer y `d MMM` si es más antigua.

## Tests previstos
`ConversationsViewModelTest`, `ChatViewModelTest` (reloj de test de coroutines para CA06), `FakeConversationRepositoryTest`, `MessageTimeTest`, Compose UI de ambas pantallas y capturas en `docs/specs/capturas/04-mensajes/`.

## Fuera de alcance
Notificaciones push, adjuntos, llamar, "En línea", tarjeta de ubicación, filtros "Albergues"/"Casos", WebSockets, el punto de no leídos en la barra inferior (se conecta cuando haya backend) y mensajes con rescatistas (hoy solo albergues).

## Decisiones (propuestas el 9 nov, aprobadas con "Q16" el 21 nov)
- MVP: tarjeta de solicitud, respuestas rápidas y chips de filtro; lo demás queda fuera.
- `FakeConversationRepository` (en memoria, con 3 conversaciones de ejemplo) simula la respuesta del albergue unos segundos después de cada mensaje, para poder ver el sondeo funcionando. Todo se pierde al cerrar la app.
- Pregunta pendiente para Stefany: ¿habrá mensajería en el MVP o se recorta? Si habrá, el contrato C1–C4 y el modelo `{id, title, verified, petId, petName, lastMessage, lastMessageAt, unreadCount}` está propuesto en `docs/api-contract.md`.
