# Backlog Técnico: Historias de Usuario — Adopty

> Backlog compartido por el equipo el 24 nov 2026. Es la referencia de **qué** debe hacer la app; las specs de `docs/specs/`
> dicen **cómo** y qué se puede construir con el backend actual. El estado de cada historia está en `docs/sprints/sprint-05.md`.

## Fase 1: Autenticación y Perfil Base (Cimientos)
*Prerrequisito para identificar al usuario, proteger rutas y alimentar los motores de cálculo.*

### HU-01: Registro de nuevo usuario
- **Como:** Usuario nuevo
- **Quiero:** Registrarme en la aplicación ingresando mi correo electrónico y contraseña.
- **Para:** Crear una cuenta y acceder a las funcionalidades de Adopty.
- **Criterios de aceptación:**
  - Debe permitir ingresar los datos requeridos para crear una cuenta.
  - Debe exigir una contraseña de al menos 8 caracteres.
  - Debe mostrar un mensaje de error si los datos ingresados no cumplen con los requisitos establecidos.
  - Debe redirigir a la pantalla Principal después de completar el registro correctamente.

### HU-02: Inicio de sesión de usuario registrado
- **Como:** Usuario registrado
- **Quiero:** Iniciar sesión mediante mi correo electrónico y contraseña.
- **Para:** Acceder a las funciones de adopción y reporte.
- **Criterios de aceptación:**
  - Debe permitir ingresar con las credenciales existentes.
  - Debe mostrar un mensaje de error si el correo o la contraseña son incorrectos.
  - Debe redirigir directamente a la pantalla Principal tras iniciar sesión con éxito.

### HU-03: Configuración del perfil de adoptante
- **Como:** Usuario registrado
- **Quiero:** Configurar mi perfil de adoptante indicando mis preferencias, vivienda y estilo de vida.
- **Para:** Obtener resultados de compatibilidad con las mascotas disponibles para adopción.
- **Criterios de aceptación:**
  - Debe permitir registrar información relacionada con las preferencias, vivienda y estilo de vida del usuario.
  - Debe permitir modificar posteriormente la información registrada.
  - Debe guardar los cambios realizados en el perfil.
  - Debe actualizar el porcentaje de compatibilidad cuando se modifique información que intervenga en su cálculo.

## Fase 2: Flujo de Reporte e Inteligencia Artificial (Creación de Contenido)
*Se implementa antes del feed de visualización para garantizar la existencia de registros reales y estructurados en la base de datos.*

### HU-09: Análisis de fotografías mediante IA
- **Como:** Usuario registrado
- **Quiero:** Adjuntar una fotografía de una mascota para que sea analizada mediante inteligencia artificial.
- **Para:** Obtener automáticamente características de la mascota y facilitar la creación del reporte.
- **Criterios de aceptación:**
  - Debe permitir seleccionar o tomar una fotografía de la mascota.
  - Debe analizar la fotografía mediante inteligencia artificial.
  - Debe identificar características visibles que puedan utilizarse para completar el reporte.
  - Debe permitir al usuario revisar la información obtenida antes de utilizarla.

### HU-08: Reporte guiado con asistente virtual (Chatbot)
- **Como:** Usuario interesado en reportar
- **Quiero:** Responder las preguntas del asistente interactivo y enviarle una foto de la mascota.
- **Para:** Completar el reporte mediante una conversación guiada en lugar de llenar un formulario desde cero.
- **Criterios de aceptación:**
  - Debe realizar preguntas clave (estado de salud, collar, hora, ubicación, nivel de urgencia) mediante botones de respuesta rápida.
  - Debe solicitar una fotografía de la mascota para iniciar el análisis automático.
  - Debe mostrar el botón "Visualizar reporte" al finalizar la interacción con el chatbot.

### HU-10: Revisión, edición y publicación del reporte
- **Como:** Usuario interesado en reportar
- **Quiero:** Revisar la pantalla con los datos precargados detectados por IA.
- **Para:** Modificar si es necesario los datos precargados antes de compartir el caso.
- **Criterios de aceptación:**
  - Debe mostrar el formulario precargado con la información recopilada por el chatbot y la IA.
  - Debe habilitar campos de edición para modificar cualquier dato erróneo o incompleto.
  - Incluye el botón "Publicar Reporte" para registrar el caso.

## Fase 3: Exploración, Descubrimiento y Matching (Core Read)
*Consumo de las entidades creadas, cruces de compatibilidad con el perfil (HU-03) y geolocalización.*

### HU-04: Visualización de publicaciones de adopción y rescate
- **Como:** Usuario registrado
- **Quiero:** Visualizar publicaciones de mascotas en adopción y casos de rescate.
- **Para:** Conocer las mascotas disponibles y los casos publicados en la aplicación.
- **Criterios de aceptación:**
  - Debe mostrar las publicaciones disponibles en la pantalla principal.
  - Cada publicación debe mostrar la información principal y fotografía de la mascota.
  - Debe permitir seleccionar una publicación para consultar más información.

### HU-06: Porcentaje de compatibilidad
- **Como:** Usuario registrado
- **Quiero:** Conocer mi porcentaje de compatibilidad con una mascota.
- **Para:** Identificar qué mascotas se ajustan mejor a mis preferencias y estilo de vida.
- **Criterios de aceptación:**
  - Debe calcular la compatibilidad considerando la información del perfil del adoptante y las características de la mascota.
  - Debe mostrar el resultado mediante un porcentaje.
  - Debe actualizar el porcentaje cuando cambien los datos que intervienen en el cálculo.

### HU-07: Recomendación de coincidencias similares
- **Como:** Usuario interesado en adoptar
- **Quiero:** Ver una lista de mascotas similares al final de la ficha técnica detallada de la mascota.
- **Para:** Explorar alternativas similares si la mascota actual no está disponible.
- **Criterios de aceptación:**
  - Debe mostrar tarjetas de animales con características parecidas.
  - Debe abrir su ficha técnica detallada inmediatamente al hacer clic en cualquiera de las recomendaciones.

### HU-05: Ficha técnica detallada de la mascota
*(Integra visualmente los resultados de HU-06 y HU-07)*
- **Como:** Usuario registrado
- **Quiero:** Consultar la información detallada de una mascota.
- **Para:** Conocer sus características antes de considerar una adopción.
- **Criterios de aceptación:**
  - Debe mostrar la fotografía y los datos principales de la mascota.
  - Debe mostrar información relevante para la adopción.
  - Debe mostrar el porcentaje de compatibilidad con el usuario.
  - Debe mostrar la ubicación aproximada de la mascota.
  - Debe permitir visualizar mascotas similares.

### HU-12: Mapa interactivo de casos
- **Como:** Usuario registrado
- **Quiero:** Ver un mapa con las mascotas reportadas a mi alrededor.
- **Para:** Ubicar de forma rápida a los animales perdidos o rescatados en mi zona.
- **Criterios de aceptación:**
  - Debe centrarse en la ubicación actual del usuario al seleccionar la opción de mapa de la pantalla.
  - Debe mostrar marcas en el mapa para cada caso registrado en la zona.
  - Al tocar un pin, debe mostrar una vista previa con la imagen de la mascota.

## Fase 4: Flujo Transaccional y Comunicación Directa
*Acciones de conversión (adopción) y canales síncronos/asíncronos entre usuarios.*

### HU-11: Solicitud de adopción
- **Como:** Usuario interesado en adoptar
- **Quiero:** Enviar una solicitud de adopción de una mascota.
- **Para:** Iniciar el proceso de adopción con el responsable de la mascota.
- **Criterios de aceptación:**
  - Debe permitir solicitar la adopción desde el perfil de la mascota.
  - Debe validar que el usuario tenga completo su perfil de adoptante antes de enviar la solicitud.
  - Debe registrar la solicitud inicialmente con el estado “En revisión”.
  - Debe permitir al responsable de la mascota aprobar o rechazar la solicitud.
  - Debe actualizar el estado de la solicitud según la decisión tomada.
  - Debe notificar al usuario cuando la solicitud sea aprobada o rechazada.

### HU-13: Mensajes directos entre usuarios
- **Como:** Usuario registrado
- **Quiero:** Enviar y recibir mensajes privados.
- **Para:** Coordinar detalles de adopción, visitas o rescates de forma segura.
- **Criterios de aceptación:**
  - Debe permitir el acceso al chat desde el menú principal o a través del botón "Contactar" en la ficha de la mascota.
  - Debe permitir conversar en tiempo real.

### HU-14: Notificaciones
*(Depende de los eventos disparados en HU-11 y HU-13)*
- **Como:** Usuario registrado
- **Quiero:** Recibir notificaciones sobre actividades importantes de la aplicación.
- **Para:** Mantenerme informado sobre mensajes, solicitudes de adopción y alertas relacionadas con mascotas.
- **Criterios de aceptación:**
  - Debe notificar cuando el usuario reciba un nuevo mensaje.
  - Debe notificar cuando exista una actualización en una solicitud de adopción.
  - Debe mostrar las notificaciones dentro de la aplicación.

## Fase 5: Interacción Social y Retención
*Capas complementarias sobre las publicaciones ya funcionales.*

### HU-16: Favoritos
- **Como:** Usuario registrado
- **Quiero:** Guardar publicaciones de mascotas en mi lista de interés.
- **Para:** Consultarlas fácilmente más adelante.
- **Criterios de aceptación:**
  - Debe permitir agregar una mascota o publicación a favoritos.
  - Debe permitir quitar elementos de favoritos.
  - Debe mostrar una lista con los elementos guardados como favoritos.

### HU-15: Interacción en las publicaciones
- **Como:** Usuario registrado
- **Quiero:** Reaccionar, comentar y compartir las publicaciones.
- **Para:** Ayudar a difundir los casos de adopción o rescate.
- **Criterios de aceptación:**
  - Debe permitir registrar la reacción "me gusta" y actualizar el contador público de la publicación.
  - Debe permitir abrir la sección para leer y escribir comentarios.
  - Debe permitir crear un enlace para compartir la publicación.
