import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../core/api.service';
import { Dashboard, ServicioTop } from '../core/models';
import { etiquetaEstado, fechaCorta, horaCorta } from '../core/reserva-util';
import { AdminNavComponent } from '../shared/admin-nav.component';

const DIAS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];
const ORIGEN: Record<string, string> = { whatsapp: 'WhatsApp', web: 'Web', presencial: 'Presencial' };

/** Dashboard del panel (HU15): la semana de un vistazo + servicios más pedidos. */
@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, DecimalPipe, AdminNavComponent],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css',
})
export class DashboardComponent implements OnInit {
  private api = inject(ApiService);

  datos = signal<Dashboard | null>(null);
  error = signal('');
  verHistorico = signal(false);   // servicios: esta semana / desde siempre

  etiqueta = etiquetaEstado;
  fecha = fechaCorta;
  hh = horaCorta;
  diaCorto = (i: number) => DIAS[i];
  origenTexto = (o: string) => ORIGEN[o] ?? o;

  esSemanaActual = computed(() => {
    const d = this.datos();
    return !!d && d.hoyFecha >= d.desde && d.hoyFecha <= d.hasta;
  });

  // Escala de las barras por día (mínimo 1 para no dividir entre 0)
  maxDia = computed(() => Math.max(1, ...(this.datos()?.dias.map(x => x.reservas + x.canceladas) ?? [0])));

  servicios = computed<ServicioTop[]>(() => {
    const d = this.datos();
    if (!d) return [];
    return this.verHistorico() ? d.serviciosHistorico : d.serviciosSemana;
  });
  maxServicio = computed(() => Math.max(1, ...this.servicios().map(s => s.cantidad)));

  totalEstados = computed(() => {
    const e = this.datos()?.estados ?? {};
    return Object.values(e).reduce((a, b) => a + b, 0);
  });
  estadosLista = computed(() => Object.entries(this.datos()?.estados ?? {}).map(([k, v]) => ({ k, v })));
  origenesLista = computed(() => Object.entries(this.datos()?.origenes ?? {}).map(([k, v]) => ({ k, v })));
  totalOrigenes = computed(() => this.origenesLista().reduce((a, b) => a + b.v, 0));

  ngOnInit() { this.cargar(null); }

  cargar(fecha: string | null) {
    this.error.set('');
    this.api.dashboard(fecha).subscribe({
      next: d => this.datos.set(d),
      error: e => this.error.set(mensajeError(e)),
    });
  }

  /** Mueve la semana: -1 anterior, +1 siguiente, 0 actual */
  semana(delta: number) {
    const d = this.datos();
    if (!d || delta === 0) { this.cargar(null); return; }
    const base = new Date(`${d.desde}T12:00:00`);
    base.setDate(base.getDate() + delta * 7);
    this.cargar(base.toISOString().slice(0, 10));
  }

  pct(v: number, total: number): number { return total ? Math.round((v / total) * 100) : 0; }

  serviciosTexto(nombres: { nombre: string; cantidad: number }[]): string {
    return nombres.map(s => (s.cantidad > 1 ? `${s.nombre} ×${s.cantidad}` : s.nombre)).join(', ');
  }
}
