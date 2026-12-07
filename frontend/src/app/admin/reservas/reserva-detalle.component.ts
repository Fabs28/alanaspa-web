import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../../core/api.service';
import { EstadoReserva, ReservaDetalle } from '../../core/models';
import { esEditable, etiquetaEstado, fechaCorta, fechaHora, horaCorta } from '../../core/reserva-util';
import { AdminNavComponent } from '../../shared/admin-nav.component';

/** Detalle de una reserva + su historial de estados (lo escriben los triggers de MySQL). */
@Component({
  selector: 'app-reserva-detalle',
  standalone: true,
  imports: [RouterLink, DecimalPipe, AdminNavComponent],
  templateUrl: './reserva-detalle.component.html',
  styleUrl: './reserva-detalle.component.css',
})
export class ReservaDetalleComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  detalle = signal<ReservaDetalle | null>(null);
  mensaje = signal('');
  error = signal('');

  etiqueta = etiquetaEstado;
  fecha = fechaCorta;
  hh = horaCorta;
  fh = fechaHora;
  editable = esEditable;

  ngOnInit() { this.cargar(); }

  private get id(): number { return +(this.route.snapshot.paramMap.get('id') ?? 0); }

  cargar() {
    this.api.obtenerReserva(this.id).subscribe({
      next: d => this.detalle.set(d),
      error: () => this.router.navigate(['/admin/reservas']),
    });
  }

  cambiar(estado: EstadoReserva) {
    if ((estado === 'cancelada' || estado === 'no_asistio')
        && !confirm(`¿Marcar la reserva como "${etiquetaEstado(estado)}"?`)) return;
    this.api.cambiarEstadoReserva(this.id, estado).subscribe({
      next: m => { this.mensaje.set(m.mensaje); this.error.set(''); this.cargar(); },
      error: e => { this.error.set(mensajeError(e)); this.mensaje.set(''); },
    });
  }
}
