package com.al_lado.al_lado_project.web;

import com.al_lado.al_lado_project.controller.usuario.UsuarioController;
import com.al_lado.al_lado_project.dto.usuario.EmpleadorDTO;
import com.al_lado.al_lado_project.dto.usuario.TrabajadorDTO;
import com.al_lado.al_lado_project.dto.usuario.UsuarioDTO;
import com.al_lado.al_lado_project.repository.seguridad.TokenRevocadoRepository;
import com.al_lado.al_lado_project.security.config.SecurityConfig;
import com.al_lado.al_lado_project.security.jwt.JwtAuthenticationFilter;
import com.al_lado.al_lado_project.security.jwt.JwtUtils;
import com.al_lado.al_lado_project.security.service.UserDetailsServiceImpl;
import com.al_lado.al_lado_project.service.usuario.UsuarioService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Issue #108: {@code PUT /usuarios/{id}} deserializa el subtipo concreto de
 * {@link UsuarioDTO} según el discriminador {@code type} (el mismo que usa la entidad).
 */
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class UsuarioControllerContractTest {

    private static final String TRABAJADOR_BODY = "{\"type\":\"trabajador\",\"nombre\":\"Ana\","
            + "\"email\":\"ana@example.com\",\"telefono\":\"+5491100000000\",\"biografia\":\"Carpintera\"}";
    private static final String EMPLEADOR_BODY = "{\"type\":\"empleador\",\"nombre\":\"Maria\","
            + "\"email\":\"maria@example.com\",\"telefono\":\"+5491100000001\"}";

    @Autowired private MockMvc mockMvc;
    @MockBean private UsuarioService usuarioService;
    @MockBean private JwtUtils jwtUtils;
    @MockBean private UserDetailsServiceImpl userDetailsService;
    @MockBean private TokenRevocadoRepository tokenRevocadoRepository;

    private ArgumentCaptor<UsuarioDTO> stubGuardarEco() {
        ArgumentCaptor<UsuarioDTO> captor = ArgumentCaptor.forClass(UsuarioDTO.class);
        when(usuarioService.guardar(captor.capture())).thenAnswer(inv -> inv.getArgument(0));
        return captor;
    }

    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void titularTrabajadorActualizaPerfilCon200() throws Exception {
        ArgumentCaptor<UsuarioDTO> captor = stubGuardarEco();

        mockMvc.perform(put("/usuarios/3").contentType(MediaType.APPLICATION_JSON).content(TRABAJADOR_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.biografia").value("Carpintera"));

        assertThat(captor.getValue()).isInstanceOf(TrabajadorDTO.class);
        assertThat(captor.getValue().getId()).isEqualTo(3L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminActualizaPerfilDeTrabajadorCon200() throws Exception {
        ArgumentCaptor<UsuarioDTO> captor = stubGuardarEco();

        mockMvc.perform(put("/usuarios/3").contentType(MediaType.APPLICATION_JSON).content(TRABAJADOR_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana"));

        assertThat(captor.getValue()).isInstanceOf(TrabajadorDTO.class);
    }

    @Test
    @WithMockUser(roles = "EMPLEADOR")
    void titularEmpleadorActualizaPerfilCon200() throws Exception {
        ArgumentCaptor<UsuarioDTO> captor = stubGuardarEco();

        mockMvc.perform(put("/usuarios/5").contentType(MediaType.APPLICATION_JSON).content(EMPLEADOR_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.oportunidades").isArray());

        assertThat(captor.getValue()).isInstanceOf(EmpleadorDTO.class);
        assertThat(captor.getValue().getId()).isEqualTo(5L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminActualizaPerfilDeEmpleadorCon200() throws Exception {
        ArgumentCaptor<UsuarioDTO> captor = stubGuardarEco();

        mockMvc.perform(put("/usuarios/5").contentType(MediaType.APPLICATION_JSON).content(EMPLEADOR_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("maria@example.com"));

        assertThat(captor.getValue()).isInstanceOf(EmpleadorDTO.class);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void bodySinTypeEsRechazadoCon400SinLlegarAlServicio() throws Exception {
        mockMvc.perform(put("/usuarios/3").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"email\":\"ana@example.com\",\"telefono\":\"+5491100000000\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tipoIndicado")
                        .value("Indique el tipo de usuario en 'type': trabajador o empleador."));

        verify(usuarioService, never()).guardar(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void typeDesconocidoEsRechazadoCon400SinLlegarAlServicio() throws Exception {
        mockMvc.perform(put("/usuarios/3").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"otro\",\"nombre\":\"Ana\",\"email\":\"ana@example.com\","
                                + "\"telefono\":\"+5491100000000\"}"))
                .andExpect(status().isBadRequest());

        verify(usuarioService, never()).guardar(any());
    }

    /** #108 follow-up: 'administrador' no es un subtipo aceptado por /usuarios. */
    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void noAdminQueEnviaTypeAdministradorEsRechazadoSinLlegarAlServicio() throws Exception {
        mockMvc.perform(put("/usuarios/3").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"administrador\",\"nivelAcceso\":\"TOTAL\",\"nombre\":\"Ana\","
                                + "\"email\":\"ana@example.com\",\"telefono\":\"+5491100000000\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tipoIndicado")
                        .value("Indique el tipo de usuario en 'type': trabajador o empleador."));

        verify(usuarioService, never()).guardar(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void bodyInvalidoConTypeDevuelve400DeValidacion() throws Exception {
        mockMvc.perform(put("/usuarios/3").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"trabajador\",\"nombre\":\"\",\"email\":\"ana@example.com\","
                                + "\"telefono\":\"+5491100000000\"}"))
                .andExpect(status().isBadRequest());

        verify(usuarioService, never()).guardar(any());
    }

    /**
     * La lista ({@code List<UsuarioDTO>}) lleva el discriminador; el perfil suelto se
     * escribe con su clase concreta y queda igual que antes (sin {@code type}).
     */
    @Test
    @WithMockUser(roles = "ADMIN")
    void listarExponeElDiscriminadorYObtenerNoCambia() throws Exception {
        TrabajadorDTO trabajador = new TrabajadorDTO();
        trabajador.setId(3L);
        trabajador.setNombre("Ana");
        EmpleadorDTO empleador = new EmpleadorDTO();
        empleador.setId(5L);
        empleador.setNombre("Maria");
        when(usuarioService.obtenerPorId(3L)).thenReturn(trabajador);
        when(usuarioService.obtenerTodos()).thenReturn(List.of(trabajador, empleador));

        mockMvc.perform(get("/usuarios/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").doesNotExist())
                .andExpect(jsonPath("$.especialidades").isArray())
                .andExpect(jsonPath("$.nombre").value("Ana"));

        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("trabajador"))
                .andExpect(jsonPath("$[1].type").value("empleador"));
    }
}
