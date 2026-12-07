import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NavbarComponent } from '../shared/navbar.component';
import { ApiService, mensajeError } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Reserva } from '../core/models';
import { esEditable, etiquetaEstado, fechaCorta, horaCorta } from '../core/reserva-util';
import { linkWhatsApp } from '../core/whatsapp';

/** Cuenta de la clienta: sus próximas citas, cancelar (HU08) e historial (HU07 y HU09). */
@Component({
  selector: 'app-mi-cuenta',
  standalone: true,
  imports: [RouterLink, DecimalPipe, NavbarComponent],
  templateUrl: './mi-cuenta.component.html',
  styleUrl: './mi-cuenta.component.css',
})
export class MiCuentaComponent implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);

  reservas = signal<Reserva[]>([]);
  cargado = signal(false);
  mensaje = signal('');
  error = signal('');
  whatsapp = signal<string | null>(null);
  nombreNegocio = signal<string | null>(null);

  etiqueta = etiquetaEstado;
  fecha = fechaCorta;
  hh = horaCorta;

  // Próximas: pendientes/confirmadas que aún no pasan, de la más cercana a la más lejana
  proximas = computed(() =>
    this.reservas().filter(r => esEditable(r.estado) && !this.pasada(r))
      .sort((a, b) => (a.fechaCita + a.horaInicio).localeCompare(b.fechaCita + b.horaInicio)));

  historial = computed(() => this.reservas().filter(r => !(esEditable(r.estado) && !this.pasada(r))));

  ngOnInit() {
    this.api.negocio().subscribe(r => { this.whatsapp.set(r.whatsapp); this.nombreNegocio.set(r.negocio?.nombre ?? null); });
    this.cargar();
  }

  cargar() {
    this.api.misReservas().subscribe({
      next: r => { this.reservas.set(r); this.cargado.set(true); },
      error: e => { this.error.set(mensajeError(e)); this.cargado.set(true); },
    });
  }

  private pasada(r: Reserva): boolean {
    return new Date(`${r.fechaCita}T${r.horaInicio}`).getTime() <= Date.now();
  }

  linkNueva(): string { return linkWhatsApp(this.whatsapp(), []); }

  serviciosTexto(r: Reserva): string {
    return r.servicios.map(s => (s.cantidad > 1 ? `${s.nombre} ×${s.cantidad}` : s.nombre)).join(', ');
  }

  cancelar(r: Reserva) {
    if (!confirm('¿Seguro que quieres cancelar esta cita?')) return;
    this.api.cancelarMiReserva(r.idReserva).subscribe({
      next: m => { this.mensaje.set(m.mensaje); this.error.set(''); this.cargar(); },
      error: e => { this.error.set(mensajeError(e)); this.mensaje.set(''); },
    });
  }
}
