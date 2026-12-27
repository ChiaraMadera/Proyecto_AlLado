package com.al_lado.al_lado_project.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import com.al_lado.al_lado_project.dto.usuario.EmpleadorDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.al_lado.al_lado_project.controller.usuario.EmpleadorController;
import com.al_lado.al_lado_project.service.usuario.EmpleadorService;
import com.al_lado.al_lado_project.security.config.SecurityConfig;
import com.al_lado.al_lado_project.security.jwt.JwtAuthenticationFilter;
import org.springframework.context.annotation.Import;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
@WebMvcTest(EmpleadorController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class EmpleadorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmpleadorService empleadorService;

    @MockBean
    private com.al_lado.al_lado_project.security.jwt.JwtUtils jwtUtils;

    @MockBean
    private com.al_lado.al_lado_project.security.service.UserDetailsServiceImpl userDetailsService;

    @MockBean
    private com.al_lado.al_lado_project.repository.seguridad.TokenRevocadoRepository tokenRevocadoRepository;

    @Test
    void anonimo_puedeListarEmpleadores() throws Exception {
        mockMvc.perform(get("/empleadores"))
                .andExpect(status().isOk());
    }

    @Test
    void anonimo_puedeVerEmpleadorPorId() throws Exception {
        mockMvc.perform(get("/empleadores/1"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLEADOR")
    void empleador_puedeActualizarSuPerfil() throws Exception {
        mockMvc.perform(put("/empleadores/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Maria\",\"email\":\"maria@test.com\",\"telefono\":\"+5491100000000\"}")
                .with(csrf()))
                .andExpect(status().isOk());
    }

    /** #108 PRESERVE: el registro sin discriminador {@code type} sigue funcionando. */
    @Test
    void anonimo_puedeRegistrarseSinType() throws Exception {
        ArgumentCaptor<EmpleadorDTO> captor = ArgumentCaptor.forClass(EmpleadorDTO.class);
        when(empleadorService.guardar(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/empleadores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Maria\",\"email\":\"maria@test.com\","
                        + "\"telefono\":\"+5491100000000\",\"password\":\"Secreta123!\"}")
                .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("maria@test.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.type").doesNotExist());

        assertThat(captor.getValue().getPassword()).isEqualTo("Secreta123!");
    }

    /** #108 PRESERVE: la edición sin {@code type} sigue llegando al servicio como EmpleadorDTO. */
    @Test
    @WithMockUser(roles = "EMPLEADOR")
    void empleador_actualizaSinTypeYDevuelveElPerfil() throws Exception {
        ArgumentCaptor<EmpleadorDTO> captor = ArgumentCaptor.forClass(EmpleadorDTO.class);
        when(empleadorService.guardar(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(put("/empleadores/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Maria\",\"email\":\"maria@test.com\",\"telefono\":\"+5491100000000\"}")
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.type").doesNotExist());

        assertThat(captor.getValue().getId()).isEqualTo(1L);
    }

    /** #108 PRESERVE: la respuesta del perfil mantiene exactamente los mismos campos. */
    @Test
    void perfilMantieneElMismoConjuntoDeCampos() throws Exception {
        EmpleadorDTO dto = new EmpleadorDTO();
        dto.setId(1L);
        when(empleadorService.obtenerPorId(1L)).thenReturn(dto);

        String json = mockMvc.perform(get("/empleadores/1"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<String> campos = new ArrayList<>();
        objectMapper.readTree(json).fieldNames().forEachRemaining(campos::add);
        assertThat(campos).containsExactlyInAnyOrder(
                "id", "nombre", "email", "telefono", "habilitado",
                "perfilEmpresarial", "oportunidades");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_puedeEliminarEmpleador() throws Exception {
        mockMvc.perform(delete("/empleadores/1")
                .with(csrf()))
                .andExpect(status().isNoContent());
    }
}
