# Alana Spa - Plataforma web (Spring Boot API REST + Angular)

## Requisitos
- JDK 17, Maven 3.9+, MySQL 8
- Node.js 18.19+ (recomendado 20) y Angular CLI (`npm i -g @angular/cli`)
- VS Code: "Extension Pack for Java" y "Spring Boot Extension Pack"

## Pasos
1. En MySQL Workbench ejecutar `beauty_studio.sql`.
2. Poner tu usuario de MySQL en `src/main/resources/application.properties` y la clave en la variable de entorno `DB_PASSWORD` (PowerShell: `$env:DB_PASSWORD="tu_clave"`). Nunca subas claves a Git.
3. Backend: `mvn spring-boot:run` (o F5 sobre AlanaSpaApplication.java) -> http://localhost:8080/api/...
4. Frontend:
   ```
   cd frontend
   npm install
   npm start
   ```
   Abrir http://localhost:4200  (el proxy `proxy.conf.json` manda /api al backend en el 8080, no hace falta CORS).

Más detalle: [docs/LOGIN.md](docs/LOGIN.md) (cuentas, roles y seguridad) , [docs/RESERVAS.md](docs/RESERVAS.md) (reservas y dashboard) y [docs/WHATSAPP.md](docs/WHATSAPP.md) (reservas automáticas por WhatsApp).

## Estructura general

```
alana-spa/
├── pom.xml                     Configuración de Maven (dependencias del backend)
├── src/main/                   BACKEND (Spring Boot)
├── frontend/                   FRONTEND (Angular)
├── docs/                       Documentación de login y de reservas
└── .vscode/launch.json         Configuración para ejecutar el backend con F5
```

## Backend (`src/main/java/pe/upn/alanaspa`)

Cada carpeta es una capa. Una petición del navegador recorre: controller → service → repository → base de datos.

| Carpeta | Qué hay | Para qué sirve |
|---|---|---|
| `controller/` | `@RestController` | Reciben las peticiones HTTP y devuelven JSON. |
| `service/` | `ReservaService`, `DashboardService`, `RegistroService` | Reglas del negocio (validar horarios, calcular totales, crear cuenta + ficha de cliente...). |
| `repository/` | Interfaces de Spring Data JPA | Consultas a la base de datos, una por tabla. |
| `model/` | Entidades JPA | Cada clase es una tabla de MySQL. |
| `dto/` | `ReservaDto` | Formas de los datos que viajan entre el front y el back. |
| `config/` | `SecurityConfig`, `AdminSeeder` | Seguridad (sesiones, CSRF, roles) y creación del admin al arrancar. |

Controladores y sus rutas:
- `PublicController` → `/api/public/**` (negocio, servicios, categorías, horarios; sin iniciar sesión).
- `AuthController` → `/api/auth/**` (login, registro, sesión actual, CSRF).
- `Admin*Controller` → `/api/admin/**` (servicios, clientes, reservas, dashboard; solo rol ADMIN).
- `ClienteReservaController` → `/api/cliente/**` (reservas de la clienta; solo rol CLIENTE).
- `ApiExceptionHandler` → convierte los errores en respuestas JSON claras.

Configuración: `src/main/resources/application.properties`.

## Frontend (`frontend/src/app`)

```
app/
├── app.component.ts        Componente raíz (solo contiene el <router-outlet>)
├── app.config.ts           Configuración global (rutas, HTTP, interceptor CSRF)
├── app.routes.ts           Todas las rutas de la aplicación
│
├── core/                   Lógica compartida (no son pantallas)
│   ├── api.service.ts          Todas las llamadas HTTP al backend
│   ├── auth.service.ts         Login, registro, sesión
│   ├── admin.guard.ts          Protege las rutas /admin
│   ├── cliente.guard.ts        Protege /mi-cuenta
│   ├── csrf.interceptor.ts     Agrega el token CSRF a cada petición
│   ├── models.ts               Interfaces (Servicio, Cliente, Reserva...)
│   ├── reserva-util.ts         Formato de fechas, horas y estados
│   └── whatsapp.ts             Arma el link de WhatsApp con el mensaje
│
├── shared/                 Piezas reutilizables
│   ├── navbar.component.ts     Barra superior del sitio público
│   └── admin-nav.component.ts  Barra superior del panel de administración
│
├── publico/                Sitio público
│   ├── home.component.*        Inicio (landing)
│   └── servicios.component.*   Catálogo de servicios
│
├── cuenta/                 Cuenta de la clienta
│   ├── login.component.*
│   ├── registro.component.ts
│   └── mi-cuenta.component.*   Sus reservas
│
└── admin/                  Panel de la administradora
    ├── dashboard.component.*
    ├── reservas/               reservas-lista, reserva-form, reserva-detalle
    ├── servicios/              servicios-lista, servicio-form
    └── clientes/               clientes-lista, cliente-form
```

Cada pantalla son tres archivos con el mismo nombre: `.ts` (lógica), `.html` (estructura) y `.css` (estilos).

Otros archivos del frontend: `src/index.html` (página base), `src/main.ts` (arranque), `src/styles.css` (estilos globales y colores), `src/assets/img/` (imágenes), `proxy.conf.json` (envía `/api` al backend).
