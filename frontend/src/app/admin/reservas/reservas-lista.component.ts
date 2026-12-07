import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../../core/api.service';
import { EstadoReserva, Reserva } from '../../core/models';
import { esEditable, etiquetaEstado, fechaCorta, horaCorta } from '../../core/reserva-util';
import { AdminNavComponent } from '../../shared/admin-nav.component';

/** Agenda: todas las reservas, con filtros y cambio de estado (HU14). */
@Component({
  selector: 'app-reservas-lista',
  standalone: true,
  imports: [RouterLink, FormsModule, DecimalPipe, AdminNavComponent],
  templateUrl: './reservas-lista.component.html',
  styleUrl: './reservas-lista.component.css',
})
export class ReservasListaComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);

  reservas = signal<Reserva[]>([]);
  mensaje = signal<string>(history.state?.mensaje ?? '');   // viene de reserva-form al guardar
  error = signal('');
  filtroTexto = signal('');
  filtroFecha = signal('');
  filtroEstado = signal('');
  idCliente: number | null = null;                          // ?cliente=ID (desde la lista de clientes)

  etiqueta = etiquetaEstado;
  fecha = fechaCorta;
  hh = horaCorta;
  editable = (r: Reserva) => esEditable(r.estado);

  filtradas = computed(() => {
    const estado = this.filtroEstado();
    const fecha = this.filtroFecha();
    const texto = this.filtroTexto().trim().toLowerCase();
    return this.reservas().filter(r =>
      (!estado || r.estado === estado) &&
      (!fecha || r.fechaCita === fecha) &&
      (!texto || `${r.cliente} ${r.telefono}`.toLowerCase().includes(texto)));
  });

  nombreCliente = computed(() => (this.idCliente && this.reservas().length ? this.reservas()[0].cliente : ''));

  ngOnInit() {
    this.route.queryParamMap.subscribe(p => {
      const c = p.get('cliente');
      this.idCliente = c ? +c : null;
      this.cargar();
    });
  }

  cargar() {
    this.api.listarReservas(this.idCliente).subscribe({
      next: r => this.reservas.set(r),
      error: e => this.error.set(mensajeError(e)),
    });
  }

  serviciosTexto(r: Reserva): string {
    return r.servicios.map(s => (s.cantidad > 1 ? `${s.nombre} ×${s.cantidad}` : s.nombre)).join(', ');
  }

  cambiar(r: Reserva, estado: EstadoReserva) {
    if ((estado === 'cancelada' || estado === 'no_asistio')
        && !confirm(`¿Marcar la reserva #${r.idReserva} como "${etiquetaEstado(estado)}"?`)) return;
    this.api.cambiarEstadoReserva(r.idReserva, estado).subscribe({
      next: m => { this.mensaje.set(m.mensaje); this.error.set(''); this.cargar(); },
      error: e => { this.error.set(mensajeError(e)); this.mensaje.set(''); },
    });
  }
}
