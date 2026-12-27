package com.al_lado.al_lado_project.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.al_lado.al_lado_project.controller.trabajo.OportunidadLaboralController;
import com.al_lado.al_lado_project.entity.trabajo.OportunidadLaboral;
import com.al_lado.al_lado_project.entity.usuario.Empleador;
import com.al_lado.al_lado_project.mappers.trabajo.OportunidadLaboralMapper;
import com.al_lado.al_lado_project.repository.trabajo.EtiquetaRepository;
import com.al_lado.al_lado_project.repository.trabajo.OportunidadLaboralRepository;
import com.al_lado.al_lado_project.repository.usuario.EmpleadorRepository;
import com.al_lado.al_lado_project.repository.usuario.TrabajadorRepository;
import com.al_lado.al_lado_project.security.config.SecurityConfig;
import com.al_lado.al_lado_project.security.jwt.JwtAuthenticationFilter;
import com.al_lado.al_lado_project.service.trabajo.impl.OportunidadLaboralServiceImpl;
import com.al_lado.al_lado_project.service.usuario.SuscripcionService;

/**
 * Regresión de la issue #102 (BUG-02, TC-DB-002): POST /oportunidades con una
 * categoría inexistente no debe persistir la oportunidad. Usa el servicio real
 * (repositorios simulados) para comprobar que nunca se llama a {@code save}.
 */
@WebMvcTest(OportunidadLaboralController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, OportunidadLaboralServiceImpl.class})
class RegresionOportunidadCategoriaInexistenteTest {

    private static final long EMPLEADOR_ID = 5L;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OportunidadLaboralRepository oportunidadRepository;

    @MockBean
    private EmpleadorRepository empleadorRepository;

    @MockBean
    private EtiquetaRepository etiquetaRepository;

    @MockBean
    private OportunidadLaboralMapper mapper;

    @MockBean
    private TrabajadorRepository trabajadorRepository;

    @MockBean
    private SuscripcionService suscripcionService;

    @MockBean
    private com.al_lado.al_lado_project.security.jwt.JwtUtils jwtUtils;

    @MockBean
    private com.al_lado.al_lado_project.security.service.UserDetailsServiceImpl userDetailsService;

    @MockBean
    private com.al_lado.al_lado_project.repository.seguridad.TokenRevocadoRepository tokenRevocadoRepository;

    private Empleador empleador;

    @BeforeEach
    void setUp() {
        empleador = new Empleador();
        empleador.setId(EMPLEADOR_ID);
        when(empleadorRepository.findByIdForUpdate(EMPLEADOR_ID)).thenReturn(Optional.of(empleador));
        when(mapper.toEntity(any())).thenReturn(new OportunidadLaboral());
        when(suscripcionService.puedePublicarOferta(EMPLEADOR_ID)).thenReturn(true);
        when(etiquetaRepository.findById(99999L)).thenReturn(Optional.empty());
    }

    private RequestPostProcessor comoEmpleador() {
        return authentication(new UsernamePasswordAuthenticationToken(empleador, null, empleador.getAuthorities()));
    }

    @Test
    void categoriaInexistente_responde404YNoPersiste() throws Exception {
        String body = """
            {"titulo":"Prueba de integridad","contenido":"Oferta de prueba",
             "autor":{"id":5},"categoria":{"id":99999}}
            """;

        mockMvc.perform(post("/oportunidades")
                        .with(comoEmpleador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Etiqueta no encontrada con ID: 99999"))
                .andExpect(jsonPath("$.path").value("/oportunidades"));

        verify(etiquetaRepository).findById(99999L);
        verify(oportunidadRepository, never()).save(any());
        verify(etiquetaRepository, never()).save(any());
    }

    @Test
    void cuerpoLiteralDeLaIssue_responde400YNoPersiste() throws Exception {
        String body = """
            {"titulo": "Prueba de integridad", "categoria": {"id": 99999}}
            """;

        mockMvc.perform(post("/oportunidades")
                        .with(comoEmpleador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));

        verify(oportunidadRepository, never()).save(any());
    }
}
