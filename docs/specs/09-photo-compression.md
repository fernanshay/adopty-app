# [09] Compresión de fotos antes de subirlas

| Campo | Valor |
|---|---|
| Estado | Hecha (aprobada el 17 nov 2026; falta solo la medición manual IMG_CA10) |
| Sprint | S2 (componente compartido; lo usan la creación de publicación y Reportar, spec 06) |
| Figma | — (sin pantalla propia; solo el texto de progreso "Preparando fotos…") |
| Endpoints | PC1 y R2 (ver `api-contract.md`) |

## Objetivo
Reducir el tiempo de creación de una publicación (hoy **2,46 s** medidos en el backend) enviando fotos
más livianas. Una foto de cámara de celular pesa 3–8 MB; redimensionada y recomprimida pesa 150–400 KB.

## Por qué tarda hoy (revisión del backend, commit `53f39f5`, rama `chore/entorno-local-errores-postman`)
`POST /api/publications/creation` (`PublicationCreationServiceImpl`) recibe todas las fotos en una sola
petición multipart y, **dentro de la misma petición y transacción**, las sube **una por una** a Cloudinary
(`file.getBytes()` → `cloudinary.uploader().upload(...)`). El tiempo total ≈ subida celular→backend
+ Σ (subida backend→Cloudinary de cada foto). Ambos términos son proporcionales al peso de las fotos,
así que comprimir en el celular ataca las dos partes. El backend solo rechaza archivos de más de 10 MB
(11 MB por petición), por lo que hoy acepta fotos originales sin reducir.

## Historia de usuario
Como **persona que publica una mascota o un reporte** quiero **que mis fotos se suban rápido** para
**no esperar ni gastar datos móviles de más**.

## Comportamiento
1. El usuario elige fotos con el Photo Picker (`PickVisualMedia`); se obtienen `Uri`.
2. Antes de armar el multipart, cada `Uri` pasa por `ImageCompressor.compress(uri)` (en `core/image`).
3. El compresor:
   - Lee solo las dimensiones primero y decodifica con submuestreo (`inSampleSize`) para no cargar
     la foto completa en memoria.
   - Corrige la orientación EXIF (las fotos de cámara suelen venir "rotadas" en metadatos).
   - Redimensiona para que el **lado mayor sea como máximo 1080 px**, manteniendo la proporción.
   - Codifica en **JPEG calidad 80**. Si el resultado supera **500 KB**, baja la calidad en pasos de 10
     hasta un mínimo de 60.
   - El archivo resultante no conserva metadatos EXIF (incluida la ubicación GPS de la foto).
4. El repositorio envía los bytes comprimidos como `image/jpeg` con nombre `foto_<n>.jpg`.
5. Mientras se comprime, la UI muestra "Preparando fotos…"; luego el progreso normal de envío.

## Estados de UI (en la pantalla que sube fotos)
- Cargando: "Preparando fotos…" → "Publicando…" (botón deshabilitado).
- Éxito: el que defina la pantalla (publicación creada / reporte publicado).
- Vacío: no aplica.
- Error: "No se pudo leer una de las fotos. Elige otra." (la foto no se envía; los demás datos se conservan).

## Datos necesarios
- `CompressedImage(bytes: ByteArray, width: Int, height: Int, mimeType = "image/jpeg")`.
- Constantes en `core/image/ImageCompressionConfig`: `maxDimensionPx = 1080`, `initialQuality = 80`,
  `minQuality = 60`, `qualityStep = 10`, `targetMaxBytes = 500 * 1024`.

## Criterios de aceptación
- **IMG_CA01** — Dada una foto de 4000×3000, cuando se comprime, entonces el resultado mide 1080×810.
- **IMG_CA02** — Dada una foto vertical de 3000×4000, cuando se comprime, entonces mide 810×1080.
- **IMG_CA03** — Dada una foto de 800×600, cuando se comprime, entonces no se agranda (sigue 800×600).
- **IMG_CA04** — Dada una foto con EXIF "rotar 90°", cuando se comprime, entonces el resultado queda
  en la orientación correcta (ancho y alto intercambiados) y sin metadatos EXIF.
- **IMG_CA05** — El resultado se codifica en JPEG con calidad 80; si pesa más de 500 KB se reintenta con
  70 y luego 60; nunca se baja de 60 (si aun así pesa más, se envía la de calidad 60).
- **IMG_CA06** — El factor de submuestreo al decodificar es la mayor potencia de 2 que mantiene el lado
  mayor ≥ 1080 px (para no cargar 12 MP en memoria).
- **IMG_CA07** — La compresión corre fuera del hilo principal (dispatcher inyectado).
- **IMG_CA08** — Si la `Uri` no se puede decodificar, se devuelve un error tipado y no se llama al backend.
- **IMG_CA09** — Al crear una publicación (PC1), el multipart lleva la parte `data` (JSON) y una parte
  `photos` por foto, cada una `image/jpeg` y con los bytes comprimidos (no los originales).
- **IMG_CA10** — Con 3 fotos de cámara típicas (≈4 MB c/u), la petición total pesa menos de 1,5 MB
  (antes ≈12 MB). Se verifica a mano en celular y se anota el nuevo tiempo del backend en este archivo.

## Tests previstos
| ID | Test | Capa |
|---|---|---|
| IMG_CA01–03 | `ImageResizeCalculatorTest` (`IMG_CA01_reduceHorizontalA1080`, …) | Unitario (JVM, lógica pura) |
| IMG_CA05 | `JpegQualityStrategyTest` con codificador falso que devuelve tamaños por calidad | Unitario (JVM) |
| IMG_CA06 | `ImageResizeCalculatorTest.IMG_CA06_calculaInSampleSize` | Unitario (JVM) |
| IMG_CA07, CA08 | `AndroidImageCompressorTest` | Instrumentado (emulador) |
| IMG_CA04 | `AndroidImageCompressorTest` con imagen de prueba con EXIF en `androidTest/assets` | Instrumentado |
| IMG_CA09 | `RemotePublicationRepositoryTest` (MockWebServer: revisa partes y content-type) | Integración |
| IMG_CA10 | Prueba manual en celular | Manual |

## Diseño técnico
```
core/image/
├── ImageCompressor.kt            // interface: suspend fun compress(uri: Uri): ApiResult/Result<CompressedImage>
├── ImageCompressionConfig.kt     // constantes
├── ImageResizeCalculator.kt      // lógica pura: tamaño destino e inSampleSize (sin Android)
├── JpegQualityStrategy.kt        // lógica pura: bucle de calidad 80→70→60 con un "encoder" inyectable
└── AndroidImageCompressor.kt     // BitmapFactory + ExifInterface + Bitmap.compress; binding con Hilt
```
- Se usa `BitmapFactory` + `androidx.exifinterface` (y no `ImageDecoder`) porque `minSdk = 26` y
  `ImageDecoder` es API 28+. **Requiere agregar la dependencia `androidx.exifinterface:exifinterface`**
  al catálogo y a `docs/arquitectura.md` (tabla de librerías).
- Las clases puras (`ImageResizeCalculator`, `JpegQualityStrategy`) se prueban en JVM sin Robolectric.

## Implementación (17 nov 2026)
| Pieza | Archivo | Tests |
|---|---|---|
| Lógica de tamaños | `core/image/ImageResizeCalculator.kt` | `ImageResizeCalculatorTest` (7) |
| Calidad JPEG | `core/image/JpegQualityStrategy.kt` | `JpegQualityStrategyTest` (4) |
| Compresor Android | `core/image/AndroidImageCompressor.kt` (+ `ImageModule` de Hilt) | `AndroidImageCompressorTest` (6, emulador API 37) |
| PC1 | `data/remote/PublicationApi.kt`, `data/repository/RemotePublicationRepository.kt`, `data/mapper/PublicationMapper.kt` | `RemotePublicationRepositoryTest` (3), `PublicationMapperTest` (2) |

- Nuevo error `ApiError.InvalidImage` → texto `photo_error_unreadable`.
- `RemotePublicationRepository` aún **no está enlazado en Hilt**: falta el `NetworkModule` (Retrofit +
  token) que llega con el login de S2.
- IMG_CA10 (medición en celular) queda pendiente hasta que exista la pantalla de creación (spec 10).

## Fuera de alcance
- Cambios en el backend. Se le sugieren a Stefany aparte (ver "Preguntas abiertas").
- Pantalla de creación de publicación (rol `SHELTER`): se decidió incluirla en la app (17 nov 2026),
  pero va en su propia spec (10). Esta spec solo entrega el compresor y el repositorio de PC1.
- Compresión de video.

## Preguntas abiertas
1. ~~¿La app móvil va a crear publicaciones (rol `SHELTER`)?~~ **Sí** (decisión del 17 nov 2026). La pantalla
   de creación necesita su propia spec (10). El compresor también se usará en Reportar (REP_CA07).
2. ¿1080 px es suficiente para el carrusel del perfil de mascota? (El ancho de un celular típico es
   1080 px; si se quiere zoom, subir a 1440 px y ~700 KB.)
3. Para Stefany (backend), mejoras complementarias que también bajan el tiempo:
   - Subir las fotos a Cloudinary **en paralelo** en vez de en serie.
   - Pasar a Cloudinary una transformación entrante (`width: 1080, crop: limit, quality: auto`) como
     red de seguridad para clientes que no compriman.
   - Bajar `max-file-size` a ~2 MB una vez que el frontend comprima.
