import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { mensajeError } from '../core/api.service';

/** Paso 1 de la recuperación: la clienta escribe su correo y le enviamos un enlace. */
@Component({
  selector: 'app-recuperar',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
<main class="registro"><form #f="ngForm" (ngSubmit)="enviar()">
  <h1>Recuperar contraseña</h1>
  <p>Escribe el correo de tu cuenta y te enviaremos un enlace para crear una nueva contraseña.</p>
  <label>Correo electrónico<input type="email" name="correo" [(ngModel)]="correo" required autocomplete="email"></label>
  <p role="alert" [class.ok]="exito()">{{ mensaje() }}</p>
  <button type="submit" [disabled]="cargando() || f.invalid">{{ cargando() ? 'Enviando...' : 'Enviar enlace' }}</button>
  <p><a routerLink="/login">Volver al inicio de sesión</a></p>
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
export class RecuperarComponent {
  private auth = inject(AuthService);
  correo = ''; mensaje = signal(''); cargando = signal(false); exito = signal(false);

  enviar() {
    this.cargando.set(true); this.mensaje.set(''); this.exito.set(false);
    this.auth.recuperar(this.correo).subscribe({
      next: r => { this.cargando.set(false); this.exito.set(true); this.mensaje.set(r.mensaje); },
      error: e => { this.cargando.set(false); this.mensaje.set(mensajeError(e)); },
    });
  }
}
