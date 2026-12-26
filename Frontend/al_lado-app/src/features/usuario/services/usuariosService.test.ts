import { beforeEach, describe, expect, it, vi } from 'vitest';
import api from '@/lib/api';
import { usuariosService } from './usuariosService';
import { comoApiMock } from '@/test/mocks';

/**
 * Issue #108: PUT /usuarios/{id} deserializa el subtipo por el discriminador `type`.
 * El GET del perfil suelto no lo trae, así que el servicio lo agrega al fusionar.
 */

vi.mock('@/lib/api', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn(), delete: vi.fn() },
}));

const getApi = comoApiMock(api);

const base = { id: 3, nombre: 'Ana', email: 'ana@mail.com', telefono: '+5491100000000', habilitado: true };

describe('usuariosService.actualizar', () => {
  beforeEach(() => {
    getApi.get.mockReset();
    getApi.put.mockReset();
    getApi.put.mockResolvedValue({ data: { id: 3 } });
  });

  it('envía type "trabajador" para un perfil de trabajador', async () => {
    getApi.get.mockResolvedValue({ data: { ...base, especialidades: [], postulaciones: [] } });

    await usuariosService.actualizar(3, { nombre: 'Ana Gómez' });

    expect(getApi.get).toHaveBeenCalledWith('/usuarios/3');
    expect(getApi.put).toHaveBeenCalledWith('/usuarios/3', {
      ...base,
      especialidades: [],
      postulaciones: [],
      nombre: 'Ana Gómez',
      type: 'trabajador',
    });
  });

  it('envía type "empleador" para un perfil de empleador', async () => {
    getApi.get.mockResolvedValue({ data: { ...base, perfilEmpresarial: null, oportunidades: [] } });

    await usuariosService.actualizar(3, { telefono: '+5491111111111' });

    expect(getApi.put).toHaveBeenCalledWith(
      '/usuarios/3',
      expect.objectContaining({ telefono: '+5491111111111', type: 'empleador' }),
    );
  });

  it('respeta el type que ya trae la respuesta o el dto', async () => {
    getApi.get.mockResolvedValue({ data: { ...base, type: 'empleador' } });

    await usuariosService.actualizar(3, {});
    expect(getApi.put).toHaveBeenLastCalledWith('/usuarios/3', expect.objectContaining({ type: 'empleador' }));

    await usuariosService.actualizar(3, { type: 'trabajador' });
    expect(getApi.put).toHaveBeenLastCalledWith('/usuarios/3', expect.objectContaining({ type: 'trabajador' }));
  });
});
