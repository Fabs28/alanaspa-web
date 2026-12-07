import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../../core/api.service';
import { Mensaje, Servicio } from '../../core/models';
import { AdminNavComponent } from '../../shared/admin-nav.component';

@Component({
  selector: 'app-servicios-lista',
  standalone: true,
  imports: [RouterLink, DecimalPipe, AdminNavComponent],
  templateUrl: './servicios-lista.component.html',
  styleUrl: './servicios-lista.component.css',
})
export class ServiciosListaComponent implements OnInit {
  private api = inject(ApiService);

  servicios = signal<Servicio[]>([]);
  mensaje = signal<string>(history.state?.mensaje ?? '');   // viene de servicio-form al guardar
  error = signal('');

  ngOnInit() { this.cargar(); }

  cargar() {
    this.api.listarServicios().subscribe(s => this.servicios.set(s));
  }

  // DELETE logico: activar / desactivar
  cambiarEstado(s: Servicio) {
    this.api.cambiarEstadoServicio(s.idServicio!).subscribe({
      next: r => this.tras(r),
      error: e => this.fallo(e),
    });
  }

  // DELETE fisico
  eliminar(s: Servicio) {
    if (!confirm('¿Eliminar este servicio definitivamente?')) return;
    this.api.eliminarServicio(s.idServicio!).subscribe({
      next: r => this.tras(r),
      error: e => this.fallo(e),
    });
  }

  private tras(r: Mensaje) { this.mensaje.set(r.mensaje); this.error.set(''); this.cargar(); }
  private fallo(e: unknown) { this.error.set(mensajeError(e)); this.mensaje.set(''); }
}
