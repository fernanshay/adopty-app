# Flujo de trabajo SDD + TDD con Claude Code

## Idea
- **SDD (Spec-Driven Development):** la especificación es el punto de partida. Claude Code programa lo que dice la spec, no lo que "imagina".
- **TDD (Test-Driven Development):** cada criterio de aceptación se convierte en un test antes de escribir el código.

## Ciclo por funcionalidad

```
1. SPEC     → docs/specs/NN-nombre.md   (tú revisas y apruebas)
2. TAREAS   → checklist en docs/sprints/sprint-XX.md
3. ROJO     → test que falla
4. VERDE    → código mínimo para pasarlo
5. REFACTOR → limpiar sin romper tests
6. UI       → pantalla Compose comparada con el Figma
7. PR       → revisión, merge, marcar tarea como hecha
```

## Prompts sugeridos para Claude Code

**1. Redactar o completar una spec**
> Lee CLAUDE.md y docs/specs/_plantilla.md. Completa docs/specs/01-home-feed.md usando la pantalla de Figma con node-id 70:2. No escribas código todavía.

**2. Planificar el sprint**
> Lee docs/sprints/sprint-01.md y las specs que menciona. Divide cada historia en tareas pequeñas (máx. medio día) y actualiza el checklist.

**3. Implementar con TDD**
> Implementa la tarea "FeedViewModel" del sprint-01 siguiendo TDD: primero escribe los tests de los criterios FEED_CA01 a FEED_CA04 en `FeedViewModelTest`, ejecútalos y muéstrame que fallan. Luego implementa lo mínimo para que pasen.

**4. Construir la pantalla**
> Construye FeedScreen en Compose a partir del Figma (node 70:2) usando solo componentes de core/ui y colores de ui/theme. Agrega @Preview con estados cargando, vacío, error y con datos.

**5. Conectar con el backend**
> El endpoint GET /api/pets ya existe en el backend. Crea el DTO según docs/api-contract.md, el mapper con su test, el RemoteFeedRepository con un test de MockWebServer, y cambia el binding de Hilt de Fake a Remote.

**6. Cerrar la tarea**
> Ejecuta ./gradlew testDebugUnitTest y assembleDebug. Si todo pasa, marca la tarea en el sprint y propón el mensaje de commit.

## Definición de "Hecho" (DoD)
- [ ] La spec existe y sus criterios de aceptación están cubiertos por tests.
- [ ] Tests unitarios pasan (`./gradlew testDebugUnitTest`).
- [ ] La pantalla tiene previews de los 4 estados (cargando, éxito, vacío, error).
- [ ] Se parece al Figma (revisión visual en emulador).
- [ ] Sin URLs, colores ni textos fijos en el código.
- [ ] PR revisado y fusionado a `main`.

## Coordinación con el backend
1. El contrato de API vive en `docs/api-contract.md` (este repo) y se valida contra el Swagger del backend.
2. Si un endpoint no existe, el frontend avanza con el repositorio Fake y se abre un pendiente para Stefany.
3. Cualquier cambio de JSON se acuerda primero en el contrato y después se programa en ambos lados.
