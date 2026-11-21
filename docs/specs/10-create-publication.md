# [10] Publicar mascota en adopción (albergue)

| Campo | Valor |
|---|---|
| Estado | Hecha y adaptada al backend actual (21 nov 2026). Falta solo publicar de punta a punta con fotos reales y medir el tiempo (IMG_CA10) |
| Sprint | S3 (propuesto: necesita el login y el `NetworkModule` de S2) |
| Figma | Sin pantalla propia: **se aprueba con las previews de Compose** (decisión del 17 nov). Entrada: botón central de la barra inferior ("Crear nuevo reporte o publicar mascota", nodo `70:3`). Estilo del formulario: 6B "Crear Reporte" (`71:1459`) |
| Endpoints | PC1 `POST /api/publications/creation` (ver `api-contract.md`) |

## Objetivo
Que un albergue publique una mascota en adopción desde el celular en pocos minutos: llena la ficha,
elige las fotos y la publicación aparece en el Feed. Las fotos se comprimen antes de enviarse (spec 09).

## Historia de usuario
Como **albergue verificado** quiero **publicar una mascota con sus fotos y datos desde la app** para
**que los adoptantes la encuentren en el Feed sin tener que usar otra herramienta**.

## Acceso
- Solo para usuarios con rol `SHELTER`. El rol se lee del claim `role` del token JWT al iniciar sesión
  (el backend lo firma con `security.jwt.role-claim=role`) y se guarda en la sesión junto con el token.
  `GET /api/users/me` todavía no devuelve el rol (pregunta 3 a Stefany).
- Botón central de la barra inferior (decisión del 21 nov: el backend solo deja reportar a `USER` y `ADMIN`):
  - Rol `USER` o `ADMIN`: abre Reportar directamente (spec 06).
  - Rol `SHELTER`: abre **directamente esta pantalla**, sin hoja de opciones. Si Stefany permite que los albergues
    reporten (pregunta 11 del contrato), se vuelve a una hoja con "Reportar animal" y "Publicar mascota".
- Ruta nueva: `publication/new`.

## Elementos de la pantalla
De arriba hacia abajo, en una sola pantalla desplazable (mismo estilo de tarjetas que 6B):
1. **Cabecera:** botón atrás, título "Publicar mascota", subtítulo "Se mostrará en el Feed de adopción".
2. **Fotos** (obligatorio, de 1 a 5):
   - Cuadrícula de miniaturas con botón "Agregar fotos" (Photo Picker, `PickMultipleVisualMedia(maxItems = 5 - fotos actuales)`).
   - Cada miniatura tiene una ✕ para quitarla.
   - La primera foto lleva la insignia **"Principal"** y se envía primero, porque el backend marca la
     primera foto como principal y respeta el orden de subida.
   - Botón "Hacer principal" en las demás (la mueve al primer lugar).
3. **Publicación:**
   - Título (obligatorio, máx. 150), con contador.
   - Detalle de la publicación (obligatorio, máx. 500), con contador.
   - **Ubicación** (obligatoria, texto de máx. 200, por ejemplo el barrio o distrito) y el botón
     **"Usar mi ubicación actual"** que obtiene la latitud y la longitud (PUB_CA12).
4. **Datos de la mascota:**
   - Nombre (obligatorio, máx. 120).
   - Especie: chips **Perro / Gato** (obligatorio).
   - Sexo: chips **Macho / Hembra** (obligatorio).
   - Raza (obligatorio, máx. 80; sugerencia "Mestizo").
   - Edad en años (obligatorio, entero de 0 a 50; texto de ayuda "0 si tiene menos de un año").
   - Peso en kg (obligatorio, decimal mayor que 0).
   - Descripción de la mascota (obligatorio, máx. 500), con contador.
5. **Salud y convivencia:**
   - Interruptores: Vacunado · Esterilizado · Se lleva bien con niños · Se lleva bien con otras mascotas
     (todos empiezan en "no").
   - Condición de salud (opcional, máx. 200).
6. **Hogar ideal:**
   - Tipo de vivienda ideal: lista desplegable con los 6 valores de `HousingType`
     (Departamento, Casa, Casa con jardín, Granja, Albergue, Otro).
   - Nivel de energía: chips **Bajo / Medio / Alto**.
7. **Barra inferior fija:** botón **"Publicar mascota"** (`PrimaryGradientButton`).

## Estados de UI
- **Edición:** formulario editable; el botón se habilita solo cuando todo lo obligatorio es válido.
- **Enviando:** el formulario se bloquea y el botón muestra un indicador. El texto cambia de
  "Preparando fotos…" (mientras se comprimen) a "Publicando…" (mientras se espera al backend).
- **Éxito:** se vuelve al Feed y se muestra el mensaje "¡{nombre} ya está publicada!" con la acción
  "Ver ficha", que abre `pet/{petId}`.
- **Error:** el formulario conserva todos los datos y fotos. Se muestra el mensaje según el error (ver
  PUB_CA07–CA10) y el botón vuelve a habilitarse para reintentar.
- **Vacío:** no aplica (la pantalla empieza con el formulario vacío).

## Datos necesarios
- Dominio: `NewPublication` + `NewPet` (ya existen, spec 09), más la lista ordenada de `Uri` de las fotos.
- Repositorio: `PublicationRepository.createPublication(publication, photos): ApiResult<Long>` (ya existe,
  devuelve el `petId`). Para desarrollar la UI sin backend se agrega `FakePublicationRepository`.
- Sesión: `SessionRepository.role` (nuevo, se llena en el login a partir del JWT).
- UI: `CreatePublicationUiState` con los campos del formulario, la lista de fotos, los errores por campo,
  el estado de envío (`Idle`, `CompressingPhotos`, `Publishing`) y un evento de una sola vez para el éxito.

## Criterios de aceptación
- **PUB_CA01** — Dado un usuario con rol `SHELTER`, cuando toca el botón central, entonces se abre esta pantalla
  directamente; dado un usuario `USER` o `ADMIN`, entonces se abre Reportar (spec 06).
- **PUB_CA02** — Dado el formulario incompleto o con algún campo inválido, entonces "Publicar mascota"
  está deshabilitado. Cada campo que el usuario ya tocó muestra su mensaje:
  - obligatorio vacío → "Este campo es obligatorio";
  - texto demasiado largo → "Máximo N caracteres";
  - edad fuera de 0–50 o no entera → "Ingresa una edad entre 0 y 50";
  - peso vacío, no numérico o ≤ 0 → "Ingresa un peso mayor que 0".
  Además hacen falta la ubicación en texto (≤200) y las coordenadas (PUB_CA12).
- **PUB_CA12** — (backend `162aa4f`) Dado el formulario, cuando el usuario toca "Usar mi ubicación actual", entonces
  se pide el permiso de ubicación y, si se concede, se obtienen la latitud y la longitud ("Obteniendo ubicación…",
  luego "Ubicación obtenida"). Sin permiso o sin señal se muestra el motivo y no se puede publicar. Al publicar se
  envían `location`, `latitude` y `longitude`. Las coordenadas no se guardan en el borrador (PUB_CA10).
- **PUB_CA13** — (backend `162aa4f`) `POST /api/publications/creation` ya no recibe una parte JSON `data`: se envían
  **campos de formulario planos** (`title`, `detail`, `location`, `latitude`, `longitude`, `pet.name`, `pet.breed`,
  `pet.age`, `pet.weight`, `pet.description`, `pet.vaccinated`, `pet.sterilized`, `pet.goodWithChildren`,
  `pet.goodWithOtherPets`, `pet.healthCondition` si hay, `pet.specie`, `pet.gender`, `pet.idealHousing`,
  `pet.energyLevel`) más una parte `photos` por foto. Los errores `validations` vuelven con esas mismas claves.
- **PUB_CA03** — Dadas las fotos, cuando el usuario agrega, quita o marca otra como principal, entonces la
  lista se actualiza en ese orden; no se pueden tener más de 5 ni publicar sin al menos 1.
- **PUB_CA04** — Dado un formulario válido, cuando el usuario toca "Publicar mascota", entonces se llama
  una sola vez a `createPublication` con los datos limpios (sin espacios al inicio ni al final) y las fotos
  en orden. El estado pasa por "Preparando fotos…" y "Publicando…", y un segundo toque no envía nada.
- **PUB_CA05** — Dada una respuesta 201, entonces se navega al Feed, se muestra "¡{nombre} ya está
  publicada!" con "Ver ficha" (que abre `pet/{petId}`) y el formulario se descarta.
- **PUB_CA06** — Dado un error 400 con `validations` (por ejemplo `{"pet.name": "…"}`), entonces cada
  mensaje se muestra debajo de su campo (`title`, `detail`, `pet.<campo>`) y los que no correspondan a un
  campo se muestran en un mensaje general.
- **PUB_CA07** — Dado un error de red o 5xx, entonces se muestra "No pudimos publicar. Revisa tu conexión
  e inténtalo de nuevo." y se conservan los datos y las fotos.
- **PUB_CA08** — Dado `ApiError.InvalidImage`, entonces se muestra "No se pudo leer una de las fotos.
  Elige otra." y no se pierde ningún dato.
- **PUB_CA09** — Dado un error 403, entonces se muestra "Solo los albergues pueden publicar mascotas."
- **PUB_CA10** — (v2, 21 nov) Dado un formulario con algo escrito o elegido, entonces el borrador se guarda al
  editar, **solo los textos y las elecciones, no las fotos** (las `Uri` del Photo Picker son permisos temporales).
  Al volver a abrir la pantalla con un borrador guardado se ofrece "Recuperar" o "Descartar", con el aviso
  "Vuelve a elegir las fotos". El borrador se borra al publicar, al descartar (PUB_CA11) y al cerrar sesión
  (AUTH_CA07); una sesión vencida (401) lo conserva, así que al volver a ingresar se puede recuperar.
- **PUB_CA11** — Dado un formulario con algún dato o foto, cuando el usuario toca atrás, entonces se pide
  confirmar "¿Descartar publicación?"; con el formulario vacío sale directo.

## Tests previstos
| ID | Test | Capa |
|---|---|---|
| PUB_CA01 | `JwtRoleParserTest` (lee `role` del token) y `CenterButtonDestinationTest` | Unitario |
| PUB_CA02 | `PublicationFormValidatorTest` (un test por regla) | Unitario (lógica pura) |
| PUB_CA12 | `CreatePublicationViewModelTest` con un proveedor de ubicación falso | ViewModel |
| PUB_CA13 | `PublicationMapperTest` (campos planos) y `RemotePublicationRepositoryTest` (partes del multipart) | Datos |
| PUB_CA02–CA04 | `CreatePublicationViewModelTest` con `FakePublicationRepository` | ViewModel |
| PUB_CA05–CA09 | `CreatePublicationViewModelTest` (una respuesta del Fake por caso) | ViewModel |
| PUB_CA06 | `ValidationErrorMapperTest` (`pet.name` → campo Nombre) | Unitario |
| PUB_CA10 | `DraftStoreTest` (DataStore) y los casos de borrador de `CreatePublicationViewModelTest` | Datos y ViewModel |
| PUB_CA03, CA11 | `CreatePublicationScreenTest` (miniaturas, "Principal", diálogo de descarte) | UI (Compose) |

## Implementación (21 nov 2026)
- `feature/publication`: `PublicationForm` y `PublicationFormValidator`, `CreatePublicationViewModel`,
  `CreatePublicationScreen` (con y sin estado). Compartidos con Reportar: `core/image/PhotoList`,
  `core/ui/PhotoPickerSection`, `ChoiceChips`, `FormComponents`, `EnumLabels` y `core/form/FieldError`.
- `PublicationRepository.createPublication` avisa con `onPhotosPrepared` para pasar de "Preparando fotos…"
  a "Publicando…".
- Navegación: `centerButtonRoute(role)` y `CenterButtonViewModel`. Al publicar, el Feed recibe un `FeedNotice`.
- Capturas de todos los estados: `docs/specs/capturas/10-publicacion/`.
- Probado en emulador contra el backend: el botón central lleva a Publicar con una cuenta `SHELTER` y a Reportar
  con una `USER`, y el diálogo de descartar funciona (sin cambios sale directo; con datos pide confirmar).
- **Sin probar:** publicar de punta a punta (sube fotos a Cloudinary del backend) y medir el tiempo (IMG_CA10).
- **Borrador (PUB_CA10, v2):** `core/draft` (`DraftStore`, `DataStoreDraftStore`, `DraftKeeper`). Se guarda al editar, solo
  los textos y las elecciones; al volver a abrir la pantalla `DraftBanner` ofrece "Recuperar" o "Descartar" ("Vuelve a elegir
  las fotos"). Se borra al publicar, al descartar y al cerrar sesión; una sesión vencida (401) lo conserva. Probado en el
  emulador (se conserva al matar la app, se recupera, se descarta y cerrar sesión lo borra). Captura: `08-con-borrador.png`.

## Ubicación y formato del backend actual (`162aa4f`, 21 nov 2026)
- Campo "Ubicación (barrio o distrito)" y botón "Usar mi ubicación actual" (PUB_CA12), con los mismos componentes de
  `core/location` que Reportar. Capturas: `docs/specs/capturas/10-publicacion/09` y `10`.
- `POST /api/publications/creation` se envía como campos planos (PUB_CA13): `PublicationCreationRequestDto.toFormFields()` y
  `@PartMap` en `PublicationApi`.
- Verificado contra el backend real: con el cuerpo viejo (parte JSON `data`) responde 400; con los campos planos pasa la
  validación y falla recién al subir la foto, porque el Cloudinary de la prueba era falso (500). **Sin probar:** publicar con
  éxito de punta a punta (necesita un Cloudinary real). En el emulador, con una cuenta de albergue, se probó obtener la
  ubicación.

## Fuera de alcance
- Editar o cerrar una publicación existente, y ver la lista "Mis publicaciones" del albergue.
- Tamaño de la mascota, distrito y datos del albergue: el backend no los tiene en `PetRequestDTO`.
- Análisis de la foto con IA (como R1 en Reportar).
- Recortar o editar las fotos dentro de la app.

## Decisiones (17 nov 2026)
1. **Rol en la sesión:** se lee del claim `role` del JWT al iniciar sesión; no se espera a `GET /api/users/me`.
2. **Límite de fotos:** máximo 5 en la app (≈2,5 MB comprimidas). Se avisa a Stefany por si quiere el mismo
   límite en el backend.
3. **Borrador (PUB_CA10):** se guarda en DataStore (textos + `Uri` de las fotos con permiso persistente
   `takePersistableUriPermission`). Sigue en pie pedir a Stefany un token más largo (pregunta 2).
4. **Feed tras publicar:** se recarga el Feed (opción más simple; la respuesta no trae id de publicación).
   Si luego se quiere agregar la tarjeta localmente, se cambia en esta spec.
5. **Diseño:** no se diseña en Figma. La pantalla se aprueba con previews de Compose de todos los estados:
   vacío, completo, con errores de validación, "Preparando fotos…", "Publicando…" y error de envío,
   además del botón central según el rol. Deben seguir el estilo de 6B y usar solo `ui/theme`.
