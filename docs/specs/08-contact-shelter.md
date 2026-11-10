# [08] Modal de contacto rápido con albergue

| Campo | Valor |
|---|---|
| Estado | Borrador |
| Sprint | S4 |
| Figma | node-id `71:1767` |
| Endpoints | C2 |

## Objetivo
Iniciar una conversación con el albergue sobre una mascota con un toque.

## Elementos
- Encabezado: foto y nombre de la mascota, "Mestiza (Golden mix) • Miraflores, Lima".
- Mensajes sugeridos (chips seleccionables), generados con el nombre de la mascota:
  - "¡Hola! Me encantó {nombre}. ¿Sigue disponible para adopción?"
  - "¿Es posible coordinar una visita para conocer a {nombre}?"
  - "¿Cómo se comporta {nombre} durante paseos con correa?"
- "O escribe tu propio mensaje:" + campo de texto.
- Botón enviar.

## Criterios de aceptación
- **CON_CA01** — Al tocar un mensaje sugerido, se copia al campo de texto (editable).
- **CON_CA02** — Los mensajes sugeridos incluyen el nombre real de la mascota.
- **CON_CA03** — Al enviar, se llama a C2; con éxito se cierra el modal y se navega al chat (4B) de esa conversación.
- **CON_CA04** — No se puede enviar un mensaje vacío.

## Tests previstos
`ContactShelterViewModelTest` (CA01–CA04).

## Diferencias con Figma y backend (revisión 9 nov 2026)
- Encabezado "Contactar a <albergue> ✓ • Acerca de <mascota> • Albergue verificado"; tarjeta de la mascota con sexo e insignia "96% Match".
- Sección "Preguntas rápidas sugeridas": cada sugerencia tiene su **propio botón ➤**.
- Aviso "El albergue suele responder en menos de 1 hora" y botón **"Iniciar conversación"**.
- **Pregunta abierta (CON_CA01):** ¿tocar el texto copia al campo y ➤ envía directo? Propuesta: texto → copia; ➤ → envía.
- Backend real: no existe C2 (mensajería). Fake.
