import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../../core/api.service';
import { Cliente } from '../../core/models';
import { AdminNavComponent } from '../../shared/admin-nav.component';

@Component({
  selector: 'app-cliente-form',
  standalone: true,
  imports: [FormsModule, RouterLink, AdminNavComponent],
  templateUrl: './cliente-form.component.html',
  styleUrl: './cliente-form.component.css',
})
export class ClienteFormComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  error = signal('');

  // NUEVO: activo = true por defecto
  cliente: Cliente = { nombres: '', apellidos: null, telefono: '', correo: null, activo: true };

  ngOnInit() {
    // UPDATE: cargar el cliente a editar
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.api.obtenerCliente(+id).subscribe({
        next: c => this.cliente = c,
        error: () => this.router.navigate(['/admin/clientes']),
      });
    }
  }

  get esNuevo() { return !this.cliente.idCliente; }

  // CREATE + UPDATE
  guardar() {
    this.api.guardarCliente(this.cliente).subscribe({
      next: r => this.router.navigate(['/admin/clientes'], { state: { mensaje: r.mensaje } }),
      error: e => this.error.set(mensajeError(e)),   // el formulario conserva lo digitado
    });
  }
}
