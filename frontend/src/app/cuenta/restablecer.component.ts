import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { mensajeError } from '../core/api.service';

/** Paso 2: llega desde el enlace del correo (/restablecer?token=...) y guarda la nueva contraseña. */
@Component({
  selector: 'app-restablecer',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
<main class="registro"><form #f="ngForm" (ngSubmit)="guardar()">
  <h1>Nueva contraseña</h1>
  <label>Contraseña (mínimo 8 caracteres)<input type="password" name="p1" [(ngModel)]="p1" minlength="8" required autocomplete="new-password"></label>
  <label>Repite la contraseña<input type="password" name="p2" [(ngModel)]="p2" required autocomplete="new-password"></label>
  <p role="alert" [class.ok]="exito()">{{ mensaje() }}</p>
  <button type="submit" [disabled]="cargando() || exito() || f.invalid">{{ cargando() ? 'Guardando...' : 'Guardar contraseña' }}</button>
  <p><a routerLink="/recuperar">Solicitar otro enlace</a></p>
</form></main>`,
  styles: [`
    .registro{min-height:100vh;display:grid;place-items:center;background:#f9eff2;font-family:Arial}
    .registro form{background:white;padding:35px;border-radius:15px;max-width:480px;width:90%;box-shadow:0 3px 20px #0001}
    .registro label{display:block;margin:14px 0}
    .registro input{display:block;width:100%;box-sizing:border-box;padding:12px;margin-top:7px}
    .registro button{background:#aa6377;color:white;border:0;padding:12px 20px;cursor:pointer;margin-bottom:14px}
    .registro button:disabled{opacity:.6;cursor:default}
    [role=alert]{color:#b23a48;min-height:1.2em}[role=alert].ok{color:#2f7a4a}`],
})
export class RestablecerComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private token = inject(ActivatedRoute).snapshot.queryParamMap.get('token') ?? '';
  p1 = ''; p2 = ''; mensaje = signal(''); cargando = signal(false); exito = signal(false);

  guardar() {
    if (!this.token) { this.mensaje.set('El enlace no es válido. Solicita uno nuevo.'); return; }
    if (this.p1 !== this.p2) { this.mensaje.set('Las contraseñas no coinciden.'); return; }
    this.cargando.set(true); this.mensaje.set('');
    this.auth.restablecer(this.token, this.p1).subscribe({
      next: r => {
        this.cargando.set(false); this.exito.set(true); this.mensaje.set(r.mensaje);
        setTimeout(() => this.router.navigateByUrl('/login'), 1500);
      },
      error: e => { this.cargando.set(false); this.mensaje.set(mensajeError(e)); },
    });
  }
}
