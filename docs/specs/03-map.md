# [03] Mapa comunitario interactivo

| Campo | Valor |
|---|---|
| Estado | **Aprobada** (24 nov 2026: se aceptaron las recomendaciones P1–P7) |
| Sprint | S5 (ola 1, sesión B) |
| Historia | HU-12 |
| Figma | node-id `71:243` |
| Endpoints | `GET /api/reports/type`, `GET /api/publications/type`, `GET /api/pets/{id}`. M1 no existe ni se usa |

## Objetivo
Ver en un mapa los reportes de animales perdidos o encontrados y las mascotas en adopción de la zona del usuario.

## Elementos
- Mapa a pantalla completa sobre la barra inferior (pestaña "Mapa").
- Tarjeta superior "Mapa Comunitario" con el número de casos visibles.
- Chips: **Todos (n) · En adopción · Perdidos · Encontrados**.
- Un marcador por caso: círculo de color según el tipo (adopción, perdido, encontrado), con borde blanco.
- Punto "Tú estás aquí" cuando se conoce la ubicación.
- Botón "Mi ubicación".
- Tarjeta inferior de vista previa del marcador tocado: foto, nombre o título, tipo, lugar y distancia.
- Atribución de los datos del mapa, siempre visible.

## Datos
| Marcador | Origen | Se descarta si |
|---|---|---|
| Perdido / Encontrado | `GET /api/reports/type?type=LOST` y `?type=FOUND` | `status = CLOSED` o sin coordenadas válidas |
| En adopción | `GET /api/publications/type?publicationType=ADOPTION` | sin coordenadas válidas |

- Coordenadas válidas: ambas presentes, latitud -90..90 y longitud -180..180.
- La vista previa de un reporte usa lo que ya llegó (`title`, `location`, `description`, primera de `photos`).
- La vista previa de una adopción pide `GET /api/pets/{id}` **al tocar el marcador** (nombre, raza, peso, foto principal), no antes.
- El backend no filtra por área ni pagina: se piden todos los casos al entrar a la pestaña y al reintentar. No se vuelve a pedir al mover el mapa.

## Criterios de aceptación
- **MAP_CA01** — Al entrar al mapa se pide el permiso de ubicación. Si se concede y se obtiene la posición, el mapa se centra en ella; si se niega o no se puede obtener, se centra en Lima (-12.0464, -77.0428) y se avisa. Con permiso negado, el aviso lleva a los ajustes de la app.
- **MAP_CA02** — Se muestra un marcador por cada reporte abierto y cada publicación en adopción con coordenadas válidas. Los reportes cerrados y los casos sin coordenadas no aparecen.
- **MAP_CA03** — Los chips filtran los marcadores por tipo sin volver a pedir datos; el contador refleja los marcadores visibles. Cambiar de chip oculta la vista previa si su marcador deja de verse.
- **MAP_CA04** — Tocar un marcador muestra su vista previa con la foto del animal (o un marcador de posición si no tiene). Tocar el mapa fuera de un marcador la cierra.
- **MAP_CA05** — La vista previa de adopción tiene "Ver ficha completa" y abre el perfil de la mascota. La de un reporte muestra su descripción, sin botón de detalle.
- **MAP_CA06** — "Mi ubicación" vuelve a centrar el mapa en la posición actual (pide el permiso si falta).
- **MAP_CA07** — Mientras cargan los casos se ve un indicador sobre el mapa. Si no hay ninguno (o ninguno del chip elegido) se muestra un mensaje de vacío; el mapa sigue disponible.
- **MAP_CA08** — Si fallan todas las peticiones se muestra el error con "Reintentar". Si falla solo una parte, se muestran los casos que sí llegaron y un aviso con "Reintentar".
- **MAP_CA09** — En la vista previa de adopción, si falla la petición de la mascota se muestra el error dentro de la tarjeta con "Reintentar"; una respuesta que llega tarde no reemplaza la vista de otro marcador.
- **MAP_CA10** — Con ubicación conocida, la vista previa indica la distancia en línea recta (`~850 m`, `~2.3 km`); sin ella, no se muestra.
- **MAP_CA11** — La atribución "OpenFreeMap © OpenMapTiles Data from OpenStreetMap" se ve sobre el mapa en todo momento, sin quedar tapada por la vista previa ni por los controles.
- **MAP_CA12** — Si no se puede cargar el dibujo del mapa, se avisa y se puede reintentar. Al volver a la pestaña se intenta de nuevo y el aviso anterior no se conserva. (Aprobado el 25 nov 2026.)

## Al volver a la pestaña
La navegación conserva el estado de cada pestaña (NAV_CA03): se mantienen el chip, la vista previa, la ubicación y la posición de la cámara; el permiso no se vuelve a pedir y los casos se piden otra vez.

## Proveedor de teselas
**OpenFreeMap** (`https://tiles.openfreemap.org/styles/liberty`), teselas vectoriales de datos OpenStreetMap.

Reglas, según sus [términos](https://openfreemap.org/tos/) (revisados el 24 nov 2026):
- Sin API key, registro ni límite de vistas. Servicio gratuito "tal cual": sin garantía de disponibilidad y puede cerrarse sin aviso.
- Quien lo integre en una app debe ser mayor de 18 años (no aplica a quienes usan la app). **Confirmado por el equipo el 24 nov 2026.**
- No recolectar datos de forma automatizada. Las descargas sin conexión tienen límites propios; **esta app no descarga áreas** (queda fuera de alcance). La caché normal de MapLibre no se desactiva.
- **Atribución obligatoria** de OpenStreetMap y OpenMapTiles (MAP_CA11). Mencionar a OpenFreeMap es opcional; se incluye.

Descartado: `tile.openstreetmap.org`. Su [política](https://operations.osmfoundation.org/policies/tiles/) es de mejor esfuerzo, puede bloquear sin aviso, exige `User-Agent` propio y solo sirve imágenes (no un estilo vectorial).

## Requisitos técnicos
- MapLibre Native Android (`org.maplibre.gl:android-sdk` 13.7.1) dentro de `AndroidView`, sin librerías de envoltura para Compose.
- La dirección del estilo va en `BuildConfig.MAP_STYLE_URL` (se puede cambiar con `adopty.mapStyleUrl` en `local.properties`), para cambiar de proveedor sin tocar el código.
- Permisos `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (ya declarados); se reutiliza `core/location`.
- Código en `feature/map/`, incluidos repositorio, mapper y módulo de Hilt (`MapCasesModule`).
- `MapScreen` recibe el mapa como contenido intercambiable, para probar chips, tarjetas y estados sin motor gráfico ni red.
- Colores solo desde `ui/theme`; textos en `strings_map.xml`.

## Tests previstos
- `MapCaseMapperTest`: CA02 (cerrados, coordenadas), foto principal.
- `RemoteMapCasesRepositoryTest` (MockWebServer): CA02, CA08, CA09.
- `MapViewModelTest` con ubicación y repositorio falsos: CA01, CA03–CA10.
- `MapDistanceTest`: cálculo de distancia y formato (CA10).
- `MapScreenTest` (UI): CA03, CA05, CA07, CA08, CA11.
- A mano en el emulador: teselas, marcadores, toques sobre el mapa y permiso (CA01, CA04, CA06, CA11).

## Fuera de alcance
Albergues (no tienen coordenadas), urgencia y "% match" en los marcadores, capas, "cómo llegar", compartir, botones de zoom (se usa el gesto), "Alertas en este cuadrante", buscador, agrupar marcadores (dos casos en el mismo punto se superponen y solo se puede tocar el de arriba) y uso sin conexión.
