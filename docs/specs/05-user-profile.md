# [05] Perfil de usuario y compatibilidad IA

| Campo | Valor |
|---|---|
| Estado | Borrador |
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
