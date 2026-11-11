# [04] Mensajes: lista de conversaciones (4A) y chat (4B)

| Campo | Valor |
|---|---|
| Estado | Borrador |
| Sprint | S4 |
| Figma | 4A node-id `71:1102` · 4B node-id `71:558` |
| Endpoints | C1, C3, C4 |

## Objetivo
Coordinar la adopción o el rescate con albergues y rescatistas verificados.

## Elementos
**4A — Lista:** cabecera "Mensajes", lista de conversaciones (avatar, nombre, insignia de verificado, mascota relacionada, último mensaje truncado, hora, contador de no leídos), tarjeta "Consejo de Adopción Segura", barra inferior.
**4B — Chat:** cabecera con ← avatar y nombre del albergue, burbujas (propias a la derecha, del albergue a la izquierda) con hora, campo "Escribe un mensaje…" y botón enviar.

## Criterios de aceptación
- **MSG_CA01** — La lista se ordena por `lastMessageAt` descendente.
- **MSG_CA02** — Las conversaciones con `unreadCount > 0` muestran el contador y texto en negrita.
- **MSG_CA03** — Al abrir un chat se cargan los mensajes más recientes y la vista se ubica al final.
- **MSG_CA04** — Al enviar, el mensaje aparece de inmediato como "enviando"; si la API responde, queda confirmado; si falla, se marca con opción "Reintentar".
- **MSG_CA05** — El botón enviar está deshabilitado si el texto está vacío o solo tiene espacios.
- **MSG_CA06** — Mientras el chat está abierto, se consultan mensajes nuevos cada 5 s (polling) y se detiene al salir.

## Tests previstos
`ConversationsViewModelTest`, `ChatViewModelTest` (CA03–CA06 con reloj de test de coroutines).

## Fuera de alcance
Notificaciones push, envío de imágenes, WebSockets.

## Diferencias con Figma y backend (revisión 9 nov 2026)
**4A:** cabecera "Mensajes de Adopción" con buscar y filtro; chips **Todos · Sin leer (n) · Albergues · Casos**; cada conversación muestra etiquetas (Mascota: X, estado del caso: "En revisión", "Avistamiento", "Donación Comunitaria"); la no leída tiene borde izquierdo de color y punto en el avatar.
**4B:** cabecera con chip "Caso: Canela", estado "En línea" y botón llamar; tarjeta fija de la solicitud ("Solicitud: Canela", "96% Match IA", botón "Ficha"); separador de día ("Hoy"); mensajes con doble check; mensaje con tarjeta de ubicación; **respuestas rápidas** sugeridas; botón adjuntar (+).
- Propuesta de MVP: tarjeta de solicitud + respuestas rápidas + chips de filtro. Fuera del MVP: llamar, adjuntar, "En línea", tarjeta de ubicación. **Pendiente de tu aprobación.**
