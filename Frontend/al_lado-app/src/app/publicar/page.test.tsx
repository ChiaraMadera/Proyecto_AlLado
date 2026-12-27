import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import PublicarPage from './page';
import { oportunidadesService } from '@/features/oportunidades/services/oportunidadService';

/**
 * #113 (ACC-04): el formulario de /publicar asocia cada etiqueta a su control y
 * anuncia el error de envío a los lectores de pantalla.
 */
vi.mock('@/features/auth/hooks/useAuth', () => ({
  useAuth: () => ({ user: { email: 'e@demo.com', roles: ['ROLE_EMPLEADOR'] } }),
}));
vi.mock('@/features/oportunidades/services/etiquetasService', () => ({
  etiquetasService: { listar: vi.fn().mockResolvedValue([{ id: 1, nombre: 'Electricidad' }]) },
}));
vi.mock('@/features/oportunidades/services/oportunidadService', () => ({
  oportunidadesService: { crear: vi.fn() },
}));
vi.mock('@/lib/usuarioRef', () => ({
  obtenerRefSesion: () => ({ id: 2, nombre: 'Emp', email: 'e@demo.com' }),
}));

const mockCrear = vi.mocked(oportunidadesService.crear);

function renderPage() {
  return render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <PublicarPage />
    </QueryClientProvider>,
  );
}

async function completarFormulario() {
  fireEvent.change(screen.getByRole('textbox', { name: '¿Qué necesitás?' }), {
    target: { value: 'Cambiar un enchufe' },
  });
  const especialidad = await screen.findByRole('combobox', { name: 'Especialidad' });
  await waitFor(() => expect(especialidad).toBeEnabled());
  fireEvent.change(especialidad, { target: { value: 'Electricidad' } });
  fireEvent.change(screen.getByRole('textbox', { name: 'Ubicación' }), {
    target: { value: 'Palermo' },
  });
  fireEvent.change(screen.getByRole('textbox', { name: 'Presupuesto (opcional)' }), {
    target: { value: '$15.000' },
  });
}

describe('PublicarPage', () => {
  beforeEach(() => {
    mockCrear.mockReset();
  });

  it('cada campo tiene una etiqueta asociada', async () => {
    renderPage();

    expect(screen.getByRole('textbox', { name: '¿Qué necesitás?' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Ubicación' })).toBeInTheDocument();
    expect(screen.getByRole('combobox', { name: 'Modalidad' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Presupuesto (opcional)' })).toBeInTheDocument();
    expect(await screen.findByRole('combobox', { name: 'Especialidad' })).toBeInTheDocument();
  });

  it('anuncia el error de envío con role="alert"', async () => {
    mockCrear.mockRejectedValue(new Error('No se pudo publicar la solicitud'));
    renderPage();

    await completarFormulario();
    fireEvent.click(screen.getByRole('button', { name: /publicar solicitud/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo publicar la solicitud');
  });

  it('sigue enviando los datos cargados', async () => {
    mockCrear.mockResolvedValue({} as never);
    renderPage();

    await completarFormulario();
    fireEvent.click(screen.getByRole('button', { name: /publicar solicitud/i }));

    await waitFor(() =>
      expect(mockCrear).toHaveBeenCalledWith(
        expect.objectContaining({
          titulo: 'Cambiar un enchufe',
          contenido: 'Cambiar un enchufe',
          ubicacion: 'Palermo',
          modalidad: 'PRESENCIAL',
          rangoSalarial: '$15.000',
          etiquetas: [{ nombre: 'Electricidad' }],
        }),
      ),
    );
  });
});
