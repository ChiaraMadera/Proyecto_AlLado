import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import AdminPublicacionesPage from './page';
import { comunidadService } from '@/features/comunidad/services/comunidadService';

/**
 * #105 (select-name) y #116 (scrollable-region-focusable) en /admin/publicaciones.
 */
vi.mock('@/features/comunidad/services/comunidadService', () => ({
  comunidadService: { obtenerReportes: vi.fn() },
}));

const mockObtenerReportes = vi.mocked(comunidadService.obtenerReportes);

describe('AdminPublicacionesPage', () => {
  beforeEach(() => {
    mockObtenerReportes.mockResolvedValue([
      { id: 1, descripcion: 'Spam en el foro', motivo: 'Spam', estado: 'PENDIENTE' },
      { id: 2, descripcion: 'Insulto resuelto', motivo: 'Insulto', estado: 'RESUELTO' },
    ] as never);
  });

  it('el filtro de estado tiene nombre accesible', async () => {
    render(<AdminPublicacionesPage />);

    expect(
      await screen.findByRole('combobox', { name: 'Filtrar reportes por estado' }),
    ).toBeInTheDocument();
  });

  it('la tabla desplazable es una región con nombre y alcanzable con el teclado', async () => {
    render(<AdminPublicacionesPage />);

    const region = await screen.findByRole('region', { name: 'Tabla de reportes' });

    expect(region).toHaveAttribute('tabindex', '0');
    expect(region).toContainElement(screen.getByRole('table'));
  });

  it('sigue filtrando los reportes por estado', async () => {
    render(<AdminPublicacionesPage />);

    await screen.findByText('Spam en el foro');
    fireEvent.change(screen.getByRole('combobox', { name: 'Filtrar reportes por estado' }), {
      target: { value: 'RESUELTO' },
    });

    expect(screen.queryByText('Spam en el foro')).not.toBeInTheDocument();
    expect(screen.getByText('Insulto resuelto')).toBeInTheDocument();
  });
});
