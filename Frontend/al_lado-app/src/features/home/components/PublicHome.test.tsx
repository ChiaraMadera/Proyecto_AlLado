import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { PublicHome } from './PublicHome';
import { oportunidadesService } from '@/features/oportunidades/services/oportunidadService';
import type { OportunidadLaboralDTO } from '@/types/trabajo';

/**
 * Portada pública: estructura accesible (landmarks y títulos) y la búsqueda de
 * oportunidades sin cuenta. Fija el comportamiento al dividir la portada en partes de
 * servidor y de cliente (#100).
 */
vi.mock('@/features/oportunidades/services/oportunidadService', () => ({
  oportunidadesService: { listarPublicas: vi.fn() },
}));

const listarPublicas = vi.mocked(oportunidadesService.listarPublicas);

function oportunidad(
  id: number,
  extra: Partial<OportunidadLaboralDTO> = {},
): OportunidadLaboralDTO {
  return {
    id,
    titulo: `Trabajo ${id}`,
    contenido: `Descripción ${id}`,
    ubicacion: 'Palermo',
    modalidad: 'PRESENCIAL',
    rangoSalarial: '',
    activa: true,
    fechaCreacion: `2026-01-${String(id).padStart(2, '0')}`,
    etiquetas: [{ id: 1, nombre: 'Pintura' }],
    ...extra,
  } as OportunidadLaboralDTO;
}

function pagina(content: OportunidadLaboralDTO[]) {
  return {
    content,
    totalElements: content.length,
    totalPages: 1,
    number: 0,
    size: 10,
  } as never;
}

function renderHome() {
  return render(
    <QueryClientProvider
      client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}
    >
      <PublicHome />
    </QueryClientProvider>,
  );
}

const tarjetas = () =>
  screen.queryAllByRole('article').map((a) => within(a).getByRole('heading').textContent);

describe('PublicHome', () => {
  beforeEach(() => {
    listarPublicas.mockReset();
  });

  it('expone el título principal, las secciones con nombre y la búsqueda', async () => {
    listarPublicas.mockResolvedValue(pagina([]));
    renderHome();

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
      'Tu próximo trabajopuede estar en AlLado',
    );
    expect(
      screen.getByRole('region', { name: /Tu próximo trabajo/ }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('region', { name: 'Hay lugar para tu oficio.' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('region', { name: 'Oportunidades para empezar.' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('region', { name: /Menos vueltas/ })).toBeInTheDocument();
    expect(
      screen.getByRole('region', { name: /La persona indicada/ }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('search', { name: 'Buscar oportunidades' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Oficio o trabajo' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Barrio o ciudad' })).toBeInTheDocument();
    expect(
      screen.getByRole('navigation', { name: 'Enlaces del pie de página' }),
    ).toBeInTheDocument();
    expect(
      await screen.findByText('Las próximas oportunidades se van a ver acá.'),
    ).toBeInTheDocument();
  });

  it('anuncia la carga mientras busca oportunidades', () => {
    listarPublicas.mockReturnValue(new Promise(() => {}));
    renderHome();

    expect(screen.getByRole('status')).toHaveTextContent('Buscando oportunidades…');
  });

  it('lista las oportunidades activas, más nuevas primero', async () => {
    listarPublicas.mockResolvedValue(
      pagina([oportunidad(1), oportunidad(3), oportunidad(2, { activa: false })]),
    );
    renderHome();

    await screen.findByText('Trabajo 3');
    expect(tarjetas()).toEqual(['Trabajo 3', 'Trabajo 1']);
  });

  it('filtra por oficio y por barrio, y limpia los filtros', async () => {
    listarPublicas.mockResolvedValue(
      pagina([
        oportunidad(1, { titulo: 'Pintar living', ubicacion: 'Caballito' }),
        oportunidad(2, { titulo: 'Arreglar enchufe', ubicacion: 'Palermo' }),
      ]),
    );
    renderHome();
    await screen.findByText('Pintar living');

    fireEvent.change(screen.getByRole('textbox', { name: 'Oficio o trabajo' }), {
      target: { value: 'pintar' },
    });
    expect(tarjetas()).toEqual(['Pintar living']);
    expect(screen.getByText(/1 resultados/)).toBeInTheDocument();

    fireEvent.change(screen.getByRole('textbox', { name: 'Barrio o ciudad' }), {
      target: { value: 'palermo' },
    });
    expect(tarjetas()).toEqual([]);
    expect(screen.getByText('Todavía no encontramos coincidencias.')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Limpiar filtros' }));
    expect(screen.getByRole('textbox', { name: 'Oficio o trabajo' })).toHaveValue('');
    expect(screen.getByRole('textbox', { name: 'Barrio o ciudad' })).toHaveValue('');
    expect(tarjetas()).toEqual(['Arreglar enchufe', 'Pintar living']);
  });

  it('marca la especialidad elegida y filtra por ella', async () => {
    const scroll = vi.fn();
    Element.prototype.scrollIntoView = scroll;
    window.matchMedia = vi.fn().mockReturnValue({ matches: true }) as never;
    listarPublicas.mockResolvedValue(
      pagina([
        oportunidad(1, { titulo: 'Pintar living' }),
        oportunidad(2, {
          titulo: 'Cablear',
          etiquetas: [{ id: 2, nombre: 'Electricidad' }],
        }),
      ]),
    );
    renderHome();
    await screen.findByText('Cablear');

    const electricidad = screen.getByRole('button', { name: 'Electricidad' });
    expect(electricidad).toHaveAttribute('aria-pressed', 'false');

    fireEvent.click(electricidad);
    expect(electricidad).toHaveAttribute('aria-pressed', 'true');
    expect(tarjetas()).toEqual(['Cablear']);
    // Con movimiento reducido, el desplazamiento a la lista es instantáneo.
    expect(scroll).toHaveBeenCalledWith({ behavior: 'instant', block: 'start' });

    fireEvent.click(electricidad);
    expect(electricidad).toHaveAttribute('aria-pressed', 'false');
    expect(tarjetas()).toEqual(['Cablear', 'Pintar living']);
  });

  it('muestra de a seis y agrega seis más a pedido', async () => {
    listarPublicas.mockResolvedValue(
      pagina(Array.from({ length: 8 }, (_, i) => oportunidad(i + 1))),
    );
    renderHome();
    await screen.findByText('Trabajo 8');

    expect(tarjetas()).toHaveLength(6);
    fireEvent.click(screen.getByRole('button', { name: 'Mostrar más oportunidades' }));
    expect(tarjetas()).toHaveLength(8);
    expect(
      screen.queryByRole('button', { name: 'Mostrar más oportunidades' }),
    ).not.toBeInTheDocument();
  });

  it('avisa el error y permite reintentar', async () => {
    listarPublicas.mockRejectedValue(new Error('caída'));
    renderHome();

    const alerta = await screen.findByRole('alert', {}, { timeout: 4000 });
    expect(alerta).toHaveTextContent('No pudimos cargar las oportunidades.');

    listarPublicas.mockResolvedValue(pagina([oportunidad(1)]));
    fireEvent.click(within(alerta).getByRole('button', { name: 'Reintentar →' }));
    expect(await screen.findByText('Trabajo 1')).toBeInTheDocument();
  });
});
