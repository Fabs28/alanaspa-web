import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Categoria, Negocio, Servicio } from '../core/models';
import { NavbarComponent } from '../shared/navbar.component';
import { linkWhatsApp } from '../core/whatsapp';

@Component({
  selector: 'app-servicios',
  standalone: true,
  imports: [RouterLink, DecimalPipe, NavbarComponent],
  templateUrl: './servicios.component.html',
  styleUrl: './servicios.component.css',
})
export class ServiciosComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);

  negocio = signal<Negocio | null>(null);
  whatsapp = signal<string | null>(null);
  categorias = signal<Categoria[]>([]);
  cargado = signal(false);

  // Solo categorías que tengan al menos un servicio activo
  categoriasVisibles = computed(() =>
    this.categorias()
      .map(c => ({ ...c, servicios: (c.servicios ?? []).filter(s => s.activo) }))
      .filter(c => c.servicios.length > 0));

  // Filtro por categoría: null = "Todos". Los botones usan categoriasVisibles (todas),
  // la pantalla pinta categoriasMostradas (solo la elegida).
  categoriaActiva = signal<number | null>(null);
  categoriasMostradas = computed(() => {
    const id = this.categoriaActiva();
    const todas = this.categoriasVisibles();
    return id === null ? todas : todas.filter(c => c.idCategoria === id);
  });

  // Servicios que la visitante marcó para consultarlos todos juntos por WhatsApp
  seleccionIds = signal<number[]>([]);
  seleccionados = computed(() => {
    const ids = this.seleccionIds();
    return this.categorias()
      .flatMap(c => c.servicios ?? [])
      .filter(s => s.activo && ids.includes(s.idServicio as number));
  });
  linkSeleccion = computed(() => linkWhatsApp(this.whatsapp(), this.seleccionados()));

  // Total estimado: si algún servicio tiene precio variable se toma el mínimo ("desde S/ X")
  totalEstimado = computed(() => this.seleccionados().reduce((t, s) => t + Number(s.precio ?? s.precioDesde ?? 0), 0));
  hayPrecioVariable = computed(() => this.seleccionados().some(s => s.precio === null || s.precio === undefined));

  ngOnInit() {
    this.api.negocio().subscribe(r => {
      this.negocio.set(r.negocio);
      this.whatsapp.set(r.whatsapp);
    });
    this.api.categoriasPublicas().subscribe({
      next: c => {
        this.categorias.set(c);
        // Permite abrir /servicios?cat=3 ya filtrado
        const q = Number(this.route.snapshot.queryParamMap.get('cat'));
        if (q && c.some(x => x.idCategoria === q)) this.categoriaActiva.set(q);
        this.cargado.set(true);
      },
      error: () => this.cargado.set(true),
    });
  }

  linkGeneral(): string { return linkWhatsApp(this.whatsapp(), []); }

  // Botón "Consultar por WhatsApp" de un servicio, con mensaje prellenado (HU05)
  linkWa(s: Servicio): string {
    return linkWhatsApp(this.whatsapp(), [s]);
  }

  estaSeleccionado(s: Servicio): boolean {
    return this.seleccionIds().includes(s.idServicio as number);
  }

  alternar(s: Servicio) {
    const id = s.idServicio as number;
    this.seleccionIds.update(l => (l.includes(id) ? l.filter(x => x !== id) : [...l, id]));
  }

  limpiar() { this.seleccionIds.set([]); }

  filtrar(cat: Categoria | null) {
    this.categoriaActiva.set(cat ? cat.idCategoria : null);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  // Ícono según el nombre de la categoría (si no coincide, uno genérico)
  icono(cat: Categoria): string {
    const n = (cat.nombre ?? '').toLowerCase();
    if (n.includes('enzima')) return 'bi-droplet-half';
    if (n.includes('vitamina')) return 'bi-brightness-high';
    if (n.includes('cóctel') || n.includes('coctel')) return 'bi-cup-straw';
    if (n.includes('masaje')) return 'bi-flower2';
    if (n.includes('facial') || n.includes('piel')) return 'bi-emoji-smile';
    if (n.includes('uña') || n.includes('mani') || n.includes('pedi')) return 'bi-brush';
    return 'bi-stars';
  }
}