# [02] Perfil detallado de mascota

| Campo | Valor |
|---|---|
| Estado | Aprobada (10 nov 2026) |
| Sprint | S1 (falso) · S2 (API) |
| Figma | node-id `71:2` |
| Endpoints | P1, P2, P3, P4, S1 |

## Objetivo
Mostrar toda la información de una mascota en adopción y por qué es (o no) compatible con el usuario, con acceso directo a contactar o solicitar la adopción.

## Historia de usuario
Como **adoptante** quiero **ver la ficha completa y mi compatibilidad con la mascota** para **decidir si la adopto**.

## Elementos de la pantalla
1. Barra superior: ← volver, nombre de la mascota, ♥ favorito.
2. Carrusel de fotos con indicador de páginas e insignia "Verificado por Albergue".
3. Nombre, chips de sexo ("♀ Hembra") y estado ("En adopción").
4. Línea de datos: raza • edad • tamaño (peso) • energía. Ubicación y albergue.
5. Chips de características: Esterilizado, Vacunas completas, Apto para departamento, Sociable con niños.
6. **Tarjeta de compatibilidad:** puntaje circular (96%), subtítulo, 4 filas con ícono, título, puntos (30/30) y detalle; nota sobre evaluación responsable.
7. "Conoce a Canela": descripción.
8. Mini mapa con el albergue + tarjeta "Albergue Huellitas de Amor · Ver perfil de rescate".
9. "Mascotas similares": carrusel horizontal + "Ver todas".
10. **Barra inferior fija:** botón "Contactar" (abre modal 08) y "Solicitar adopción" (abre modal 07).

## Estados de UI
- Cargando / Error a pantalla completa para P1.
- La tarjeta de compatibilidad tiene su propio estado: cargando, valor, "Haz el test de adopción" (si 409) o error discreto.
- Mascotas similares: si falla o está vacío, la sección se oculta.

## Criterios de aceptación
- **PET_CA01** — Dado un `petId` válido, cuando se abre la pantalla, entonces se muestran los datos de P1.
- **PET_CA02** — La compatibilidad se carga en paralelo; si responde 409, se muestra la invitación al test con un botón que navega a `AdoptionTestRoute` (pantalla provisional hasta S5, spec 05).
- **PET_CA03** — El puntaje y cada fila de compatibilidad muestran `puntos/máximo` tal como vienen de la API (la app no calcula nada).
- **PET_CA04** — Al pulsar ♥, se agrega o quita de favoritos con actualización optimista.
- **PET_CA05** — "Solicitar adopción" abre el modal 07 y "Contactar" el modal 08, ambos con el `petId`.
- **PET_CA06** — Si `status` es `ADOPTED`, el botón "Solicitar adopción" se deshabilita y se muestra "Ya adoptada". (El backend solo tiene `PetStatus {AVAILABLE, ADOPTED}`; "En proceso" queda fuera hasta que exista.)
- **PET_CA07** — Al pulsar una mascota similar, se abre su perfil.

## Tests previstos
`PetProfileViewModelTest` (CA01–CA04, CA06), `PetProfileLogicTest` (chips y peso), `PetProfileScreenTest` (CA01–CA04, CA06 en Compose UI), `CompatibilityMapperTest` (S2), UI test de CA05 y CA07.

## Preguntas resueltas (revisión del backend, 9–10 nov 2026)
- ~~¿Quién calcula la compatibilidad?~~ Por decidir con Stefany, pero la app **no calcula** (PET_CA03): P2 no existe y en S1–S2 viene del Fake.
- ~~¿Albergue como entidad?~~ No: el albergue es un usuario con rol `SHELTER` y la mascota no está ligada a él (solo la publicación tiene dueño). Tarjeta del albergue, mapa y similares usan Fake (pregunta 6 a Stefany).

## Conexión real (S2, 17 nov 2026)
Implementada en `RemotePetRepository` (`RemotePetRepositoryTest`, `PetMapperTest`):
- P1 real. Fotos: la principal primero y luego por `displayOrder`. Tamaño, distrito y albergue quedan vacíos.
- Similares (P3 no existe): `GET /api/pets/status?petStatus=AVAILABLE`, misma especie, sin la actual, máximo 6.
- **Compatibilidad (P2) no se toma del Fake**: sus ids se cruzan con los reales y mostraría el porcentaje de
  otra mascota. La tarjeta muestra "No pudimos calcular tu compatibilidad por ahora." hasta que exista P2.
- Favorito (P4) sigue en Fake, en memoria.

## Diferencias con Figma y backend (revisión 9 nov 2026)
- Coincide con la spec. El backend real no tiene tamaño, distrito, albergue ni compatibilidad: S1 usa Fake.
- Backend real: `age` es un entero (años) y `energyLevel` es `LOW | MEDIUM | HIGH`; el texto "2 años" y "Energía moderada" lo arma la app desde `strings.xml`.
- Textos con género: "Esterilizada/o", "Apta/o", "Mediana/o", "Verificada/o", "Adoptada/o" concuerdan con el sexo de la mascota (el Figma solo muestra la versión femenina de Canela).
- "Sociable con otras mascotas" se agrega como chip cuando `goodWithOtherPets` es verdadero (el Figma no lo muestra, pero el backend tiene el dato).
- El peso usa el separador decimal de es-PE (punto): "3.5 kg".
