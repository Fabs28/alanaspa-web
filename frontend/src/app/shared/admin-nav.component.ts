import { AuthService } from '../core/auth.service';
import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

/** Barra superior del panel: fija arriba, con el mismo estilo del sitio público. */
@Component({
  selector: 'app-admin-nav',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <a class="brand" routerLink="/admin/dashboard">
        <i class="bi bi-flower1"></i> Alana Spa <span class="badge">Administración</span>
      </a>

      <nav [class.abierto]="menuAbierto()" (click)="menuAbierto.set(false)">
        <a routerLink="/admin/dashboard" routerLinkActive="activo"><i class="bi bi-speedometer2"></i> Dashboard</a>
        <a routerLink="/admin/reservas" routerLinkActive="activo"><i class="bi bi-calendar-check"></i> Reservas</a>
        <a routerLink="/admin/servicios" routerLinkActive="activo"><i class="bi bi-stars"></i> Servicios</a>
        <a routerLink="/admin/clientes" routerLinkActive="activo"><i class="bi bi-people"></i> Clientes</a>
        <a routerLink="/" class="publico"><i class="bi bi-box-arrow-up-right"></i> Ver sitio público</a>
      </nav>

      <div class="acciones">
        <button type="button" class="salir" (click)="auth.salir()"><i class="bi bi-box-arrow-right"></i> <span>Cerrar sesión</span></button>
        <button type="button" class="burger" aria-label="Menú" (click)="menuAbierto.set(!menuAbierto())">
          <i class="bi" [class.bi-list]="!menuAbierto()" [class.bi-x-lg]="menuAbierto()"></i>
        </button>
      </div>
    </header>
  `,
  styles: [`
    :host { display: block; position: sticky; top: 0; z-index: 50; font-family: 'Inter', system-ui, sans-serif; }
    .topbar {
      display: flex; align-items: center; justify-content: space-between; gap: 24px;
      padding: 12px 40px;
      background: rgba(255,255,255,.92); backdrop-filter: blur(8px);
      border-bottom: 1px solid var(--border);
    }
    .brand {
      display: flex; align-items: center; gap: 8px;
      font-family: 'Playfair Display', serif; font-size: 21px; color: var(--rose-700);
      text-decoration: none; white-space: nowrap;
    }
    .badge {
      font-family: 'Inter', sans-serif; font-size: 10px; font-weight: 600; letter-spacing: .12em; text-transform: uppercase;
      padding: 3px 9px; border-radius: 999px; background: var(--rose-100); color: var(--rose-900);
    }
    nav { display: flex; align-items: center; gap: 6px; margin-left: auto; font-size: 14px; font-weight: 500; }
    nav a {
      display: inline-flex; align-items: center; gap: 7px;
      padding: 8px 14px; border-radius: 999px; color: var(--text); text-decoration: none;
      transition: background .2s, color .2s;
    }
    nav a i { color: var(--rose-600); font-size: 15px; }
    nav a:hover { background: var(--rose-100); }
    nav a.activo { background: var(--rose-600); color: #fff; }
    nav a.activo i { color: #fff; }
    nav a.publico { color: var(--muted); }
    .acciones { display: flex; align-items: center; gap: 10px; }
    .salir {
      display: inline-flex; align-items: center; gap: 7px; cursor: pointer;
      padding: 8px 16px; border-radius: 999px; font: 500 13px 'Inter', sans-serif;
      border: 1px solid var(--rose-300); background: #fff; color: var(--rose-700);
      transition: background .2s, color .2s, border-color .2s;
    }
    .salir:hover { background: var(--rose-600); color: #fff; border-color: var(--rose-600); }
    .burger { display: none; background: none; border: 0; font-size: 26px; color: var(--rose-900); cursor: pointer; }

    @media (max-width: 1000px) {
      .topbar { padding: 12px 20px; position: relative; }
      .burger { display: block; }
      .salir span, .badge { display: none; }
      .salir { padding: 8px 12px; }
      nav {
        display: none; position: absolute; top: 100%; left: 0; right: 0; margin: 0;
        flex-direction: column; align-items: stretch; gap: 0; background: #fff;
        border-bottom: 1px solid var(--border); box-shadow: 0 12px 24px rgba(122,46,69,.08);
      }
      nav.abierto { display: flex; }
      nav a { border-radius: 0; padding: 14px 24px; border-top: 1px solid var(--border); }
    }
  `],
})
export class AdminNavComponent {
  auth = inject(AuthService);
  menuAbierto = signal(false);
}