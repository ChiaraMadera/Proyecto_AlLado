package com.al_lado.al_lado_project.service.usuario.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.al_lado.al_lado_project.dto.usuario.AdministradorDTO;
import com.al_lado.al_lado_project.dto.usuario.EmpleadorDTO;
import com.al_lado.al_lado_project.dto.usuario.TrabajadorDTO;
import com.al_lado.al_lado_project.exception.BusinessRuleException;

import com.al_lado.al_lado_project.dto.usuario.UsuarioDTO;
import com.al_lado.al_lado_project.entity.usuario.Trabajador;
import com.al_lado.al_lado_project.exception.ResourceNotFoundException;
import com.al_lado.al_lado_project.mappers.perfil.HorarioDisponibilidadMapper;
import com.al_lado.al_lado_project.mappers.perfil.PortafolioItemMapper;
import com.al_lado.al_lado_project.mappers.perfil.PreferenciaNotificacionMapper;
import com.al_lado.al_lado_project.mappers.trabajo.EtiquetaMapper;
import com.al_lado.al_lado_project.mappers.trabajo.PostulacionResumenMapper;
import com.al_lado.al_lado_project.mappers.usuario.EmpleadorMapper;
import com.al_lado.al_lado_project.mappers.usuario.TrabajadorMapper;
import com.al_lado.al_lado_project.repository.usuario.EmpleadorRepository;
import com.al_lado.al_lado_project.repository.usuario.TrabajadorRepository;
import com.al_lado.al_lado_project.repository.usuario.UsuarioRepository;
import com.al_lado.al_lado_project.service.usuario.EmpleadorService;
import com.al_lado.al_lado_project.service.usuario.TrabajadorService;
import com.al_lado.al_lado_project.service.usuario.UsuarioService;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private TrabajadorRepository trabajadorRepository;
    @Mock private EmpleadorRepository empleadorRepository;
    @Mock private EmpleadorMapper empleadorMapper;
    @Mock private TrabajadorService trabajadorService;
    @Mock private EmpleadorService empleadorService;

    // Sub-mappers del TrabajadorMapper real: con colecciones vacías no se invocan.
    @Mock private EtiquetaMapper etiquetaMapper;
    @Mock private PostulacionResumenMapper postulacionResumenMapper;
    @Mock private PortafolioItemMapper portafolioItemMapper;
    @Mock private HorarioDisponibilidadMapper horarioDisponibilidadMapper;
    @Mock private PreferenciaNotificacionMapper preferenciaNotificacionMapper;

    private UsuarioService service;

    private Trabajador usuario;

    @BeforeEach
    void setUp() {
        // Orden real del constructor de UsuarioServiceImpl (@RequiredArgsConstructor).
        TrabajadorMapper trabajadorMapper = new TrabajadorMapper(etiquetaMapper, postulacionResumenMapper,
                portafolioItemMapper, horarioDisponibilidadMapper, preferenciaNotificacionMapper);
        service = new UsuarioServiceImpl(usuarioRepository, trabajadorRepository, empleadorRepository,
                trabajadorMapper, empleadorMapper, trabajadorService, empleadorService);

        // Usuario es abstracta: se usa la subclase concreta Trabajador.
        usuario = new Trabajador("Usuario Test", "usuario@test.com", "password");
        usuario.setId(1L);
        usuario.setHabilitado(true);
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    /** Inicia sesión como el propio usuario (titular) para la proyección AL-SEC-006. */
    private void iniciarSesion(Trabajador usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
    }

    private void iniciarSesionAdmin() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    private static <T extends UsuarioDTO> T conId(T dto, Long id) {
        dto.setId(id);
        dto.setNombre("Nombre");
        dto.setEmail("x@test.com");
        dto.setTelefono("+5491100000000");
        return dto;
    }

    private void verificarSinCambios() {
        verify(trabajadorService, never()).guardar(any());
        verify(empleadorService, never()).guardar(any());
        verify(usuarioRepository, never()).save(any());
        verify(trabajadorRepository, never()).save(any());
        verify(empleadorRepository, never()).save(any());
    }

    // #108 follow-up: PUT /usuarios/{id} no cambia el tipo (rol) del usuario guardado.

    @Test
    void guardar_rechazaTypeEmpleadorParaUnTrabajadorGuardado() {
        iniciarSesion(usuario);
        when(empleadorRepository.existsById(1L)).thenReturn(false);
        when(usuarioRepository.existsById(1L)).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.guardar(conId(new EmpleadorDTO(), 1L)));

        assertEquals("El tipo 'empleador' no coincide con el del usuario 1.", ex.getMessage());
        verificarSinCambios();
    }

    @Test
    void guardar_rechazaTypeTrabajadorParaUnEmpleadorGuardadoAunSiendoAdmin() {
        iniciarSesionAdmin();
        when(trabajadorRepository.existsById(5L)).thenReturn(false);
        when(usuarioRepository.existsById(5L)).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.guardar(conId(new TrabajadorDTO(), 5L)));

        assertEquals("El tipo 'trabajador' no coincide con el del usuario 5.", ex.getMessage());
        verificarSinCambios();
    }

    @Test
    void guardar_rechazaAdministradorEnviadoPorUnNoAdmin() {
        iniciarSesion(usuario);
        AdministradorDTO dto = conId(new AdministradorDTO(), 1L);
        dto.setNivelAcceso("TOTAL");

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.guardar(dto));

        assertEquals("Solo se editan trabajadores y empleadores por esta via.", ex.getMessage());
        verificarSinCambios();
    }

    @Test
    void guardar_rechazaANoTitularAntesDeRevelarElTipo() {
        iniciarSesion(usuario); // titular del id 1, edita el 2

        assertThrows(AccessDeniedException.class, () -> service.guardar(conId(new TrabajadorDTO(), 2L)));

        verifyNoInteractions(trabajadorRepository, empleadorRepository, usuarioRepository);
        verificarSinCambios();
    }

    @Test
    void guardar_usuarioInexistenteDevuelveNoEncontrado() {
        iniciarSesionAdmin();
        when(trabajadorRepository.existsById(9L)).thenReturn(false);
        when(usuarioRepository.existsById(9L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.guardar(conId(new TrabajadorDTO(), 9L)));
        verificarSinCambios();
    }

    @Test
    void guardar_typeCoincidenteDelegaEnElServicioDelTipo() {
        iniciarSesion(usuario);
        TrabajadorDTO dto = conId(new TrabajadorDTO(), 1L);
        when(trabajadorRepository.existsById(1L)).thenReturn(true);
        when(trabajadorService.guardar(dto)).thenReturn(dto);

        assertSame(dto, service.guardar(dto));
        verify(empleadorService, never()).guardar(any());
    }

    /**
     * #108 R3-002: GET /usuarios solo lista trabajadores y empleadores; nunca consulta
     * {@code usuarioRepository} (que incluiría administradores), así que la lista nunca
     * lleva un AdministradorDTO sin nombre de tipo registrado.
     */
    @Test
    void obtenerTodos_listaSoloTrabajadoresYEmpleadores() {
        com.al_lado.al_lado_project.entity.usuario.Empleador empleador =
                new com.al_lado.al_lado_project.entity.usuario.Empleador("Emp", "emp@test.com", "x");
        empleador.setId(2L);
        EmpleadorDTO empleadorDTO = new EmpleadorDTO();
        when(trabajadorRepository.findAll()).thenReturn(List.of(usuario));
        when(empleadorRepository.findAll()).thenReturn(List.of(empleador));
        when(empleadorMapper.toDTO(empleador)).thenReturn(empleadorDTO);

        List<UsuarioDTO> resultado = service.obtenerTodos();

        assertEquals(2, resultado.size());
        assertInstanceOf(TrabajadorDTO.class, resultado.get(0));
        assertSame(empleadorDTO, resultado.get(1));
        assertTrue(resultado.stream().noneMatch(AdministradorDTO.class::isInstance));
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void obtenerPorId_deberiaRetornarUsuarioCuandoExiste() {
        // Dado
        when(trabajadorRepository.findById(1L)).thenReturn(Optional.of(usuario));
        iniciarSesion(usuario);

        // Cuando
        UsuarioDTO resultado = service.obtenerPorId(1L);

        // Entonces
        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("usuario@test.com", resultado.getEmail());
    }

    @Test
    void obtenerPorId_deberiaRechazarCuandoUsuarioNoExiste() {
        // Dado
        when(trabajadorRepository.findById(999L)).thenReturn(Optional.empty());
        when(empleadorRepository.findById(999L)).thenReturn(Optional.empty());

        // Cuando
        assertThrows(ResourceNotFoundException.class, () -> service.obtenerPorId(999L));

        // Entonces
        verify(trabajadorRepository, never()).save(any());
    }

    @Test
    void deshabilitar_deberiaDeshabilitarUsuarioCuandoEsAdmin() {
        // Dado
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Trabajador.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Cuando
        service.deshabilitar(1L);

        // Entonces
        assertFalse(usuario.isHabilitado());
        verify(usuarioRepository, times(1)).save(usuario);
    }

    @Test
    void habilitar_deberiaHabilitarUsuarioCuandoEsAdmin() {
        // Dado
        usuario.setHabilitado(false);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Trabajador.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Cuando
        service.habilitar(1L);

        // Entonces
        assertTrue(usuario.isHabilitado());
        verify(usuarioRepository, times(1)).save(usuario);
    }
}
