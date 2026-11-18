# Roadmap del frontend — sprints de 1 semana

> Objetivo: alcanzar al backend (≈70%) lo antes posible. Sprints de 1 semana, de lunes a domingo.
> Fechas propuestas desde el lunes 9 de noviembre de 2026; ajustar a la fecha de entrega del curso.
> Al iniciar cada sprint se crea su `sprint-XX.md` detallado (SDD: primero el plan, luego el código).

| Sprint | Fechas | Meta del sprint | Specs | Depende del backend |
|---|---|---|---|---|
| **S0** | 9–15 nov | Migrar plantilla a Compose; proyecto base listo: dependencias, tema visual, navegación con barra inferior, tests configurados, contrato de API validado con Stefany | — | Revisar endpoints existentes |
| **S1** | 16–22 nov | Feed y Perfil de mascota **con datos falsos**, completos y testeados | 01, 02 | No |
| **S2** | 23–29 nov | Login/registro y conexión real: Feed (publicaciones + mascotas + reportes) y Perfil consumiendo la API. **Nuevo (17 nov):** compresor de fotos compartido (`core/image`) para bajar los 2,46 s de PC1 | 00, 01, 02, 09 | A1, A2, U1, F1, P1, PC1 (lo demás sigue en Fake) |
| **S3** | 30 nov–6 dic | Reportar (asistente + formulario con IA), Mapa y **Publicar mascota** (albergue, agregado el 17 nov) | 06, 03, 10 | R1, R2, M1, PC1 |
| **S4** | 7–13 dic | Solicitud de adopción, contacto con albergue y mensajería | 07, 08, 04 | AD1, C1–C4 |
| **S5** | 14–20 dic | Perfil de usuario y test de adopción; pulido, pruebas en celular real y APK final | 05 | U1, U2, T1, T2 |

## Por qué este orden
1. **S0–S1 no dependen del backend**: avanzas aunque falten endpoints, y aprendes Compose con las pantallas más importantes.
2. **S2 conecta lo ya construido**: cambiar repositorio Fake → Remote es poco trabajo si la arquitectura está bien.
3. **S3–S5** siguen el orden de valor: reportar y mapa son el diferencial del proyecto; mensajería y perfil cierran el flujo de adopción.

## Ajustes tras revisar el backend (9 nov 2026)
- La plantilla Android era de Views/XML: S0 incluye la migración a Compose.
- El backend cubre ≈30 % del contrato borrador (ver `api-contract.md`). S3–S5 conectan solo lo que exista; el resto queda en Fake hasta que Stefany responda las preguntas del contrato.

## Riesgos
| Riesgo | Mitigación |
|---|---|
| Endpoints distintos a lo esperado | Validar `api-contract.md` con Stefany en S0; cambios solo vía contrato. |
| Curva de aprendizaje de Compose | Empezar con el Feed (componentes básicos) y reutilizar `core/ui`. |
| No hay diseño de Login | Diseñarlo con el estilo del prototipo (spec 00) en S2. |
| Google Maps requiere API key y facturación | Pedir la key en S0; plan B: osmdroid (OpenStreetMap). |
| IA de imágenes no lista | La app permite completar el reporte a mano (REP_CA03). |
| AGP 9.5 con Kotlin integrado: compatibilidad de Hilt/KSP | Probar al inicio de S0; si falla, proponer alternativa antes de cambiar. |
| Token de 15 min sin refresh | Manejo de 401 (AUTH_CA06); pedir token más largo o refresh. |
| Feed sin id ni datos de mascota en el backend | Cargar `/api/pets/{id}` en paralelo; pedir cambios a Stefany. |
