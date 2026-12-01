# [13] Reporte guiado con asistente (HU-08 y HU-10)

| Campo | Valor |
|---|---|
| Estado | Aprobada (recomendaciones aprobadas el 30 nov) |
| Sprint | S5 |
| Endpoints | los de Reportar (spec 06); el asistente no llama a la API |

## Objetivo
Armar un reporte respondiendo con botones, sin IA.

## Decisiones
- El botón central abre el asistente; "Prefiero llenar el formulario" va a Reportar. Un albergue sigue yendo a Publicar.
- Preguntas: tipo, salud, collar, hora, urgencia, ubicación (referencia y coordenadas) y foto.
- La foto solo se adjunta: no hay análisis automático.
- "Visualizar reporte" abre Reportar precargado; ahí se edita y se publica (spec 06).
- Las coordenadas son opcionales en el asistente; Reportar las exige antes de publicar.

## Criterios de aceptación
- **ASIS_CA01** — Cada respuesta rápida avanza a la siguiente pregunta.
- **ASIS_CA02** — La ubicación pide una referencia y muestra el estado de las coordenadas.
- **ASIS_CA03** — Sin al menos una foto no se termina.
- **ASIS_CA04** — "Visualizar reporte" precarga tipo, título, descripción, ubicación, coordenadas y fotos.
- **ASIS_CA05** — Se puede empezar de nuevo.

## Fuera de alcance
Análisis de la foto con IA, texto libre en las preguntas, guardar la conversación.
