# Login con roles: Alana Spa

## Instalación
1. En MySQL Workbench ejecuta `crear_usuarios.sql` sobre `beauty_studio` (la base original debe existir).
2. Configura credenciales de MySQL en `src/main/resources/application.properties`.
3. Antes de arrancar Spring Boot, define `ALANA_ADMIN_EMAIL` y `ALANA_ADMIN_PASSWORD` (mínimo 8 caracteres recomendado). Se creará el administrador si no existe. No guardes credenciales en Git.
   PowerShell: `$env:ALANA_ADMIN_EMAIL="admin@alana.com"; $env:ALANA_ADMIN_PASSWORD="TuClaveSegura123!"`
4. Inicia backend `mvn spring-boot:run` (puerto 8080) y frontend `cd frontend; npm install; npm start` (puerto 4200).
5. Visita `/registro` para crear un CLIENTE, luego `/login`. El ADMIN entra a `/admin/dashboard`; el CLIENTE vuelve al inicio.

## Seguridad
- Contraseñas BCrypt en `app_usuarios`, sesiones HttpOnly con SameSite Strict y token CSRF.
- Los endpoints `/api/admin/**` están protegidos con `ROLE_ADMIN` en Spring Security, además del guard Angular.
- `POST /api/auth/registro` siempre crea CLIENTE: nadie puede registrarse como ADMIN.
- `GET /api/auth/me` recupera la sesión y `POST /api/auth/logout` la cierra.
- Al registrarse (`/registro`: nombres, apellidos, teléfono, correo y contraseña) se crea la cuenta **y** su ficha en la tabla `clientes`, en una sola transacción. Aparece en Admin → Clientes con la etiqueta "Registrada".
  - Si la administradora ya había creado una ficha con ese **correo**, la cuenta se enlaza con ella (no se duplica).
  - Si el **teléfono** ya pertenece a otra ficha, el registro se rechaza y se pide escribir por WhatsApp: así nadie puede "adueñarse" de las citas de otra persona poniendo su teléfono.
- Recuperación de contraseña por correo: ver sección al final. OAuth Google y reservas autenticadas NO están implementadas.
- Para producción: HTTPS, protección contra fuerza bruta, política de contraseñas, validación de correo y manejo de errores robusto.


## Límite de intentos de acceso
- El endpoint `POST /api/auth/login` permite hasta **5 intentos fallidos** por combinación de correo e IP.
- Al quinto fallo, responde HTTP `429` y bloquea esa combinación durante **5 minutos**.
- Mientras dura el bloqueo, el backend informa el tiempo restante; el frontend muestra el mensaje recibido.
- Un inicio de sesión correcto elimina el contador de esa combinación.
- El control está en `LoginAttemptService` (backend), no depende del navegador.

**Nota técnica:** esta primera versión guarda los contadores en memoria. Si se reinicia Spring Boot, los contadores se reinician; para producción con varias instancias se recomienda persistirlos en base de datos o Redis y complementar con limitación por IP.

## Recuperación de contraseña por correo
Flujo: `/recuperar` (la clienta escribe su correo) → llega un correo con un enlace → `/restablecer?token=...` (escribe la nueva contraseña).

**Instalación**
1. En MySQL Workbench ejecuta `crear_recuperacion_password.sql` sobre `beauty_studio`.
2. Crea un Gmail para Alana Spa, activa la verificación en 2 pasos y genera una **contraseña de aplicación** (`myaccount.google.com/apppasswords`).
3. Define las variables de entorno antes de arrancar Spring Boot (no las guardes en Git):
   PowerShell: `$env:MAIL_USER="alanaspa.correo@gmail.com"; $env:MAIL_PASSWORD="abcdefghijklmnop"`
4. Sin `MAIL_USER`, el enlace se escribe en la consola de Spring (sirve para probar sin enviar correos).

**Seguridad**
- El token es aleatorio (32 bytes), de **un solo uso** y vence a los **30 minutos**. En la BD solo se guarda su hash SHA-256.
- Pedir un enlace nuevo invalida los anteriores.
- `POST /api/auth/recuperar` responde siempre lo mismo, exista o no el correo (no se puede averiguar qué correos están registrados).
- Reutiliza el límite de `LoginAttemptService`: 5 solicitudes por IP y bloqueo de 5 minutos.
- La nueva contraseña cumple la misma regla del registro (8 a 72 caracteres).
