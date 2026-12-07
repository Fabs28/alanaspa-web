import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { mensajeError } from '../core/api.service';

/** Registro de clienta: crea la cuenta y su ficha en "Clientes" del panel. */
@Component({
  selector: 'app-registro',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './registro.component.html',
  // Comparte el diseño del login y añade solo lo propio del registro
  styleUrls: ['./login.component.css', './registro.component.css'],
})
export class RegistroComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  nombres = ''; apellidos = ''; telefono = ''; correo = ''; password = '';
  verPassword = signal(false);
  mensaje = signal(''); cargando = signal(false); exito = signal(false);

  toggleVerPassword() { this.verPassword.update(v => !v); }

  // Solo visual: 0 (vacía) a 4 (fuerte). La regla real (8 a 72 caracteres) la valida el backend.
  get fuerza(): number {
    const p = this.password;
    if (!p) return 0;
    if (p.length < 8) return 1;
    const extras = [/[a-z]/.test(p) && /[A-Z]/.test(p), /\d/.test(p), /[^A-Za-z0-9]/.test(p)];
    return Math.min(4, 1 + extras.filter(Boolean).length);
  }
  get fuerzaTexto(): string { return ['', 'Débil', 'Regular', 'Buena', 'Fuerte'][this.fuerza]; }

  registrar() {
    if (this.cargando()) return;
    this.cargando.set(true); this.mensaje.set(''); this.exito.set(false);
    this.auth.registro({
      nombres: this.nombres, apellidos: this.apellidos || null, telefono: this.telefono,
      correo: this.correo, password: this.password,
    }).subscribe({
      next: () => {
        this.exito.set(true);
        this.mensaje.set('Cuenta creada. Te llevamos al inicio de sesión…');
        setTimeout(() => this.router.navigateByUrl('/login'), 1500);
      },
      error: e => { this.cargando.set(false); this.mensaje.set(mensajeError(e)); },
    });
  }
}
