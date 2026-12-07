# Reservas por WhatsApp (asistente por mensajes de texto)

La clienta escribe "hola" al WhatsApp del spa y un asistente la guía paso a paso. Al final la reserva aparece sola en
`/admin/reservas` como **pendiente** con origen **whatsapp**. El teléfono sale del propio mensaje de WhatsApp.

```
hola → nombre → apellidos → correo → servicio(s) → fecha → hora → resumen → "SI" → reserva pendiente
```

Si el teléfono ya pertenece a un cliente registrado, el asistente lo saluda por su nombre y salta los datos personales.

```
Clienta ──texto──▶ Meta ──POST──▶ /api/whatsapp/webhook ──▶ asistente ──▶ responde por WhatsApp
                                                              └─ "SI" ──▶ ReservaService.guardar (cliente + reserva pendiente)
```

> **Por qué texto y no un formulario (WhatsApp Flow):** con la cuenta de prueba de Meta el envío de Flows se bloquea
> con el error `139000 Blocked by Integrity`. Los mensajes de texto no están afectados.

## Qué hay en el código
| Archivo | Para qué |
|---|---|
| `controller/WhatsAppWebhookController` | `GET` (verificación de Meta) y `POST` (mensajes). Valida la firma `X-Hub-Signature-256`. |
| `service/WhatsAppService` | Lee el JSON de Meta, ignora avisos de estado y mensajes repetidos (Meta reintenta), y envía la respuesta del asistente. |
| `service/BotReservaService` | El asistente: una conversación por teléfono (en memoria, caduca a los 30 min). Guarda con `ReservaService.guardar`, así se aplican las mismas reglas que en el panel (sin cruces de horario, servicio activo...). |
| `service/BotParser` | Entiende fechas (`20/12`, `mañana`), horas (`4pm`, `16:00`), números de servicio, SI/NO, cancelar... |
| `service/WhatsAppClient` | Envía el texto con la Graph API. Sin access token solo lo escribe en el log. |
| `service/TelefonoPe` | `51987654321` → `987654321` (así se guardan los teléfonos). |
| `config/WhatsAppProperties` + `application.properties` | Secretos por variables de entorno. |
| `SecurityConfig` | El webhook es público y sin CSRF (Meta no tiene sesión); la seguridad es la firma. |
| `ClienteRepository` | `findFirstByNegocio_IdNegocioAndTelefonoIn` (busca el teléfono con y sin 51). |
| `src/test/.../WhatsAppWebhookTest`, `BotReservaServiceTest` | Pruebas con Mockito (no necesitan MySQL ni Meta). |

## Comandos que entiende la clienta
- Para empezar: `hola`, `reservar`, `quiero una cita`, `menu`...
- En cualquier momento: `cancelar` (borra la conversación) o `reiniciar` (empieza de nuevo).
- Servicio: el **número** que ve en la lista (es el `id_servicio`). Puede elegir varios: `1, 27`. `lista` muestra los servicios otra vez.
- Fecha: `20/12`, `20/12/2026`, `hoy`, `mañana`, `pasado mañana`.
- Hora: `16:00`, `4pm`, `10am`. Sin am/pm, de 1 a 7 se entiende como la tarde (`4` = 16:00).
- Resumen: `SI` confirma, `NO` vuelve a pedir fecha y hora.
- Si el horario ya está ocupado, el asistente avisa y pide otra fecha/hora.

## Probar SIN Meta (Postman)
1. Importa `docs/whatsapp/alana-whatsapp.postman_collection.json` (y usa el **agente de escritorio** de Postman: el de la nube no alcanza `localhost`).
2. Arranca el backend con `WHATSAPP_VERIFY_TOKEN=mi-token-secreto` y `WHATSAPP_APP_SECRET=el-app-secret-de-meta`
   (los mismos valores que las variables `verify_token` y `app_secret` de la colección).
3. Ejecuta las peticiones **en orden** (2 a 9). Cada una es un mensaje de la clienta. Las respuestas del asistente aparecen
   en la consola del backend (`[WhatsApp] (sin access token: solo log) -> ...`).
4. La petición 9 (`SI`) crea el cliente y la reserva. Revísala en `/admin/reservas`.
5. Variables útiles: `telefono_wa` (usa otro número para repetir la prueba como clienta nueva; con `51987654321` se
   probaría una clienta ya registrada), `servicio_id` (un `id_servicio` activo) y `fecha_cita` (`dd/mm/aaaa`, futura).

La colección calcula sola la firma HMAC, igual que Meta. Para probar sin firma pon `WHATSAPP_VERIFY_SIGNATURE=false`
(solo en tu computadora; nunca así en un servidor público).

## Conectarlo con Meta (gratis, número de prueba)
1. developers.facebook.com → crea una app con el caso de uso de **WhatsApp**. Te da un número de prueba y su `Phone Number ID`.
2. Agrega como destinatarios de prueba los números de tu equipo (máx. 5).
3. Túnel público a tu backend: `cloudflared tunnel --url http://localhost:8080` (o ngrok).
4. App → WhatsApp → Configuración → Webhook: URL `https://TU-TUNEL/api/whatsapp/webhook` y tu verify token.
   Suscríbete al campo **messages**.
5. **Suscribe tu app a la cuenta de WhatsApp** (si no, los mensajes reales no llegan aunque el botón "Probar" funcione):
   `POST https://graph.facebook.com/v25.0/{ID_CUENTA_DE_MENSAJES}/subscribed_apps` con tu token. Comprueba con `GET` que aparezca tu app.
6. Variables de entorno al arrancar el backend:
   ```powershell
   $env:WHATSAPP_VERIFY_TOKEN="mi-token-secreto"
   $env:WHATSAPP_APP_SECRET="<Configuración de la app → Básica → Clave secreta>"
   $env:WHATSAPP_ACCESS_TOKEN="<token de Paso 1: Pruébalo → Generar token>"
   $env:WHATSAPP_PHONE_NUMBER_ID="<Phone Number ID>"
   $env:WHATSAPP_GRAPH_VERSION="v25.0"
   mvn spring-boot:run
   ```
7. Escribe "hola" al número de prueba desde un teléfono autorizado.

## Limitaciones conocidas
- **No valida el horario de atención**: acepta cualquier hora futura (igual que el panel). La tabla `horarios_atencion` existe y se podría usar para rechazar horas fuera de horario.
- La conversación vive en **memoria**: si se reinicia el backend, la clienta debe empezar de nuevo. Caduca a los 30 minutos sin actividad.
- Solo entiende **texto**. Imágenes, audios, etc. reciben un aviso. (Más adelante se podría leer la captura del Yape.)
- Si el cliente ya existe (mismo teléfono) se reutiliza y **no se sobrescriben** sus datos.
- Un teléfono guardado a mano con espacios o guiones (`987 654 321`) no se reconoce. Guarda los teléfonos como 9 dígitos.
- La verificación de mensajes repetidos también está en memoria.
- El token de acceso temporal de Meta caduca rápido: si el asistente deja de responder, genera otro y reinicia el backend.
- Meta cambia reglas y versiones de la API con frecuencia: revisa su documentación.
