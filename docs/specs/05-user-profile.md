# [05] Perfil de usuario y compatibilidad IA

| Campo | Valor |
|---|---|
| Estado | Borrador. La parte "S5 · Perfil de adoptante (HU-03)" se aprobó e implementó el 24 nov y se probó en emulador contra el backend `162aa4f`; el resto sigue en borrador |
| Sprint | S5 (pestañas Favoritos/Mis reportes se pueden adelantar a S4) |
| Figma | node-id `71:698` |
| Endpoints | U1, U2, P5, R3, T1, T2, AD2 |

## Objetivo
Mostrar al usuario su información, sus mascotas guardadas, sus reportes y su perfil de compatibilidad (test de adopción responsable).

## Elementos
1. "Mi perfil" con botones compartir y ajustes (ajustes incluye "Cerrar sesión").
2. Tarjeta de perfil: foto, nombre, distrito, "Adoptante verificado".
3. Resumen "Perfil de Compatibilidad IA" (vivienda • horas fuera • energía) con "Editar".
4. Pestañas: **Favoritos (n)** · **Mis reportes (n)** · **Test IA**.
5. Favoritos: tarjetas con foto, nombre, raza • edad, "% match contigo", ♥.
6. Bloque "Algoritmo de Compatibilidad Canina y Felina": vivienda actual, horas fuera de casa, nivel de energía deseado, botón "Recalcular coincidencias con mascotas".

## Criterios de aceptación
- **PROF_CA01** — Se muestran los datos de U1 y los contadores de cada pestaña.
- **PROF_CA02** — Quitar ♥ en Favoritos elimina la tarjeta de la lista (con opción deshacer).
- **PROF_CA03** — Si el usuario no hizo el test, la pestaña Test IA muestra "Haz el test" en vez del resumen.
- **PROF_CA04** — El test de adopción muestra las preguntas de T1 una por una, no permite avanzar sin responder y al final envía T2.
- **PROF_CA05** — "Editar" permite cambiar vivienda, horas fuera y energía; al guardar (U2) se actualiza el resumen.
- **PROF_CA06** — "Recalcular coincidencias" vuelve a pedir el perfil y los favoritos con los puntajes actualizados.

## Tests previstos
`ProfileViewModelTest`, `AdoptionTestViewModelTest`, `LifestyleFormValidatorTest`.

## Diferencias con Figma y backend (revisión 9 nov 2026)
- El Figma repite la cabecera del Feed (logo, buscador y chips) encima de "Mi Perfil". **Pregunta abierta:** ¿se mantiene en la app o solo "Mi Perfil"?
- Pestañas: **Favoritos (n) · Mis Reportes (n) · Test IA**. Favoritos muestra "1 mascota activa".
- Backend real: el estilo de vida existe en `GET/PUT /api/users/me` (`housingType`, `hoursAwayPerDay`, `activityLevel`, `hasChildren`, `hasOtherPets`).

## S5 · Perfil de adoptante (HU-03) — aprobada el 24 nov 2026

Es lo único de esta spec que se construye en la sesión de perfil. Reemplaza la `AccountScreen` provisional (spec 00).
Quedan fuera: foto, distrito, "Adoptante verificado", compartir, ajustes, pestañas (Favoritos, Mis reportes, Test IA) y
"Recalcular coincidencias" (PROF_CA01–CA04 y CA06).

### Backend (leído en la copia local `adopty-backend-master`)
- `GET /api/users/me` → `{firstName, lastName, email, phone, hoursAwayPerDay, hasChildren, hasOtherPets, housingType, activityLevel, registrationDate}`.
- `PUT /api/users/me` recibe el perfil completo `{firstName, lastName, phone?, hoursAwayPerDay, hasChildren, hasOtherPets, housingType, activityLevel}` (sin correo ni contraseña) y devuelve el mismo formato que el `GET`.
- No hay campos de preferencias (especie, tamaño, edad).
- La compatibilidad no se guarda: se calcula en cada `GET /api/compatibility/{idPet}`.

### Pantalla (pestaña Perfil)
- **Vista:** nombre, correo, teléfono; tarjeta "Tu estilo de vida" (vivienda, horas fuera, niños, otras mascotas, actividad); botones "Editar perfil" y "Cerrar sesión".
- **Edición (misma pestaña):** nombre, apellido, teléfono y los 5 datos de estilo de vida, con los controles del registro; el correo es de solo lectura; botones "Guardar" y "Cancelar".
- **Estados:** Cargando; Éxito; Error con "Reintentar" ("Cerrar sesión" sigue disponible); Vacío no aplica.

### Criterios de aceptación
- **PROF_CA07** — Al abrir la pestaña se piden y muestran los datos de U1, con estados Cargando y Error (con "Reintentar"). "Cerrar sesión" funciona en cualquier estado (AUTH_CA07).
- **PROF_CA05** — "Editar perfil" abre el formulario precargado; "Cancelar" vuelve a la vista sin guardar. "Guardar" llama a U2 con el perfil completo y, con éxito, la vista muestra los datos nuevos y el aviso "Perfil actualizado".
- **PROF_CA08** — Se valida como en el registro (nombre y apellido obligatorios ≤100; teléfono vacío o de 7 a 20 dígitos; horas 0–24). El teléfono vacío se envía como `null`. Mientras se guarda no hay doble envío.
- **PROF_CA09** — Si U2 falla, el formulario conserva lo escrito: los `validations` del 400 van en su campo; sin conexión u otro error, mensaje con opción de reintentar.
- **PROF_CA10** — Tras guardar un cambio de estilo de vida, la compatibilidad de las fichas se vuelve a pedir, incluidas las que ya estaban abiertas. Si solo cambian nombre o teléfono, no. El resumen del modal de solicitud (spec 07) se vuelve a pedir tras cualquier guardado.
- **PROF_CA11** — Una cuenta `SHELTER` no ve ni edita el estilo de vida (la app reenvía los valores que ya tenía).
- Un dato de vivienda o actividad que la app no reconozca queda sin selección y hay que elegirlo antes de guardar.

### Tests previstos
| ID | Test | Capa |
|---|---|---|
| PROF_CA05, CA07, CA09, CA11 | `ProfileViewModelTest` | ViewModel |
| PROF_CA08 | `ProfileFormValidatorTest` | Unitario |
| PROF_CA05, CA09 | `RemoteUserRepositoryTest` (PUT, 400, sin conexión), `AdoptionMapperTest` | Datos |
| PROF_CA10 | `ProfileViewModelTest`, `PetProfileViewModelTest`, `AdoptionRequestViewModelTest` | ViewModel |
| PROF_CA05, CA07 | `ProfileScreenTest` (requiere emulador) | UI |

