# [07] Modal de solicitud de adopción

| Campo | Valor |
|---|---|
| Estado | v2 — implementada el 21 nov 2026 contra el backend `162aa4f`; pendiente de aprobar el diseño (capturas en `docs/specs/capturas/07-solicitud/`) |
| Sprint | S4 |
| Figma | node-id `71:1647` (el asistente de 3 pasos **no** se construye; ver Decisiones) |
| Endpoints | AD1 `POST /api/adoption-requests`, AD2 `GET /api/adoption-requests/mine`, U1 `GET /api/users/me` |

## Objetivo
Que el usuario envíe la solicitud de adopción de una mascota viendo antes qué datos suyos verá el albergue, y que el perfil le recuerde que ya la envió.

## Qué hace el backend (verificado en el código de `master`)
- `POST /api/adoption-requests` recibe **solo** `{idPet}` → 201 `{idAdoptionRequest, adoptionRequestStatus, requestDate, idPet}`. Solo rol `USER`.
- Errores: 409 "Ya existe una solicitud de adopción para esta mascota y publicación"; 404 si la mascota no tiene publicación activa; 403 si el rol no es `USER`.
- `GET /api/adoption-requests/mine` → lista de las solicitudes del usuario (mismo formato).
- `GET /api/users/me` → `{firstName, lastName, email, phone, hoursAwayPerDay, hasChildren, hasOtherPets, housingType, activityLevel, registrationDate}`.
- El backend **no guarda** respuestas de vivienda, mallas ni compromiso: por eso la app no las pregunta.

## Elementos
- Encabezado con la foto y el nombre de la mascota.
- **Resumen del usuario**, de solo lectura, tomado de `GET /api/users/me`: vivienda, horas fuera de casa por día, otras mascotas, niños en casa y nivel de actividad. Línea "Se compartirá con el albergue".
- **Contacto**: nombre completo y teléfono.
- Botones "Cancelar" y "Enviar solicitud" (con progreso mientras se envía).
- En el perfil, el botón "Solicitar adopción" pasa a **"En revisión"** (deshabilitado) si ya existe una solicitud para esa mascota.

## Criterios de aceptación
- **ADP_CA01** — Al abrir el modal se pide `GET /api/users/me` y se muestran el resumen y el contacto; mientras carga se ve un indicador.
- **ADP_CA02** — Si el perfil no carga, se muestra un aviso discreto con "Reintentar", pero **se puede enviar igual** (el backend solo necesita `idPet`).
- **ADP_CA03** — "Enviar solicitud" manda `{idPet}`. Con 201 el modal se cierra y el perfil muestra "Solicitud enviada. El albergue te contactará".
- **ADP_CA04** — Mientras se envía, el botón muestra progreso y no permite doble envío.
- **ADP_CA05** — 409: se muestra "Ya enviaste una solicitud para esta mascota" y el perfil pasa a "En revisión".
- **ADP_CA06** — 404: "Esta mascota ya no está disponible". 403: "Tu cuenta no puede solicitar adopciones." Sin conexión u otro error: mensaje con opción de reintentar; el modal sigue abierto.
- **ADP_CA07** — Al abrir el perfil se pide `GET /api/adoption-requests/mine`; si hay una solicitud con el `idPet` de la mascota, el botón se deshabilita y refleja su estado: `PENDING` → "En revisión" (HU-11; antes "Solicitud enviada", cambio aprobado el 24 nov), `APPROVED` → "Solicitud aprobada", `REJECTED` → "Solicitud no aprobada". Si esa consulta falla (por ejemplo 403 de un albergue), se ignora y el botón queda normal.
- **ADP_CA08** — El backend no permite otra solicitud para la misma mascota aunque la anterior se haya rechazado (verificado: el duplicado se comprueba por usuario y publicación, sin mirar el estado). Por eso un rechazo también deja el botón deshabilitado.

## Tests previstos
`AdoptionMapperTest`, `RemoteAdoptionRepositoryTest` y `RemoteUserRepositoryTest` (MockWebServer: 201, 409, 404, 403, `mine`, `users/me`), `AdoptionRequestViewModelTest` (CA01–CA08), `AdoptionRequestSheetTest` (Compose UI) y capturas en `docs/specs/capturas/07-solicitud/`.

## Decisiones (aprobadas el 21 nov, Q14)
- No se construye el asistente de 3 pasos del Figma: el backend no guarda esas respuestas y preguntarlas sin usarlas engaña al usuario. Si Stefany las agrega al backend, se retoman.
- El resumen sale del perfil del usuario (`users/me`), que ya se llena en el registro.
- Pendiente (de Stefany): si debería poder volver a solicitar tras un rechazo; hoy el backend no lo permite.

## Bug del backend que afecta a esta pantalla (verificado el 21 nov, `162aa4f`)
`AdoptionRequestMapperImpl.toEntity` hace `adoptionRequest.setUser(publication.getUser())`: la solicitud se guarda a nombre del **dueño de la publicación (el albergue)** y no de quien la envía. Comprobado con una base limpia y dos usuarios:
- El primer usuario recibe 201, pero la fila queda con `user_id` = el albergue.
- `GET /api/adoption-requests/mine` siempre devuelve `[]` para el usuario → ADP_CA07 no puede funcionar: al volver al perfil el botón vuelve a "Solicitar adopción".
- Un **segundo usuario distinto** recibe 409 "Ya existe una solicitud…" sin haber pedido nunca esa mascota (la restricción única es por albergue + publicación). En la práctica **solo se puede enviar una solicitud por publicación**.
- Arreglo probable en el backend: `@Mapping(target = "user", source = "user")` en `toEntity`.

Lo que hace la app mientras no se corrija: el flujo de envío funciona (201 → aviso y botón "En revisión"); un 409 se muestra como "Ya enviaste una solicitud para esta mascota", aunque quien lo recibe pueda ser otro usuario. ADP_CA07 y ADP_CA08 están implementados y probados con servidor simulado, pero **no se pueden ver en el backend real** hasta que se arregle.
