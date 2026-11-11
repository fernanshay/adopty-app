# [07] Modal de solicitud de adopción

| Campo | Valor |
|---|---|
| Estado | Borrador |
| Sprint | S4 |
| Figma | node-id `71:1647` |
| Endpoints | AD1, U1 |

## Objetivo
Enviar una solicitud formal de adopción con la información del hogar que el albergue necesita evaluar.

## Elementos
- Encabezado con la mascota (foto, nombre).
- Preguntas: **Tipo de vivienda** (opciones), **¿Cuentas con mallas o cerco seguro en ventanas/balcón?** (Sí/No), **¿Tienes otras mascotas actualmente en casa?** (Sí/No).
- Resumen tomado del perfil de compatibilidad: "Tiempo sola: 4 a 6 horas al día • Experiencia previa: Sí".
- Datos de contacto del usuario: "Nombre • teléfono • Adopción responsable".
- Botones Cancelar / Enviar solicitud.

## Criterios de aceptación
- **ADP_CA01** — "Enviar solicitud" se habilita solo cuando todas las preguntas obligatorias tienen respuesta.
- **ADP_CA02** — El resumen y los datos de contacto se prellenan desde el perfil (U1).
- **ADP_CA03** — Con 201 se cierra el modal y se muestra "Solicitud enviada. El albergue te contactará".
- **ADP_CA04** — Si ya existe una solicitud para esa mascota (409), se muestra "Ya enviaste una solicitud para esta mascota".
- **ADP_CA05** — Mientras se envía, el botón muestra progreso y no permite doble envío.

## Tests previstos
`AdoptionRequestViewModelTest` (CA01–CA05).

## Diferencias con Figma y backend (revisión 9 nov 2026)
- El Figma es un **asistente de 3 pasos** con barra de progreso: **1. Vivienda y espacio** (tipo de vivienda, mallas, otras mascotas, como desplegables) · **2. Rutina y tiempo** (tiempo sola, experiencia previa) · **3. Datos y compromiso** (nombre, teléfono, adopción responsable). Botón "Siguiente: <paso>" y nota "Tus datos son compartidos únicamente con <albergue>".
- Encabezado: "Solicitud para Canela • Paso 1 de 3 • Albergue"; tarjeta de la mascota con sexo e insignia "96% Match".
- ADP_CA01 se ajusta: "Siguiente" se habilita cuando el paso actual está completo; "Enviar solicitud" en el paso 3.
- Backend real: `POST /api/adoption-requests` solo recibe `{idPet}`. Las respuestas no se envían hasta que Stefany lo defina.
- Backend `eb0e697` (10 nov): el 409 de ADP_CA04 ya existe ("Ya existe una solicitud de adopción para esta mascota y publicación"). Nuevo caso: 404 si la mascota no tiene publicación activa → mostrar "Esta mascota ya no está disponible".
