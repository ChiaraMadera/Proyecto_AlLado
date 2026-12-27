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
    // `type` (issue #108): se fusiona con el actual. El `type` sale siempre del perfil
    // guardado: el backend rechaza uno distinto y el rol no se cambia por aquí.
    const { data: actual } = await api.get<UsuarioAdminDTO>(`/usuarios/${id}`);
    const type = tipoDePerfil(actual);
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
