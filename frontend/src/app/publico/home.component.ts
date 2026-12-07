import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl, Title } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Horario, Negocio } from '../core/models';
import { horaCorta } from '../core/reserva-util';
import { NavbarComponent } from '../shared/navbar.component';
import { WHATSAPP_VISIBLE, linkWhatsApp } from '../core/whatsapp';

const DIAS = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink, NavbarComponent],
  templateUrl: './home.component.html',
  styleUrl: './home.component.css',
})
export class HomeComponent implements OnInit {
  private api = inject(ApiService);
  private title = inject(Title);
  private sanitizer = inject(DomSanitizer);

  negocio = signal<Negocio | null>(null);
  whatsapp = signal<string | null>(null);
  telefono = WHATSAPP_VISIBLE;
  horarios = signal<Horario[]>([]);

  // Horario del pie de página, agrupado: "Lunes a Jueves: 10:00 – 19:00 (descanso 13:00–15:00)"
  horariosTexto = computed(() => {
    const grupos: { dias: string[]; ultimo: number; texto: string }[] = [];
    for (const h of this.horarios()) {
      const idx = DIAS.indexOf(h.diaSemana);
      const texto = `${horaCorta(h.horaInicio)} – ${horaCorta(h.horaFin)}`
        + (h.descansoInicio && h.descansoFin ? ` (descanso ${horaCorta(h.descansoInicio)}–${horaCorta(h.descansoFin)})` : '');
      const g = grupos[grupos.length - 1];
      if (g && g.texto === texto && idx === g.ultimo + 1) { g.dias.push(h.diaSemana); g.ultimo = idx; }
      else grupos.push({ dias: [h.diaSemana], ultimo: idx, texto });
    }
    return grupos.map(g => ({
      dias: g.dias.length > 1 ? `${g.dias[0]} a ${g.dias[g.dias.length - 1]}` : g.dias[0],
      texto: g.texto,
    }));
  });

  // Mapa de Google Maps (sin API key) a partir de la dirección del negocio
  mapaUrl = computed<SafeResourceUrl | null>(() => {
    const n = this.negocio();
    if (!n?.direccion) return null;
    const consulta = [n.direccion, n.distrito, 'Lima, Perú'].filter(Boolean).join(', ');
    const url = `https://www.google.com/maps?q=${encodeURIComponent(consulta)}&output=embed`;
    return this.sanitizer.bypassSecurityTrustResourceUrl(url);
  });

  ngOnInit() {
    this.api.negocio().subscribe(r => {
      this.negocio.set(r.negocio);
      this.whatsapp.set(r.whatsapp);
      if (r.negocio) this.title.setTitle(r.negocio.nombre);
    });
    this.api.horarios().subscribe({ next: h => this.horarios.set(h), error: () => {} });
  }

  // El cierre de toda consulta es WhatsApp, con el servicio y su precio ya escritos (HU05)
  linkGeneral(): string { return linkWhatsApp(this.whatsapp(), []); }
}