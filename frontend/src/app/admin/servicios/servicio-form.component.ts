import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../../core/api.service';
import { Categoria, Servicio } from '../../core/models';
import { AdminNavComponent } from '../../shared/admin-nav.component';

@Component({
  selector: 'app-servicio-form',
  standalone: true,
  imports: [FormsModule, RouterLink, AdminNavComponent],
  templateUrl: './servicio-form.component.html',
  styleUrl: './servicio-form.component.css',
})
export class ServicioFormComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  categorias = signal<Categoria[]>([]);
  error = signal('');
  idCategoria: number | null = null;

  // NUEVO: activo = true por defecto
  servicio: Servicio = {
    nombre: '', descripcion: null, precio: null, precioDesde: null,
    precioHasta: null, duracionMinutos: null, activo: true,
  };

  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id');

    this.api.categoriasActivas().subscribe(cats => {
      this.categorias.set(cats);
      if (this.idCategoria === null && cats.length) this.idCategoria = cats[0].idCategoria;
    });

    // UPDATE: cargar el servicio a editar
    if (id) {
      this.api.obtenerServicio(+id).subscribe({
        next: s => { this.servicio = s; this.idCategoria = s.categoria?.idCategoria ?? this.idCategoria; },
        error: e => { this.router.navigate(['/admin/servicios']); },
      });
    }
  }

  get esNuevo() { return !this.servicio.idServicio; }

  // CREATE + UPDATE
  guardar() {
    this.servicio.categoria = this.idCategoria === null ? null : { idCategoria: this.idCategoria };
    this.api.guardarServicio(this.servicio).subscribe({
      next: r => this.router.navigate(['/admin/servicios'], { state: { mensaje: r.mensaje } }),
      error: e => this.error.set(mensajeError(e)),
    });
  }
}
