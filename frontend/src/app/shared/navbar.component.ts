import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../core/auth.service';

/** Barra superior compartida (landing y servicios). Siempre visible al hacer scroll. */
@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <a class="brand" routerLink="/"><i class="bi bi-flower1"></i> {{ nombre() }}</a>

      <nav class="topbar__nav" [class.abierto]="menuAbierto()" (click)="menuAbierto.set(false)">
        <a routerLink="/" routerLinkActive="activo" [routerLinkActiveOptions]="{ exact: true }">Inicio</a>
        <a routerLink="/servicios" routerLinkActive="activo">Servicios</a>
        <a routerLink="/" fragment="nosotros">Nosotros</a>
        <a routerLink="/" fragment="contacto">Contacto</a>
        <!-- Solo en celular: en pantallas chicas los accesos de cuenta viven dentro del menú -->
        @if (auth.perfil) {
          <a class="solo-movil" [routerLink]="rutaCuenta()"><i class="bi bi-person"></i> {{ auth.perfil.rol === 'ADMIN' ? 'Panel de administración' : 'Mi cuenta' }}</a>
          <a class="solo-movil" href="javascript:void(0)" (click)="auth.salir()"><i class="bi bi-box-arrow-right"></i> Cerrar sesión</a>
        } @else {
          <a class="solo-movil" routerLink="/login"><i class="bi bi-person"></i> Iniciar sesión</a>
        }
      </nav>

      <div class="topbar__actions">
        @if (auth.perfil) {
          <a class="topbar__login" [routerLink]="rutaCuenta()"><i class="bi bi-person"></i> {{ auth.perfil.rol === 'ADMIN' ? 'Panel' : 'Mi cuenta' }}</a>
          <button type="button" class="topbar__logout" (click)="auth.salir()" title="Cerrar sesión" aria-label="Cerrar sesión"><i class="bi bi-box-arrow-right"></i></button>
        } @else {
          <a class="topbar__login" routerLink="/login"><i class="bi bi-person"></i> Iniciar sesión</a>
        }
        <a class="btn" [href]="whatsappLink()" target="_blank" rel="noopener"><i class="bi bi-whatsapp"></i> <span>Reservar por WhatsApp</span></a>
        <button type="button" class="topbar__burger" aria-label="Menú" (click)="menuAbierto.set(!menuAbierto())">
          <i class="bi" [class.bi-list]="!menuAbierto()" [class.bi-x-lg]="menuAbierto()"></i>
        </button>
      </div>
    </header>
  `,
  styles: [`
    :host { display: block; position: sticky; top: 0; z-index: 50; }
    .topbar {
      display: flex; align-items: center; justify-content: space-between; gap: 24px;
      padding: 14px 48px;
      background: rgba(255,255,255,.92);
      backdrop-filter: blur(8px);
      border-bottom: 1px solid var(--border);
    }
    .brand {
      font-family: 'Playfair Display', serif;
      font-size: 22px; color: var(--rose-700);
      display: flex; align-items: center; gap: 8px;
    }
    .topbar__nav { display: flex; gap: 32px; font-size: 14px; font-weight: 500; }
    .topbar__nav a { position: relative; padding: 4px 0; transition: color .2s; }
    .topbar__nav a:hover, .topbar__nav a.activo { color: var(--rose-700); }
    .topbar__nav a.activo::after {
      content: ''; position: absolute; left: 0; right: 0; bottom: -2px; height: 2px;
      background: var(--rose-600); border-radius: 2px;
    }
    .topbar__actions { display: flex; align-items: center; gap: 18px; font-size: 13px; }
    .topbar__login { display: flex; align-items: center; gap: 6px; }
    .topbar__login:hover { color: var(--rose-700); }
    .topbar__logout { background: none; border: 0; cursor: pointer; font-size: 17px; color: var(--rose-700); display: flex; padding: 4px; }
    .topbar__logout:hover { color: var(--rose-900); }
    .solo-movil { display: none; }
    .btn {
      display: inline-flex; align-items: center; gap: 8px;
      padding: 9px 18px; border-radius: 8px; font-size: 13px; font-weight: 500;
      background: var(--rose-600); color: #fff;
      transition: background .2s, transform .15s;
    }
    .btn:hover { background: var(--rose-900); transform: translateY(-1px); }
    .topbar__burger { display: none; background: none; border: 0; font-size: 26px; color: var(--rose-900); cursor: pointer; }

    @media (max-width: 900px) {
      .topbar { padding: 12px 20px; position: relative; }
      .topbar__burger { display: block; }
      .topbar__login, .topbar__logout, .btn span { display: none; }
      .topbar__nav a.solo-movil { display: flex; align-items: center; gap: 8px; color: var(--rose-700); font-weight: 600; }
      .btn { padding: 8px 12px; }
      .topbar__nav {
        display: none; position: absolute; top: 100%; left: 0; right: 0;
        flex-direction: column; gap: 0; background: #fff;
        border-bottom: 1px solid var(--border); box-shadow: 0 12px 24px rgba(122,46,69,.08);
      }
      .topbar__nav.abierto { display: flex; }
      .topbar__nav a { padding: 14px 24px; border-top: 1px solid var(--border); }
      .topbar__nav a.activo::after { display: none; }
    }
  `],
})
export class NavbarComponent implements OnInit {
  auth = inject(AuthService);

  nombre = input<string | null | undefined>('Alana Beauty Studio');
  whatsappLink = input<string>('#');
  menuAbierto = signal(false);

  // Solo para saber si hay sesión (cambia "Iniciar sesión" por "Mi cuenta")
  ngOnInit() { this.auth.me().subscribe({ error: () => {} }); }

  rutaCuenta(): string { return this.auth.perfil?.rol === 'ADMIN' ? '/admin/reservas' : '/mi-cuenta'; }
}