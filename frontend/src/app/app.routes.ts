import { adminGuard } from './core/admin.guard';
import { clienteGuard } from './core/cliente.guard';
import { RegistroComponent } from './cuenta/registro.component';
import { RecuperarComponent } from './cuenta/recuperar.component';
import { RestablecerComponent } from './cuenta/restablecer.component';
import { Routes } from '@angular/router';
import { ClienteFormComponent } from './admin/clientes/cliente-form.component';
import { ClientesListaComponent } from './admin/clientes/clientes-lista.component';
import { ServicioFormComponent } from './admin/servicios/servicio-form.component';
import { ServiciosListaComponent } from './admin/servicios/servicios-lista.component';
import { HomeComponent } from './publico/home.component';
import { LoginComponent } from './cuenta/login.component';
import { ServiciosComponent } from './publico/servicios.component';
import { MiCuentaComponent } from './cuenta/mi-cuenta.component';
import { ReservaDetalleComponent } from './admin/reservas/reserva-detalle.component';
import { ReservaFormComponent } from './admin/reservas/reserva-form.component';
import { ReservasListaComponent } from './admin/reservas/reservas-lista.component';
import { DashboardComponent } from './admin/dashboard.component';

// Antes: @GetMapping de los controllers MVC. Ahora: rutas de Angular.
export const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'servicios', component: ServiciosComponent },
  { path: 'login', component: LoginComponent },
  { path: 'registro', component: RegistroComponent },
  { path: 'recuperar', component: RecuperarComponent },
  { path: 'restablecer', component: RestablecerComponent },
  { path: 'mi-cuenta', component: MiCuentaComponent, canActivate: [clienteGuard] },

  { path: 'admin', redirectTo: 'admin/dashboard', pathMatch: 'full' },
  { path: 'admin/dashboard', component: DashboardComponent, canActivate: [adminGuard] },

  { path: 'admin/reservas', component: ReservasListaComponent, canActivate: [adminGuard] },
  { path: 'admin/reservas/nueva', component: ReservaFormComponent, canActivate: [adminGuard] },
  { path: 'admin/reservas/:id', component: ReservaDetalleComponent, canActivate: [adminGuard] },
  { path: 'admin/reservas/:id/editar', component: ReservaFormComponent, canActivate: [adminGuard] },

  { path: 'admin/servicios', component: ServiciosListaComponent, canActivate: [adminGuard] },
  { path: 'admin/servicios/nuevo', component: ServicioFormComponent, canActivate: [adminGuard] },
  { path: 'admin/servicios/:id/editar', component: ServicioFormComponent, canActivate: [adminGuard] },

  { path: 'admin/clientes', component: ClientesListaComponent, canActivate: [adminGuard] },
  { path: 'admin/clientes/nuevo', component: ClienteFormComponent, canActivate: [adminGuard] },
  { path: 'admin/clientes/:id/editar', component: ClienteFormComponent, canActivate: [adminGuard] },

  { path: '**', redirectTo: '' },
];
