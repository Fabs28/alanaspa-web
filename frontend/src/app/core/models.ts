export interface Negocio {
  idNegocio?: number;
  nombre: string;
  direccion: string | null;
  distrito: string | null;
  telefonoWhatsapp: string | null;
  correo: string | null;
  facebook: string | null;
  activo: boolean;
}

export interface NegocioResponse {
  negocio: Negocio | null;
  whatsapp: string | null;
}

export interface Categoria {
  idCategoria: number;
  nombre?: string;
  descripcion?: string | null;
  activo?: boolean;
  servicios?: Servicio[];
}

export interface Servicio {
  idServicio?: number | null;
  categoria?: Categoria | null;
  nombre: string;
  descripcion: string | null;
  precio: number | null;
  precioDesde: number | null;
  precioHasta: number | null;
  duracionMinutos: number | null;
  activo: boolean;
}

export interface Cliente {
  idCliente?: number | null;
  nombres: string;
  apellidos: string | null;
  telefono: string;
  correo: string | null;
  activo: boolean;
  conCuenta?: boolean;   // solo lectura: tiene cuenta web con ese correo
}

export interface Mensaje {
  mensaje: string;
}

// ---------- Reservas ----------
export type EstadoReserva = 'pendiente' | 'confirmada' | 'completada' | 'cancelada' | 'no_asistio';

export interface LineaReserva {
  idServicio: number;
  nombre: string;
  cantidad: number;
  precioUnitario: number;
  subtotal: number;
}

export interface Reserva {
  idReserva: number;
  idCliente: number;
  cliente: string;
  telefono: string;
  profesional: string;
  fechaCita: string;      // yyyy-MM-dd
  horaInicio: string;     // HH:mm:ss
  horaFin: string;
  origen: string;
  estado: EstadoReserva;
  observaciones: string | null;
  total: number;
  servicios: LineaReserva[];
}

export interface CambioEstado {
  estadoAnterior: string | null;
  estadoNuevo: string;
  fechaCambio: string;
}

export interface ReservaDetalle {
  reserva: Reserva;
  historial: CambioEstado[];
}

export interface LineaRequest {
  idServicio: number;
  cantidad: number;
  precioUnitario: number | null;
}

export interface ReservaRequest {
  idCliente: number | null;
  clienteNuevo: { nombres: string; apellidos: string | null; telefono: string; correo: string | null } | null;
  fechaCita: string;
  horaInicio: string;
  horaFin: string | null;
  origen: string;
  estado: string;
  observaciones: string | null;
  servicios: LineaRequest[];
}

export interface Horario {
  diaSemana: string;
  horaInicio: string;
  horaFin: string;
  descansoInicio: string | null;
  descansoFin: string | null;
}

// ---------- Dashboard ----------
export interface ServicioTop { idServicio: number; nombre: string; cantidad: number; monto: number; }
export interface ClienteTop { idCliente: number; nombre: string; telefono: string; reservas: number; }
export interface DiaDashboard { fecha: string; reservas: number; completadas: number; canceladas: number; }

export interface Dashboard {
  desde: string;
  hasta: string;
  hoyFecha: string;
  resumen: {
    reservas: number; hoy: number; porConfirmar: number; completadas: number; canceladas: number;
    noAsistio: number; montoAtendido: number; montoPorAtender: number;
    clientesActivos: number; clientesConCuenta: number;
  };
  dias: DiaDashboard[];
  estados: Record<string, number>;
  origenes: Record<string, number>;
  serviciosSemana: ServicioTop[];
  serviciosHistorico: ServicioTop[];
  clientesFrecuentes: ClienteTop[];
  proximas: Reserva[];
}

export interface RegistroRequest {
  nombres: string;
  apellidos: string | null;
  telefono: string;
  correo: string;
  password: string;
}
