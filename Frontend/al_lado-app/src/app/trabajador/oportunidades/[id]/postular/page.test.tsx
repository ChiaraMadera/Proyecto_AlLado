import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import PostularPage from './page';
import { AuthContext, type AuthContextValue } from '@/features/auth/hooks/useAuth';
import { oportunidadesService } from '@/features/oportunidades/services/oportunidadService';
import { postulacionesService } from '@/features/postulaciones/services/postulacionesService';
import type { OportunidadLaboralDTO, PostulacionDTO } from '@/types/trabajo';

/** #109: la ruta /postular no ofrece una segunda postulación a la misma oferta. */
vi.mock('next/navigation', () => ({
  useParams: () => ({ id: '1' }),
  useRouter: () => ({ push: vi.fn(), replace: vi.fn(), refresh: vi.fn(), back: vi.fn(), prefetch: vi.fn() }),
  usePathname: () => '/trabajador/oportunidades/1/postular',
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
        <PostularPage />
      </AuthContext.Provider>
    </QueryClientProvider>,
  );
}

describe('PostularPage — postulación existente (#109)', () => {
  beforeEach(() => {
    vi.mocked(oportunidadesService.obtenerPorId).mockResolvedValue(oportunidad);
  });

  it('no muestra el formulario si el trabajador ya se postuló', async () => {
    vi.mocked(postulacionesService.obtenerTodas).mockResolvedValue([
      postulacion(1, 'PENDIENTE', 50),
    ]);
    renderPagina();

    expect(
      await screen.findByText('Ya te postulaste a esta oportunidad (estado: PENDIENTE).'),
    ).toBeInTheDocument();
    expect(screen.queryByText('Enviar Postulación')).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: /ver mi postulación/i })).toHaveAttribute(
      'href',
      '/trabajador/postulaciones/50',
    );
    expect(postulacionesService.crear).not.toHaveBeenCalled();
  });

  it('sin postulación previa muestra el formulario de postulación', async () => {
    vi.mocked(postulacionesService.obtenerTodas).mockResolvedValue([]);
    renderPagina();

    expect(await screen.findByText('Enviar Postulación')).toBeInTheDocument();
    expect(screen.queryByText(/ya te postulaste/i)).not.toBeInTheDocument();
  });
});
