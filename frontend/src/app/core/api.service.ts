import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import {
  Categoria, Cliente, Dashboard, EstadoReserva, Horario, Mensaje, NegocioResponse, Reserva, ReservaDetalle,
  ReservaRequest, Servicio,
} from './models';

/** Todas las llamadas al backend Spring Boot (/api/...). */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // ---------- Público ----------
  negocio() { return this.http.get<NegocioResponse>('/api/public/negocio'); }
  serviciosPublicos() { return this.http.get<Servicio[]>('/api/public/servicios'); }
  categoriasPublicas() { return this.http.get<Categoria[]>('/api/public/categorias'); }
  horarios() { return this.http.get<Horario[]>('/api/public/horarios'); }

  // ---------- Admin: dashboard ----------
  dashboard(fecha?: string | null) {
    return this.http.get<Dashboard>(`/api/admin/dashboard${fecha ? `?fecha=${fecha}` : ''}`);
  }

  // ---------- Admin: servicios ----------
  listarServicios() { return this.http.get<Servicio[]>('/api/admin/servicios'); }
  obtenerServicio(id: number) { return this.http.get<Servicio>(`/api/admin/servicios/${id}`); }
  categoriasActivas() { return this.http.get<Categoria[]>('/api/admin/servicios/categorias'); }
  guardarServicio(s: Servicio) {
    return s.idServicio
      ? this.http.put<Mensaje>(`/api/admin/servicios/${s.idServicio}`, s)
      : this.http.post<Mensaje>('/api/admin/servicios', s);
  }
  cambiarEstadoServicio(id: number) { return this.http.patch<Mensaje>(`/api/admin/servicios/${id}/estado`, {}); }
  eliminarServicio(id: number) { return this.http.delete<Mensaje>(`/api/admin/servicios/${id}`); }

  // ---------- Admin: clientes ----------
  listarClientes() { return this.http.get<Cliente[]>('/api/admin/clientes'); }
  obtenerCliente(id: number) { return this.http.get<Cliente>(`/api/admin/clientes/${id}`); }
  guardarCliente(c: Cliente) {
    return c.idCliente
      ? this.http.put<Mensaje>(`/api/admin/clientes/${c.idCliente}`, c)
      : this.http.post<Mensaje>('/api/admin/clientes', c);
  }
  cambiarEstadoCliente(id: number) { return this.http.patch<Mensaje>(`/api/admin/clientes/${id}/estado`, {}); }
  eliminarCliente(id: number) { return this.http.delete<Mensaje>(`/api/admin/clientes/${id}`); }

  // ---------- Admin: reservas ----------
  listarReservas(idCliente?: number | null) {
    const q = idCliente ? `?cliente=${idCliente}` : '';
    return this.http.get<Reserva[]>(`/api/admin/reservas${q}`);
  }
  obtenerReserva(id: number) { return this.http.get<ReservaDetalle>(`/api/admin/reservas/${id}`); }
  crearReserva(r: ReservaRequest) { return this.http.post<Mensaje>('/api/admin/reservas', r); }
  actualizarReserva(id: number, r: ReservaRequest) { return this.http.put<Mensaje>(`/api/admin/reservas/${id}`, r); }
  cambiarEstadoReserva(id: number, estado: EstadoReserva) {
    return this.http.patch<Mensaje>(`/api/admin/reservas/${id}/estado`, { estado });
  }

  // ---------- Cliente (con cuenta) ----------
  misReservas() { return this.http.get<Reserva[]>('/api/cliente/reservas'); }
  cancelarMiReserva(id: number) { return this.http.patch<Mensaje>(`/api/cliente/reservas/${id}/cancelar`, {}); }
}

/** Saca el texto de error que manda el backend: { "error": "..." } */
export function mensajeError(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    return e.error?.error ?? 'No se pudo completar la operación.';
  }
  return 'Ocurrió un error inesperado.';
}
