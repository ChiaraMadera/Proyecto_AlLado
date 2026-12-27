package com.al_lado.al_lado_project.web;

import com.al_lado.al_lado_project.controller.usuario.UsuarioController;
import com.al_lado.al_lado_project.dto.usuario.EmpleadorDTO;
import com.al_lado.al_lado_project.dto.usuario.TrabajadorDTO;
import com.al_lado.al_lado_project.entity.usuario.Administrador;
import com.al_lado.al_lado_project.entity.usuario.Trabajador;
import com.al_lado.al_lado_project.mappers.usuario.EmpleadorMapper;
import com.al_lado.al_lado_project.mappers.usuario.TrabajadorMapper;
import com.al_lado.al_lado_project.repository.seguridad.TokenRevocadoRepository;
import com.al_lado.al_lado_project.repository.usuario.EmpleadorRepository;
import com.al_lado.al_lado_project.repository.usuario.TrabajadorRepository;
import com.al_lado.al_lado_project.repository.usuario.UsuarioRepository;
import com.al_lado.al_lado_project.security.config.SecurityConfig;
import com.al_lado.al_lado_project.security.jwt.JwtAuthenticationFilter;
import com.al_lado.al_lado_project.security.jwt.JwtUtils;
import com.al_lado.al_lado_project.security.service.UserDetailsServiceImpl;
import com.al_lado.al_lado_project.service.usuario.EmpleadorService;
import com.al_lado.al_lado_project.service.usuario.TrabajadorService;
import com.al_lado.al_lado_project.service.usuario.impl.UsuarioServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * #108: autorización y tipo de {@code PUT /usuarios/{id}} con el {@link UsuarioServiceImpl}
 * real y el {@code GlobalExceptionHandler}; los principales son entidades, como en producción.
 */
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, UsuarioServiceImpl.class})
class UsuarioPutAuthorizationTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private UsuarioRepository usuarioRepository;
    @MockBean private TrabajadorRepository trabajadorRepository;
    @MockBean private EmpleadorRepository empleadorRepository;
    @MockBean private TrabajadorMapper trabajadorMapper;
    @MockBean private EmpleadorMapper empleadorMapper;
    @MockBean private TrabajadorService trabajadorService;
    @MockBean private EmpleadorService empleadorService;
    @MockBean private JwtUtils jwtUtils;
    @MockBean private UserDetailsServiceImpl userDetailsService;
    @MockBean private TokenRevocadoRepository tokenRevocadoRepository;

    private static String body(String type) {
        return "{\"type\":\"" + type + "\",\"nombre\":\"Ana\",\"email\":\"ana@example.com\","
                + "\"telefono\":\"+5491100000000\",\"nivelAcceso\":\"TOTAL\"}";
    }

    private static Trabajador trabajador3() {
        Trabajador t = new Trabajador("Ana", "ana@example.com", "x");
        t.setId(3L);
        return t;
    }

    private static Administrador admin1() {
        Administrador a = new Administrador("Root", "root@example.com", "x", "TOTAL");
        a.setId(1L);
        return a;
    }

    private ResultActions putComo(org.springframework.security.core.userdetails.UserDetails principal,
                                  long id, String type) throws Exception {
        return mockMvc.perform(put("/usuarios/" + id).with(user(principal))
                .contentType(MediaType.APPLICATION_JSON).content(body(type)));
    }

    private void verificarSinGuardar() {
        verify(trabajadorService, never()).guardar(any());
        verify(empleadorService, never()).guardar(any());
    }

    @Test
    void noTitularRecibe403SinTocarRepositoriosNiServicios() throws Exception {
        putComo(trabajador3(), 4L, "trabajador")
                .andExpect(status().isForbidden());

        verifyNoInteractions(usuarioRepository, trabajadorRepository, empleadorRepository,
                trabajadorService, empleadorService);
    }

    @Test
    void titularQueEnviaOtroTypeRecibe400ConMensajeExacto() throws Exception {
        when(empleadorRepository.existsById(3L)).thenReturn(false);
        when(usuarioRepository.existsById(3L)).thenReturn(true);

        putComo(trabajador3(), 3L, "empleador")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El tipo 'empleador' no coincide con el del usuario 3."));

        verificarSinGuardar();
    }

    @Test
    void typeAdministradorRecibe400DeValidacion() throws Exception {
        putComo(trabajador3(), 3L, "administrador")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tipoIndicado")
                        .value("Indique el tipo de usuario en 'type': trabajador o empleador."));

        verifyNoInteractions(usuarioRepository, trabajadorRepository, empleadorRepository);
        verificarSinGuardar();
    }

    @Test
    void adminConIdInexistenteRecibe404() throws Exception {
        when(trabajadorRepository.existsById(99L)).thenReturn(false);
        when(usuarioRepository.existsById(99L)).thenReturn(false);

        putComo(admin1(), 99L, "trabajador")
                .andExpect(status().isNotFound());

        verificarSinGuardar();
    }

    @Test
    void titularConSuTypeRecibe200() throws Exception {
        when(trabajadorRepository.existsById(3L)).thenReturn(true);
        when(trabajadorService.guardar(any(TrabajadorDTO.class))).thenAnswer(inv -> inv.getArgument(0));

        putComo(trabajador3(), 3L, "trabajador")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3));

        verify(empleadorService, never()).guardar(any());
    }

    @Test
    void adminConElTypeCorrectoRecibe200() throws Exception {
        when(empleadorRepository.existsById(5L)).thenReturn(true);
        when(empleadorService.guardar(any(EmpleadorDTO.class))).thenAnswer(inv -> inv.getArgument(0));

        putComo(admin1(), 5L, "empleador")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));

        verify(trabajadorService, never()).guardar(any());
    }
}
