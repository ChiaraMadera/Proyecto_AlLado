import api from '@/lib/api';
import { TipoUsuario, UsuarioDTO } from '@/types/usuario';

// Endpoints base /usuarios (listar y borrar exigen ADMIN)
export interface UsuarioAdminDTO extends UsuarioDTO {
  suscripcionActiva?: boolean;
}

// GET /usuarios/{id} devuelve TrabajadorDTO o EmpleadorDTO sin `type`; se deduce
// por los campos propios de cada uno (el empleador siempre trae `oportunidades`).
// /usuarios solo acepta trabajador y empleador: un administrador (con `nivelAcceso`)
// se edita desde /administradores, así que se rechaza antes del PUT.
function tipoDePerfil(perfil: UsuarioAdminDTO): TipoUsuario {
  if ('nivelAcceso' in perfil) {
    throw new Error('Los administradores se editan desde /administradores, no desde /usuarios.');
  }
  if (perfil.type) return perfil.type;
  return 'oportunidades' in perfil || 'perfilEmpresarial' in perfil ? 'empleador' : 'trabajador';
}

export const usuariosService = {
  async listar(): Promise<UsuarioAdminDTO[]> {
    const { data } = await api.get<UsuarioAdminDTO[]>('/usuarios');
    return data;
  },

  async obtenerPorId(id: number): Promise<UsuarioAdminDTO> {
    const { data } = await api.get<UsuarioAdminDTO>(`/usuarios/${id}`);
    return data;
  },

  async actualizar(id: number, dto: Partial<UsuarioAdminDTO>): Promise<UsuarioAdminDTO> {
    // PUT exige DTO completo (nombre/email/telefono @NotBlank) y el discriminador
    // `type` (issue #108): se fusiona con el actual. El `type` sale del perfil
    // guardado; un dto.type distinto se rechaza antes del PUT (el rol no se cambia por
    // aquí y el backend también lo rechazaría con 400).
    const { data: actual } = await api.get<UsuarioAdminDTO>(`/usuarios/${id}`);
    const type = tipoDePerfil(actual);
    if (dto.type !== undefined && dto.type !== type) {
      throw new Error(
        `No se puede cambiar el tipo de usuario: el perfil es '${type}' y se pidio '${dto.type}'.`,
      );
    }
    const { data } = await api.put<UsuarioAdminDTO>(`/usuarios/${id}`, { ...actual, ...dto, type });
    return data;
  },

  async eliminar(id: number): Promise<void> {
    await api.delete(`/usuarios/${id}`);
  },

  async deshabilitar(id: number): Promise<UsuarioAdminDTO> {
    const { data } = await api.put<UsuarioAdminDTO>(`/usuarios/${id}/deshabilitar`);
    return data;
  },

  async habilitar(id: number): Promise<UsuarioAdminDTO> {
    const { data } = await api.put<UsuarioAdminDTO>(`/usuarios/${id}/habilitar`);
    return data;
  },
};
