import { Servicio } from './models';

/** "S/ 120.00" o, si el precio es variable, "S/ 160 - 180". */
export function precioTexto(s: Servicio): string {
  if (s.precio !== null && s.precio !== undefined) return `S/ ${Number(s.precio).toFixed(2)}`;
  if (s.precioDesde != null && s.precioHasta != null) return `S/ ${Number(s.precioDesde)} - ${Number(s.precioHasta)}`;
  return '';
}

/** Número oficial de WhatsApp del negocio: todos los enlaces de la web van a este chat. */
export const WHATSAPP_NUMERO = '15556386361';
export const WHATSAPP_VISIBLE = '+1 (555) 638-6361';

/**
 * Link de WhatsApp con el mensaje ya armado (flujograma To Be: "Presionar consultar WhatsApp").
 * El mensaje incluye el/los servicios elegidos y su precio, para que el negocio sepa que le interesa a la clienta.
 */
export function linkWhatsApp(_numero: string | null, servicios: Servicio[] = []): string {
  let texto: string;
  if (servicios.length === 0) {
    texto = 'Hola, quisiera información y reservar una cita en Alana Spa.';
  } else if (servicios.length === 1) {
    const s = servicios[0];
    texto = `Hola, estoy interesado(a) en el servicio ${s.nombre} (${precioTexto(s)}) que vi en la página de Alana Spa. Quisiera más información y consultar disponibilidad.`;
  } else {
    texto = [
      'Hola, estoy interesado(a) en estos servicios que vi en la página de Alana Spa:',
      ...servicios.map(s => `- ${s.nombre} (${precioTexto(s)})`),
      'Quisiera más información y consultar disponibilidad.',
    ].join('\n');
  }
  return `https://wa.me/${WHATSAPP_NUMERO}?text=${encodeURIComponent(texto)}`;
}
