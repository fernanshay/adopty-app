# [08] Modal de contacto rápido con albergue

| Campo | Valor |
|---|---|
| Estado | v2 — implementada el 21 nov 2026 **solo con datos falsos** (el backend no tiene mensajería); pendiente de aprobar el diseño (capturas en `docs/specs/capturas/08-contacto/`) |
| Sprint | S4 (H2) |
| Figma | node-id `71:1767` |
| Endpoints | C2 — `PENDIENTE` en el backend |

## Objetivo
Iniciar una conversación con el albergue sobre una mascota con un toque.

## Elementos
- Encabezado "Contactar al albergue" con la foto y el nombre de la mascota.
- **Preguntas rápidas** (se arman con el nombre real de la mascota):
  - "¡Hola! Me encantó {nombre}. ¿Sigue disponible para adopción?"
  - "¿Es posible coordinar una visita para conocer a {nombre}?"
  - "¿Cómo se comporta {nombre} durante paseos con correa?"
- "O escribe tu propio mensaje:" y un campo de texto.
- Botón "Iniciar conversación" (con progreso al enviar) y "Cancelar".

## Criterios de aceptación
- **CON_CA01** — Al tocar una pregunta rápida, su texto pasa al campo, donde se puede editar.
- **CON_CA02** — Las preguntas rápidas llevan el nombre de la mascota del perfil.
- **CON_CA03** — Al enviar se crea la conversación (C2); con éxito el modal se cierra y se abre el chat de esa conversación (spec 04).
- **CON_CA04** — No se puede enviar un mensaje vacío o de solo espacios.
- **CON_CA05** — Mientras se envía, el botón muestra progreso y no permite doble envío. Si falla, se muestra el error y se puede reintentar sin perder el texto.

## Tests previstos
`ContactShelterViewModelTest` (CA01, CA03–CA05), `ContactShelterSheetTest` en Compose UI (CA01, CA02), capturas en `docs/specs/capturas/08-contacto/`.

## Decisiones (propuestas el 9 nov, aprobadas con "Q16" el 21 nov)
- **Tocar el texto copia al campo** (no envía directo): es lo que dice CON_CA01. Un solo botón envía.
- Fuera del MVP: el botón ➤ propio de cada sugerencia, el aviso "responde en menos de 1 hora" (no hay datos reales) y la insignia "96% Match".
- Sin mensajería en el backend, `FakeConversationRepository` guarda todo en memoria: se pierde al cerrar la app. C2 tal como lo pide el contrato lleva `shelterId`, que la app **no tiene** con el backend real (la mascota no trae su albergue); la app envía `petId` y el backend debería deducir el albergue desde la publicación. Pregunta para Stefany en el contrato.
