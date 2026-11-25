# Guía: probar Adopty en un celular

Para comprobar lo que el emulador no puede: GPS, cámara/galería reales, fotos pesadas, gestos y tu red.
El backend corre en tu PC y el celular lo usa por el cable USB. Tiempo estimado: 20 min de preparación y 40 de pruebas.

## Antes de empezar
- Celular con **Android 8 o superior** y cable USB **de datos**.
- PC con Docker, Maven, Java 25 y el backend en `~/development/adopty-backend-master` (commit `162aa4f`). Si Stefany publica cambios, actualiza esa carpeta primero.
- Cierra el emulador. Con dos dispositivos conectados, los comandos fallan o se instalan en ambos.

> **Cuidado:** mientras el celular esté conectado, `./gradlew connectedDebugAndroidTest` (tuyo o de una sesión de Claude) corre **en tu celular** y al terminar **desinstala la app**. Desconéctalo antes de pedir pruebas.

## 1. Activar la depuración USB (una sola vez)
1. Ajustes → Acerca del teléfono → toca 7 veces "Número de compilación".
2. Ajustes → Sistema → Opciones para desarrolladores → activa "Depuración por USB".
3. Conecta el cable y acepta "¿Permitir depuración USB?" en el celular.
4. Comprueba: `adb devices` debe listar tu celular como `device`. Si dice `unauthorized`, revisa el aviso del celular; si dice `no permissions`, instala `android-udev` y reconecta.

## 2. Levantar el backend (terminal 1)
```bash
cd ~/development/adopty && git pull
scripts/backend-local.sh
```
Espera cerca de un minuto y deja esa terminal abierta. La primera vez crea `~/.config/adopty/backend.env`.

**Para probar fotos y compatibilidad** edita ese archivo con tu `CLOUDINARY_URL` y tu clave de Groq reales (instrucciones dentro) y reinicia el script. Sin eso, subir fotos falla y la ficha no muestra el porcentaje. No pegues esas claves en un chat ni las subas al repo.

## 3. Crear datos de prueba cerca de ti (terminal 2)
En Google Maps (web), clic derecho sobre tu casa para copiar la latitud y longitud.
```bash
cd ~/development/adopty
scripts/datos-de-prueba.sh -12.0464 -77.0428     # usa tus coordenadas
```
Anota las dos cuentas que imprime (adoptante y albergue). La contraseña es `secreta123`.

## 4. Instalar la app en el celular (terminal 2)
```bash
cp local.properties local.properties.emulador          # respaldo
sed -i '/^adopty.baseUrl=/d' local.properties
printf '\nadopty.baseUrl=http://localhost:8080/\n' >> local.properties
adb reverse tcp:8080 tcp:8080                          # el celular ve tu backend por el cable
./gradlew installDebug
```
- `adb reverse` se pierde al desconectar el cable: repítelo si la app dice que no hay conexión.
- Si el celular tiene **Android 17**, la app pide permiso de "dispositivos cercanos / red local": acéptalo.
- **Ver** las fotos y el dibujo del mapa usa el internet del propio celular. **Subir** fotos va por el cable hasta la PC, y de ahí a Cloudinary con el internet de la PC: para medir tiempos como en la calle, usa la opción por Wi-Fi de abajo.

<details>
<summary>Probar GPS caminando, sin cable (por Wi-Fi)</summary>

Celular y PC en la misma red. Averigua la IP de la PC con `ip -4 addr show wlo1`, usa `adopty.baseUrl=http://ESA_IP:8080/`, reinstala y abre el puerto solo a tu red:
```bash
sudo ufw allow from 192.168.1.0/24 to any port 8080 proto tcp
```
Ajusta el rango a tu red. Al terminar: `sudo ufw delete allow from 192.168.1.0/24 to any port 8080 proto tcp`. No lo hagas en una red pública: el backend queda visible para quien esté en ella.
</details>

## 5. Qué probar
Marca cada fila. Entra primero como **adoptante**.

### Cuenta y navegación
| ✓ | Qué haces | Qué debe pasar |
|---|---|---|
| ☐ | Crear una cuenta nueva | Entra directo a Inicio |
| ☐ | Iniciar sesión con contraseña equivocada | Mensaje de error |
| ☐ | Alternar pestañas varias veces y pulsar "atrás" | Un "atrás" vuelve a Inicio |
| ☐ | Perfil → Editar, cambiar datos, borrar el teléfono, guardar y volver a entrar | Los cambios se conservan |
| ☐ | Al editar, abrir el teclado | No queda una franja vacía encima |
| ☐ | Cerrar sesión y entrar con otra cuenta | No se ven datos de la anterior |
| ☐ | Dejar la app más de 15 min y usarla | Vuelve al inicio de sesión con aviso (el token vence) |

### Feed, ficha, solicitud y mensajes
| ✓ | Qué haces | Qué debe pasar |
|---|---|---|
| ☐ | Usar los filtros del Feed y abrir "Ver ficha" | Datos de la mascota y ubicación aproximada |
| ☐ | Mirar la compatibilidad (con Groq real) | Porcentaje, motivo y recomendación |
| ☐ | Cambiar vivienda en Perfil y volver a la ficha | La compatibilidad se recalcula |
| ☐ | Solicitar adopción → Enviar | Aviso "Solicitud enviada…" y botón "En revisión" |
| ☐ | Contactar → pregunta rápida → Iniciar conversación | Abre el chat; responden a los pocos segundos |
| ☐ | Cerrar la app del todo y abrir Mensajes | Lo escrito se pierde (la mensajería es de prueba) |

### Mapa
| ✓ | Qué haces | Qué debe pasar |
|---|---|---|
| ☐ | Abrir Mapa y permitir ubicación **precisa** | Se centra en ti y se ven los casos que creaste |
| ☐ | Repetir con ubicación **aproximada** (cambiar el permiso en Ajustes) | Funciona, con menos precisión |
| ☐ | Negar el permiso | Se centra en Lima y no se cierra |
| ☐ | Mover y hacer zoom con dos dedos | Fluido; se ve la atribución de OpenStreetMap |
| ☐ | Tocar un marcador y los chips | Vista previa con datos; los chips filtran |
| ☐ | Girar el celular | No se cierra ni pierde lo elegido |

### Reportar y publicar
| ✓ | Qué haces | Qué debe pasar |
|---|---|---|
| ☐ | Reportar: usar tu ubicación actual, al aire libre y dentro de casa | Obtiene coordenadas o explica por qué no |
| ☐ | Reportar con 5 fotos grandes de la galería (Cloudinary real) | Se publica; anota cuántos segundos tarda |
| ☐ | Salir del formulario a medias y volver | Ofrece recuperar el borrador |
| ☐ | Como **albergue**: publicar una mascota con 3 fotos | Se publica y aparece en Feed y Mapa; anota el tiempo |
| ☐ | Revisar las fotos subidas | Se ven bien y derechas (no giradas) |

Los tiempos de subida responden al pedido original: la publicación demoraba 2,46 s en el backend.

### Condiciones difíciles
| ✓ | Qué haces | Qué debe pasar |
|---|---|---|
| ☐ | Detener el backend (Ctrl+C) y navegar | Mensajes de error con "Reintentar", sin cierres |
| ☐ | Modo avión y moverte por una zona del Mapa que no hayas visto | Aviso de que no carga el dibujo, con reintento (lo ya visto puede seguir mostrándose) |
| ☐ | Letra del sistema al máximo | Textos y botones legibles y alcanzables |
| ☐ | Modo oscuro del sistema | Anota lo que no se lea bien |
| ☐ | Opciones de desarrollador → "No conservar actividades", y cambiar de app a mitad de un formulario | Al volver no se pierde lo escrito ni se cierra |

## Fallos ya conocidos (no hace falta reportarlos)
- "En revisión" **se pierde** al reabrir la ficha, y un segundo usuario recibe "Ya enviaste una solicitud": es un bug del backend (contrato, pregunta 12).
- Si niegas la ubicación en el Mapa, la concedes en Ajustes y vuelves, el aviso sigue hasta tocar "Mi ubicación".
- Mensajes con datos falsos; no hay notificaciones, favoritos reales, comentarios ni análisis de fotos.

## 6. Si algo falla
Anota: qué hiciste, qué esperabas, qué pasó, y haz una captura. Si la app se cierra, justo después:
```bash
adb logcat -d -b crash > fallo.txt
```
Revisa el archivo antes de compartirlo.

## 7. Al terminar
```bash
mv local.properties.emulador local.properties          # vuelve a la configuración del emulador
adb reverse --remove tcp:8080
docker stop adopty-mysql-pruebas                       # y Ctrl+C en la terminal 1
```
Desconecta el celular. La app instalada seguirá apuntando a `localhost`, así que solo funcionará repitiendo los pasos 2 y 4.

Para empezar de cero: `docker rm -f -v adopty-mysql-pruebas` (borra los datos de prueba). Hazlo también si borras `backend.env`, porque la base guarda la clave anterior.
