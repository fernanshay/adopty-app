# [03] Mapa comunitario interactivo

| Campo | Valor |
|---|---|
| Estado | Borrador (completar elementos con Figma antes del sprint) |
| Sprint | S3 |
| Figma | node-id `71:243` |
| Endpoints | M1, P1 |

## Objetivo
Ver en un mapa las mascotas en adopción, los reportes de animales y los albergues cercanos.

## Elementos
- Misma cabecera y chips que el Feed, con el chip "En mapa" activo.
- Mapa (OpenStreetMap con MapLibre) con marcadores diferenciados por tipo: adopción, perdido/avistado, albergue.
- Al tocar un marcador: tarjeta inferior con foto, nombre, raza • peso y botón para ver el detalle.
- Botón "Mi ubicación".

## Criterios de aceptación
- **MAP_CA01** — Si el usuario concede el permiso de ubicación, el mapa se centra en su posición; si lo niega, se centra en Lima (-12.0464, -77.0428).
- **MAP_CA02** — Al mover el mapa, se piden los marcadores del área visible (con un retardo de ~500 ms para no saturar la API).
- **MAP_CA03** — Los chips filtran los marcadores por tipo.
- **MAP_CA04** — Tocar un marcador muestra su tarjeta; tocar la tarjeta navega al perfil de mascota o al reporte.

## Tests previstos
`MapViewModelTest` (CA01–CA03 con ubicación falsa), mapper de marcadores.

## Requisitos técnicos
- Sin API key. El proveedor de teselas (los datos del dibujo del mapa) se elige al actualizar esta spec: debe permitir el uso desde una app y la atribución "© OpenStreetMap contributors" debe verse sobre el mapa.
- Permiso `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` solicitado en tiempo de ejecución.

## Decisiones (24 nov 2026, HU-12)
- Se usa **OpenStreetMap con MapLibre Native** en lugar de Google Maps, que exige API key con facturación.
- Las coordenadas salen de `GET /api/reports/type?type=LOST|FOUND` (traen `photos`) y de
  `GET /api/publications/type?publicationType=ADOPTION` (traen `petId`; la foto sale de `GET /api/pets/{id}`).
  **M1 no existe ni se necesita**: los marcadores se arman y filtran en la app. Esto ajusta MAP_CA02.
- No hay albergues con coordenadas: sus marcadores quedan fuera.

## Diferencias con Figma y backend (revisión 9 nov 2026)
- Cabecera y chips del Feed con "En mapa" activo; dentro del mapa, tarjeta "Mapa Comunitario • Lima" con contador ("6 rescates").
- Chips internos: **Todos (n) · En adopción · Avistados · Urgentes**. Los marcadores llevan etiqueta ("Canela • 96% Match", "Buddy • Urgente", "Pelusa (Visto)").
- Controles: zoom +/−, mi ubicación y capas.
- Tarjeta inferior: foto con edad, nombre, chip de estado, raza • peso, distrito y **distancia (~850 m)**, botón "Ver Ficha Completa", cómo llegar y compartir.
- Sección **"Alertas en este cuadrante"** con "Ver lista (n)" y tarjetas horizontales.
- Pendiente de decidir: botones de "cómo llegar" y capas en el MVP.
