# [06] Reportar animal: asistente (6A) y formulario (6B)

| Campo | Valor |
|---|---|
| Estado | Borrador |
| Sprint | S3 |
| Figma | 6A node-id `71:1285` · 6B node-id `71:1459` |
| Endpoints | R1, R2 |

## Objetivo
Que cualquier persona pueda reportar un animal encontrado, perdido o herido en menos de un minuto, ayudada por IA que identifica al animal desde la foto.

## Flujo
Botón central "Reportar" → elección de modo:
- **6A Asistente conversacional (Adopty Assistant):** el asistente pregunta paso a paso con respuestas rápidas:
  1. "¿El animal está herido o sano?" → opciones.
  2. "Sube o toma una foto" → selector de foto → se envía a R1 → mensaje "✨ Análisis de IA completado: Perro mestizo, tamaño mediano, pelaje marrón con blanco, condición saludable".
  3. Ubicación (actual o elegida en mapa) → resumen → "Publicar reporte".
- **6B Formulario (Crear reporte):** foto, resultado de la IA en campos editables (especie, tamaño, colores), "Última ubicación vista", descripción, "Nivel de urgencia", botón publicar.

> Nota técnica: el "asistente" del MVP es un flujo guiado programado en la app (una máquina de estados), no un chat con un modelo de lenguaje. Ambos modos generan el mismo `ReportDraft` y usan los mismos endpoints.

## Criterios de aceptación
- **REP_CA01** — No se puede publicar sin foto, ubicación y condición.
- **REP_CA02** — Al elegir la foto, se llama a R1 y los campos detectados se prellenan; el usuario puede corregirlos.
- **REP_CA03** — Si R1 falla, el usuario puede seguir y llenar los campos a mano.
- **REP_CA04** — Si la condición es "herido", la urgencia se propone como ALTA.
- **REP_CA05** — Al publicar, se muestra progreso; con 201 se navega al Feed y se muestra "Reporte publicado"; con error, se conservan los datos y se puede reintentar.
- **REP_CA06** — En 6A, cada respuesta del usuario avanza al siguiente paso del asistente; el botón atrás vuelve al paso anterior sin perder datos.
- **REP_CA07** — La imagen se comprime (máx. ~1080 px, JPEG 80%) antes de subirla.

## Tests previstos
`ReportDraftValidatorTest`, `ReportAssistantStateMachineTest` (CA06), `CreateReportViewModelTest`, `RemoteReportRepositoryTest` (multipart con MockWebServer).

## Preguntas abiertas
- ¿Qué servicio de IA usa el backend para analizar la imagen? ¿Ya existe R1?

## Diferencias con Figma y backend (revisión 9 nov 2026)
**6A:** cabecera "Asistente Adopty" con conmutador **"Ver Ficha"** (pasa a 6B) y avatar; tarjeta "Adopty Assistant • Asistente de Rescate IA"; chip "Reporte en curso • hora"; mensajes con doble check; al final, tarjeta **"Rasgos Extraídos por IA"** (confianza %, especie, tamaño, color, condición) y botón **"Completar y Publicar Reporte"** que lleva a 6B con los datos; campo de texto con botón de foto.
**6B:** cabecera "Crear Reporte • Ficha asistida por IA" con conmutador **"Ver Chat"**; foto con insignia "Foto analizada por IA"; sección "AI Analysis" con filas editables: especie, tamaño, color, condición y **collar**; "Última ubicación vista" con mini mapa, dirección y "Usar mi ubicación actual"; **"Notas adicionales" (opcional)**; urgencia **Bajo (Seguro) · Medio (Monitoreo) · Urgente (En peligro)**; botón "Publicar Reporte" y nota "Se notificará a los rescatistas cercanos".
- REP_CA04 se ajusta: si la condición es "herido", la urgencia se propone como **Urgente**.
- Backend real: `POST /api/reports` es JSON `{title, description, location, type LOST|FOUND}` y las fotos se suben después a `/api/reports/{id}/photos`. No hay R1 (IA).
