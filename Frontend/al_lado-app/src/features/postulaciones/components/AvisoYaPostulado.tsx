import Link from 'next/link';
import type { PostulacionDTO } from '@/types/trabajo';

/** Aviso de que el trabajador ya tiene una postulación en la oferta (#109). */
export function AvisoYaPostulado({ postulacion }: { postulacion: PostulacionDTO }) {
  return (
    <div role="status" className="space-y-2 rounded-xl bg-allado-yellow/10 p-3 text-allado-yellow">
      <p>Ya te postulaste a esta oportunidad (estado: {postulacion.estado}).</p>
      {postulacion.id != null && (
        <Link href={`/trabajador/postulaciones/${postulacion.id}`} className="underline">
          Ver mi postulación
        </Link>
      )}
    </div>
  );
}
