import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../../core/api.service';
import { Cliente, Reserva, ReservaRequest, Servicio } from '../../core/models';
import { horaCorta } from '../../core/reserva-util';
import { AdminNavComponent } from '../../shared/admin-nav.component';

interface LineaForm { idServicio: number | null; cantidad: number; precioUnitario: number | null; }

/**
 * Registrar / editar una reserva (flujograma To Be, carril de la administradora):
 * 1) buscar o registrar al cliente  2) elegir servicios  3) guardar en la agenda.
 */
@Component({
  selector: 'app-reserva-form',
  standalone: true,
  imports: [FormsModule, RouterLink, DecimalPipe, AdminNavComponent],
  templateUrl: './reserva-form.component.html',
  styleUrl: './reserva-form.component.css',
})
export class ReservaFormComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  error = signal('');
  guardando = signal(false);

  idReserva: number | null = null;          // null = reserva nueva
  clienteEdicion = '';                      // nombre del cliente al editar (no se cambia)

  // --- cliente
  modoCliente: 'existente' | 'nuevo' = 'existente';
  busqueda = '';
  clientes: Cliente[] = [];
  idCliente: number | null = null;
  nuevo = { nombres: '', apellidos: '', telefono: '', correo: '' };

  // --- cita
  servicios: Servicio[] = [];
  lineas: LineaForm[] = [{ idServicio: null, cantidad: 1, precioUnitario: null }];
  fechaCita = '';
  horaInicio = '';
  horaFin = '';
  finManual = false;                        // true si la hora de fin se escribió a mano
  origen = 'whatsapp';
  estado = 'confirmada';
  observaciones = '';
  hoy = new Date().toLocaleDateString('en-CA');   // yyyy-MM-dd (para el min del calendario)

  get esNueva() { return this.idReserva === null; }

  ngOnInit() {
    this.api.listarClientes().subscribe(c => this.clientes = c.filter(x => x.activo));
    this.api.listarServicios().subscribe(s => this.servicios = s);

    const cliente = this.route.snapshot.queryParamMap.get('cliente');   // viene de la lista de clientes
    if (cliente) this.idCliente = +cliente;

    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.idReserva = +id;
      this.api.obtenerReserva(+id).subscribe({
        next: d => this.cargar(d.reserva),
        error: () => this.router.navigate(['/admin/reservas']),
      });
    }
  }

  private cargar(r: Reserva) {
    this.clienteEdicion = `${r.cliente} (${r.telefono})`;
    this.fechaCita = r.fechaCita;
    this.horaInicio = horaCorta(r.horaInicio);
    this.horaFin = horaCorta(r.horaFin);
    this.finManual = true;
    this.origen = r.origen;
    this.estado = r.estado;
    this.observaciones = r.observaciones ?? '';
    this.lineas = r.servicios.map(s => ({ idServicio: s.idServicio, cantidad: s.cantidad, precioUnitario: s.precioUnitario }));
  }

  // ---------- cliente
  get clientesFiltrados(): Cliente[] {
    const t = this.busqueda.trim().toLowerCase();
    if (!t) return this.clientes;
    return this.clientes.filter(c => `${c.nombres} ${c.apellidos ?? ''} ${c.telefono}`.toLowerCase().includes(t));
  }

  // ---------- servicios
  servicio(id: number | null): Servicio | null {
    return this.servicios.find(s => s.idServicio === id) ?? null;
  }

  alElegir(l: LineaForm, id: number | null) {
    l.idServicio = id;
    const s = this.servicio(id);
    l.precioUnitario = s ? (s.precio ?? s.precioDesde ?? null) : null;
    this.recalcularFin();
  }

  esRango(l: LineaForm): boolean {
    const s = this.servicio(l.idServicio);
    return !!s && s.precio == null && s.precioDesde != null;
  }

  rangoTexto(l: LineaForm): string {
    const s = this.servicio(l.idServicio);
    return s ? `S/ ${s.precioDesde} - ${s.precioHasta}` : '';
  }

  agregarLinea() { this.lineas.push({ idServicio: null, cantidad: 1, precioUnitario: null }); }

  quitarLinea(i: number) {
    if (this.lineas.length > 1) this.lineas.splice(i, 1);
    this.recalcularFin();
  }

  get minutosTotales(): number {
    return this.lineas.reduce((t, l) => {
      if (l.idServicio === null) return t;
      return t + (this.servicio(l.idServicio)?.duracionMinutos ?? 60) * (l.cantidad || 1);
    }, 0);
  }

  get total(): number {
    return this.lineas.reduce((t, l) => t + (l.precioUnitario ?? 0) * (l.cantidad || 1), 0);
  }

  /** Hora de fin sugerida = inicio + duración de los servicios (se puede corregir a mano). */
  recalcularFin() {
    if (this.finManual || !this.horaInicio || this.minutosTotales === 0) return;
    const [h, m] = this.horaInicio.split(':').map(Number);
    const fin = h * 60 + m + this.minutosTotales;
    if (fin >= 24 * 60) { this.horaFin = ''; return; }
    this.horaFin = `${String(Math.floor(fin / 60)).padStart(2, '0')}:${String(fin % 60).padStart(2, '0')}`;
  }

  autoFin() { this.finManual = false; this.recalcularFin(); }

  // ---------- guardar
  guardar() {
    if (this.guardando()) return;
    const req: ReservaRequest = {
      idCliente: this.modoCliente === 'existente' ? this.idCliente : null,
      clienteNuevo: this.modoCliente === 'nuevo'
        ? {
            nombres: this.nuevo.nombres,
            apellidos: this.nuevo.apellidos || null,
            telefono: this.nuevo.telefono,
            correo: this.nuevo.correo || null,
          }
        : null,
      fechaCita: this.fechaCita,
      horaInicio: this.horaInicio,
      horaFin: this.horaFin || null,
      origen: this.origen,
      estado: this.estado,
      observaciones: this.observaciones.trim() || null,
      servicios: this.lineas
        .filter(l => l.idServicio !== null)
        .map(l => ({ idServicio: l.idServicio as number, cantidad: l.cantidad || 1, precioUnitario: l.precioUnitario })),
    };

    this.guardando.set(true);
    this.error.set('');
    const llamada = this.idReserva === null
      ? this.api.crearReserva(req)
      : this.api.actualizarReserva(this.idReserva, req);
    llamada.subscribe({
      next: r => this.router.navigate(['/admin/reservas'], { state: { mensaje: r.mensaje } }),
      error: e => { this.guardando.set(false); this.error.set(mensajeError(e)); },   // el formulario conserva lo digitado
    });
  }
}
