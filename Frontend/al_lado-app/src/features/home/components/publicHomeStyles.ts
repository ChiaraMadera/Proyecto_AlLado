/*
 * Clases de los botones de la portada pública. Viven en un módulo sin 'use client'
 * porque las usan tanto el componente de servidor (`PublicHome`) como las partes de
 * cliente (`PublicHomeSearch`): un valor importado desde un módulo de cliente llega al
 * servidor como referencia, no como texto.
 */
export const primary =
  'inline-flex items-center justify-center gap-2 rounded-full bg-allado-yellow px-6 py-3 text-sm font-bold text-black transition hover:bg-allado-yellow-hover focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-allado-yellow';
export const secondary =
  'inline-flex items-center justify-center gap-2 rounded-full border border-allado-border px-6 py-3 text-sm font-semibold text-white transition hover:border-zinc-500 hover:bg-allado-card focus-visible:outline-2 focus-visible:outline-allado-yellow';
