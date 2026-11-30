# Sprint 05 — Completar las historias de usuario, en paralelo

Backlog: `docs/historias-de-usuario.md`. Contrato: `docs/api-contract.md`.

## Qué confirmó Stefany (24 nov 2026)
- Los endpoints de **mensajería** están en desarrollo (todavía no en `master`, que sigue en `162aa4f`).
- Los **bugs de solicitudes de adopción** los corrige **después** de terminar la HU-13.
- **Sí** habrá notificaciones, favoritos, "me gusta" y comentarios.
- **Análisis de fotos con IA:** en evaluación; no se construye contra el backend hasta que haya decisión.

## Decisiones del equipo (24 nov)
- Aprobar y rechazar solicitudes **va en esta app** (pantalla para el albergue).
- El mapa usa **OpenStreetMap con MapLibre Native** (sin API key) con las coordenadas de reportes y publicaciones.

## Estado por historia
| HU | Estado | Ola | Bloqueo |
|---|---|---|---|
| 01 Registro | Falta ir a la pantalla Principal tras registrarse | 1 · A | — |
| 02 Login | Hecha | — | — |
| 03 Perfil de adoptante | Falta | 1 · A | — |
| 04 Publicaciones | Hecha (fotos reales sin probar) | — | Cloudinary real |
| 05 Ficha | Falta la ubicación aproximada con backend real | 1 · A | — |
| 06 Compatibilidad | Hecha (sin probar con la IA real) | — | Clave de Groq |
| 07 Similares | Hecha | — | — |
| 08 Chatbot de reporte | Falta | 2 | La parte de IA depende de la HU-09 |
| 09 IA en fotos | Falta | 3 | En evaluación |
| 10 Revisar y publicar | Parcial (sin precarga) | 2 | — |
| 11 Solicitud | Parcial: falta "En revisión", aprobar/rechazar y aviso | 1 · A (etiqueta), 3 (resto) | Bug del backend (contrato, pregunta 12) |
| 12 Mapa | Hecha (fotos reales y celular físico sin probar) | 1 · B | — |
| 13 Mensajes | Hecha con datos falsos | 3 | Endpoints en desarrollo |
| 14 Notificaciones | Falta | 3 | Endpoints |
| 15 Interacción | Parcial | 2 (compartir), 3 | Endpoints |
| 16 Favoritos | Parcial | 3 | Endpoints |

## Preparación (hecha)
- [x] Historias de usuario en `docs/historias-de-usuario.md`.
- [x] Una carpeta, una ruta y un archivo de textos por funcionalidad nueva, para que las sesiones paralelas no editen lo mismo.
- [x] `.worktreeinclude`: copia `local.properties` a cada worktree nuevo.

## Ola 1 — dos sesiones en paralelo

### Sesión A · perfil
- [x] HU-03: ver y editar el perfil de adoptante (`GET`/`PUT /api/users/me`); al guardar, la compatibilidad se vuelve a pedir (spec 05).
- [x] HU-01: tras registrarse, entrar y ver la pantalla Principal (actualizar spec 00, AUTH_CA13).
- [x] HU-05: ubicación aproximada en la ficha, tomada de la publicación.
- [x] HU-11: la solicitud pendiente se muestra como "En revisión" (spec 07).

Hecho el 24 nov en `feature/s5-perfil`, y probado en emulador contra el backend `162aa4f` (compatibilidad con un sustituto local de Groq). La prueba destapó que las pestañas se acumulaban; corregido en `fix/s5-pestanas-y-teclado`.

**Archivos propios:** `feature/profile/`, `feature/auth/`, `feature/petprofile/`, `feature/adoption/`, `strings_profile.xml`, `strings.xml`.

### Sesión B · mapa
- [x] HU-12 (spec 03): mapa centrado en el usuario (Lima si niega el permiso), marcadores de reportes `LOST`/`FOUND` abiertos y de publicaciones en adopción, chips y vista previa con foto.
  Datos: `GET /api/reports/type?type=` y `GET /api/publications/type?publicationType=ADOPTION` (M1 no existe; se filtra en la app).

Hecho el 25 nov en `feature/s5-mapa`, y probado en emulador contra la copia local del backend `master`, con ubicación simulada y mascota sin fotos.

**Archivos propios:** `feature/map/`, `core/location/`, `strings_map.xml`, `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`.

## Ola 2 (cuando la ola 1 esté fusionada)
- [ ] HU-08 y HU-10: asistente guiado (`feature/assistant/`) que precarga el formulario de Reportar. Sin IA.
- [ ] HU-15: compartir una publicación con el menú del sistema.

## Ola 3 (según vaya publicando Stefany)
- [x] HU-13: repositorio remoto de mensajes (spec 11; sin probar en celular).
- [x] HU-14: notificaciones (`feature/notifications/`) (spec 11; sin probar en celular).
- [ ] HU-16: lista de favoritos (`feature/favorites/`).
- [ ] HU-15: "me gusta" y comentarios.
- [ ] HU-11: aprobar y rechazar (`feature/requests/`), tras la corrección del bug.
- [ ] HU-09: según lo que decidan.

## Reglas del trabajo en paralelo
1. **Máximo 2 sesiones** compilando a la vez (15 GB de RAM).
2. **Un solo emulador y un solo backend en el puerto 8080.** Solo una sesión usa el emulador; la otra corre `testDebugUnitTest`, `lint` y `assembleDebug`, y deja las pruebas de UI para cuando el emulador quede libre.
3. Cada sesión edita **sus archivos**. Textos nuevos en el `strings_<funcionalidad>.xml` propio; Hilt en un módulo propio (por ejemplo `MapModule.kt`), no en `RepositoryModule` ni `NetworkModule`.
4. `AdoptyNavHost` y `AdoptyRoutes` ya tienen las rutas: si hace falta otro parámetro, cambiar solo el bloque de la propia ruta.
5. `docs/api-contract.md` y este archivo: editar solo las filas propias.
6. Fusionar los PR **de uno en uno**; después, en las otras sesiones: "fusiona origin/main".

## Cómo abrir las sesiones
Después de fusionar este PR:
```bash
cd ~/development/adopty
git switch main && git pull
claude -w s5-perfil     # terminal 1
claude -w s5-mapa       # terminal 2
```

**Encargo para la terminal 1**
```
Lee docs/historias-de-usuario.md y docs/sprints/sprint-05.md. Eres la "Sesión A · perfil".
Parte de origin/main en la rama feature/s5-perfil. Sigue CLAUDE.md (SDD+TDD): actualiza las specs y pide
mi aprobación antes de programar. No uses el emulador hasta que yo te avise. Al terminar abre un PR en borrador.
```

**Encargo para la terminal 2**
```
Lee docs/historias-de-usuario.md y docs/sprints/sprint-05.md. Eres la "Sesión B · mapa".
Parte de origin/main en la rama feature/s5-mapa. Sigue CLAUDE.md (SDD+TDD): actualiza la spec 03 y pide
mi aprobación antes de programar. Puedes usar el emulador. Al terminar abre un PR en borrador.
```
