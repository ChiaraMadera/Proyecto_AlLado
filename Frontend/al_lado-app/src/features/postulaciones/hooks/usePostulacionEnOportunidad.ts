'use client';

import { usePostulacionesTrabajador } from './usePostulacionesTrabajador';

/**
 * Postulación del trabajador de la sesión en una oportunidad, si existe (#109).
 *
 * Sale del servidor (GET /postulaciones ya viene acotado al trabajador), así que
 * el estado sobrevive a recargas. Cuenta cualquier estado, incluso RETIRADA: el
 * backend rechaza una segunda postulación a la misma oferta sin importar el
 * estado de la primera.
 */
export function usePostulacionEnOportunidad(oportunidadId: number) {
  const { postulaciones, loading } = usePostulacionesTrabajador();
  const postulacion =
    postulaciones.find((post) => post.oportunidadLaboral?.id === oportunidadId) ?? null;
  return { postulacion, loading };
}
