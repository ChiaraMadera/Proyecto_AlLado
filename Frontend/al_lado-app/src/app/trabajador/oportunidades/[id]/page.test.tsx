import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import DetalleOportunidadPage from './page';
import { AuthContext, type AuthContextValue } from '@/features/auth/hooks/useAuth';
import { oportunidadesService } from '@/features/oportunidades/services/oportunidadService';
import { postulacionesService } from '@/features/postulaciones/services/postulacionesService';
import type { OportunidadLaboralDTO, PostulacionDTO } from '@/types/trabajo';

/**
 * #109: el detalle de una oportunidad refleja si el trabajador ya se postuló.
 * El estado sale del servidor (GET /postulaciones, acotado al trabajador), así
 * que sobrevive a una recarga de la página.
 */
vi.mock('next/navigation', () => ({
  useParams: () => ({ id: '1' }),
  useRouter: () => ({ push: vi.fn(), replace: vi.fn(), refresh: vi.fn(), back: vi.fn(), prefetch: vi.fn() }),
  usePathname: () => '/trabajador/oportunidades/1',
  useSearchParams: () => new URLSearchParams(),
}));
vi.mock('@/features/oportunidades/services/oportunidadService', () => ({
  oportunidadesService: { obtenerPorId: vi.fn() },
}));
vi.mock('@/features/postulaciones/services/postulacionesService', () => ({
  postulacionesService: { obtenerTodas: vi.fn(), crear: vi.fn() },
}));

const oportunidad: OportunidadLaboralDTO = {
  id: 1,
  titulo: 'Arreglo de cañería',
  contenido: 'Pérdida en la cocina',
  ubicacion: 'Rosario',
  modalidad: 'Presencial',
  rangoSalarial: '$10.000',
  activa: true,
};

function postulacion(oportunidadId: number, estado: string, id = 50): PostulacionDTO {
  return {
    id,
    titulo: 'Propuesta',
    contenido: 'Hola',
    estado,
    remuneracionPretendida: 1000,
    autor: { id: 7, nombre: 'Ana', email: 'ana@mail.com' },
    oportunidadLaboral: { id: oportunidadId, titulo: 'x', contenido: 'x', fechaCreacion: '' },
  } as PostulacionDTO;
}

function renderPagina() {
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const auth: AuthContextValue = {
    user: { email: 'ana@mail.com', roles: ['ROLE_TRABAJADOR'] },
    userId: 7,
    nombre: 'Ana',
    loading: false,
    login: vi.fn(),
    register: vi.fn(),
    logout: vi.fn(),
  };
  return render(
    <QueryClientProvider client={cliente}>
      <AuthContext.Provider value={auth}>
        <DetalleOportunidadPage />
      </AuthContext.Provider>
    </QueryClientProvider>,
  );
}

describe('DetalleOportunidadPage — estado de postulación (#109)', () => {
  beforeEach(() => {
    vi.mocked(oportunidadesService.obtenerPorId).mockResolvedValue(oportunidad);
  });

  it('muestra "ya te postulaste" y deshabilita postularse si existe una postulación', async () => {
    vi.mocked(postulacionesService.obtenerTodas).mockResolvedValue([
      postulacion(1, 'PENDIENTE', 50),
    ]);
    renderPagina();

    expect(
      await screen.findByText('Ya te postulaste a esta oportunidad (estado: PENDIENTE).'),
    ).toBeInTheDocument();
    const boton = screen.getByRole('button', { name: /ya postulado/i });
    expect(boton).toBeDisabled();
    expect(screen.queryByRole('button', { name: /postularme ahora/i })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: /ver mi postulación/i })).toHaveAttribute(
      'href',
      '/trabajador/postulaciones/50',
    );
  });

  it('una postulación RETIRADA también bloquea: el backend no admite una segunda', async () => {
    vi.mocked(postulacionesService.obtenerTodas).mockResolvedValue([
      postulacion(1, 'RETIRADA', 51),
    ]);
    renderPagina();

    expect(
      await screen.findByText('Ya te postulaste a esta oportunidad (estado: RETIRADA).'),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /ya postulado/i })).toBeDisabled();
  });

  it('sin postulación propia en esta oferta, se puede postular como antes', async () => {
    vi.mocked(postulacionesService.obtenerTodas).mockResolvedValue([
      postulacion(2, 'PENDIENTE', 52),
    ]);
    renderPagina();

    const boton = await screen.findByRole('button', { name: /postularme ahora/i });
    expect(boton).toBeEnabled();
    expect(screen.queryByText(/ya te postulaste/i)).not.toBeInTheDocument();
    await userEvent.click(boton);
    expect(screen.getByText('Enviar Postulación')).toBeInTheDocument();
  });
});
