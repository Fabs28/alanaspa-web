# Módulo de reservas (flujograma To Be)

## Cómo ponerlo a andar
1. En MySQL Workbench ejecuta **`migracion_reservas.sql`** (una sola vez). Sin esto, no se puede reservar una hora que antes se canceló.
2. Backend: `mvn spring-boot:run` (puerto 8080). Frontend: `cd frontend; npm install; npm start` (el proxy ahora apunta a 8080).
3. Entra como administradora → `/admin/reservas`.

## Flujograma To Be → sistema
| Paso del flujograma | Dónde está |
|---|---|
| Ingresar a la página / Consultar información | `/` y `/servicios` (precios, duración, horarios del pie desde la BD) |
| Presionar "consultar WhatsApp" | Botón en cada servicio (inicio y `/servicios`) y barra "Consultar por WhatsApp" con varios servicios elegidos. El mensaje lleva servicio(s) y precio |
| Coordinar fecha y hora por WhatsApp | Fuera del sistema (conversación real con la clienta) |
| Registrar la reserva en la aplicación web | `/admin/reservas/nueva` |
| Registrar clientes y servicios | Dentro de la misma pantalla: buscar cliente o registrar uno nuevo + elegir servicios |
| Guardar reserva en la agenda | Botón "Guardar en la agenda" (valida que no se crucen horarios) |
| Atender al cliente | Reserva "confirmada" → "Completar" o "No asistió" |
| Actualizar el historial | Automático: los triggers de MySQL escriben `historial_reservas`; se ve en el detalle de cada reserva |

## Clienta con cuenta (HU06–HU09)
- `/registro` crea la cuenta; `/mi-cuenta` muestra próximas citas, permite **cancelar** y muestra el historial.
- Las citas se vinculan por **correo**: el cliente registrado por la administradora debe tener el mismo correo que la cuenta.
- Limitación conocida: el correo no se verifica al registrarse (queda como mejora).

## Reglas de las reservas
- La administradora crea y edita reservas; la clienta solo ve y cancela las suyas.
- Estados: pendiente → confirmada → completada / no asistió; cancelada desde pendiente o confirmada.
- "Completar" y "No asistió" solo si la cita es de hoy o anterior.
- No se permiten dos reservas que se crucen en horario (las canceladas no cuentan).
- El cobro NO se registra en el sistema (se coordina por WhatsApp / Yape / efectivo). Cada servicio guarda el precio acordado al reservar.
- Profesional: se asigna automáticamente la única profesional activa.

## Dashboard (HU15)
`/admin/dashboard` (la administradora llega aquí al iniciar sesión). Muestra una semana de lunes a domingo, con botones Anterior / Hoy / Siguiente:
- Tarjetas: reservas de la semana, citas de hoy, por confirmar, atendidas, monto atendido / por atender y clientes activos (cuántos con cuenta web).
- Reservas por día (barra), servicios más pedidos (semana o histórico), estado de las reservas, origen (WhatsApp / web / presencial), próximas citas y clientes más frecuentes.
- Las canceladas no cuentan como reservas ni como servicios pedidos. El "monto" es la suma de los precios acordados (el cobro real no se registra).
- API: `GET /api/admin/dashboard?fecha=AAAA-MM-DD` (cualquier día de la semana; sin fecha = semana actual).

## Fuera de esta entrega
Gestión de profesionales y de horarios.
