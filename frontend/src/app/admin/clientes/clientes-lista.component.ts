import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../../core/api.service';
import { Cliente, Mensaje } from '../../core/models';
import { AdminNavComponent } from '../../shared/admin-nav.component';

@Component({
  selector: 'app-clientes-lista',
  standalone: true,
  imports: [RouterLink, AdminNavComponent],
  templateUrl: './clientes-lista.component.html',
  styleUrl: './clientes-lista.component.css',
})
export class ClientesListaComponent implements OnInit {
  private api = inject(ApiService);

  clientes = signal<Cliente[]>([]);
  mensaje = signal<string>(history.state?.mensaje ?? '');   // viene de cliente-form al guardar
  error = signal('');

  ngOnInit() { this.cargar(); }

  cargar() {
    this.api.listarClientes().subscribe(c => this.clientes.set(c));
  }

  // DELETE logico: activar / desactivar
  cambiarEstado(c: Cliente) {
    this.api.cambiarEstadoCliente(c.idCliente!).subscribe({
      next: r => this.tras(r),
      error: e => this.fallo(e),
    });
  }

  // DELETE fisico
  eliminar(c: Cliente) {
    if (!confirm('¿Eliminar este cliente definitivamente?')) return;
    this.api.eliminarCliente(c.idCliente!).subscribe({
      next: r => this.tras(r),
      error: e => this.fallo(e),
    });
  }

  private tras(r: Mensaje) { this.mensaje.set(r.mensaje); this.error.set(''); this.cargar(); }
  private fallo(e: unknown) { this.error.set(mensajeError(e)); this.mensaje.set(''); }
}
