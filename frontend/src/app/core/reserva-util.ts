/** Funciones de formato compartidas por las pantallas de reservas y la web publica. */
const ETIQUETAS: Record<string, string> = {
  pendiente: 'Pendiente',
  confirmada: 'Confirmada',
  completada: 'Completada',
  cancelada: 'Cancelada',
  no_asistio: 'No asistió',
};

export function etiquetaEstado(e: string): string { return ETIQUETAS[e] ?? e; }

/** 2026-11-20 -> 20/11/2026 */
export function fechaCorta(f: string): string {
  const [a, m, d] = f.split('-');
  return `${d}/${m}/${a}`;
}

/** 10:00:00 -> 10:00 */
export function horaCorta(h: string | null | undefined): string { return h ? h.slice(0, 5) : ''; }

/** 2026-11-12T18:30:45 -> 12/11/2026 18:30 */
export function fechaHora(f: string): string { return `${fechaCorta(f.slice(0, 10))} ${f.slice(11, 16)}`; }

/** Solo se editan / cancelan las reservas pendientes o confirmadas. */
export function esEditable(estado: string): boolean { return estado === 'pendiente' || estado === 'confirmada'; }
