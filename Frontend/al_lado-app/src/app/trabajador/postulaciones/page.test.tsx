import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import TrabajadorPostulacionesPage from './page';

/** #116 (scrollable-region-focusable) en /trabajador/postulaciones. */
vi.mock('@/features/postulaciones/hooks/usePostulacionesTrabajador', () => ({
  usePostulacionesTrabajador: () => ({
    postulaciones: [
      {
        id: 4,
        oportunidadLaboral: { id: 1, titulo: 'Pintar living' },
        remuneracionPretendida: 1000,
        estado: 'PENDIENTE',
      },
    ],
    loading: false,
    error: null,
  }),
}));

describe('TrabajadorPostulacionesPage', () => {
  it('la tabla desplazable es una región con nombre y alcanzable con el teclado', () => {
    render(<TrabajadorPostulacionesPage />);

    const region = screen.getByRole('region', { name: 'Tabla de postulaciones' });

    expect(region).toHaveAttribute('tabindex', '0');
    expect(region).toContainElement(screen.getByRole('link', { name: 'Pintar living' }));
  });
});
