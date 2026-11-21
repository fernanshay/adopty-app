# Glosario — Adopty

Lenguaje común del proyecto. Solo define términos; las decisiones técnicas van en `docs/` y en los ADR.

**Publicación**:
Mascota en adopción que publica un albergue, con sus fotos y datos. Aparece en el Feed y es lo que el adoptante puede solicitar.
_Evitar_: post, anuncio

**Reporte**:
Aviso de un animal perdido o encontrado que hace un adoptante (o un administrador), con fotos y última ubicación vista. Un albergue no puede crear reportes por ahora.
_Evitar_: avistamiento (el Figma dice "Avistado"; se muestra como "Encontrado")

**Tarjeta del Feed**:
Lo que se muestra en el Feed: una publicación o un reporte.
_Evitar_: post, publicación (cuando se habla de ambos)

**Albergue**:
Usuario con rol `SHELTER`, el único que puede publicar mascotas (y por ahora no puede reportar). No es una entidad aparte ligada a la mascota.
_Evitar_: refugio, rescatista

**Adoptante**:
Usuario con rol `USER`: explora, solicita adopciones y puede hacer reportes.
_Evitar_: cliente, comprador

**Mascota**:
Perro o gato registrado por un albergue para adopción. Un reporte no tiene mascota registrada.
_Evitar_: animal (reservado para el de un reporte)

**Solicitud de adopción**:
Pedido de un adoptante por una mascota con publicación activa. Solo puede haber una por adoptante y publicación.
_Evitar_: petición, aplicación
