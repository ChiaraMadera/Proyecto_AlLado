package com.al_lado.al_lado_project.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.al_lado.al_lado_project.controller.trabajo.PostulacionController;
import com.al_lado.al_lado_project.security.config.SecurityConfig;
import com.al_lado.al_lado_project.security.jwt.JwtAuthenticationFilter;
import com.al_lado.al_lado_project.service.trabajo.PostulacionService;

/**
 * Regresión de la issue #101 (BUG-01, TC-POS-004): POST /postulaciones con
 * remuneración pretendida negativa debe responder 400 de validación y no llegar
 * al servicio (nada se persiste).
 */
@WebMvcTest(PostulacionController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class RegresionPostulacionRemuneracionNegativaTest {

    private static final String MENSAJE_REMUNERACION = "La remuneración pretendida debe ser un monto mayor a cero.";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PostulacionService postulacionService;

    @MockBean
    private com.al_lado.al_lado_project.security.jwt.JwtUtils jwtUtils;

    @MockBean
    private com.al_lado.al_lado_project.security.service.UserDetailsServiceImpl userDetailsService;

    @MockBean
    private com.al_lado.al_lado_project.repository.seguridad.TokenRevocadoRepository tokenRevocadoRepository;

    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void remuneracionNegativa_responde400YNoLlamaAlServicio() throws Exception {
        String body = """
            {"titulo":"Reparacion electrica","contenido":"Tengo experiencia","autor":{"id":3},
             "oportunidadLaboral":{"id":6},"remuneracionPretendida":-15000.0}
            """;

        mockMvc.perform(post("/postulaciones").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.errors.remuneracionPretendida").value(MENSAJE_REMUNERACION))
                .andExpect(jsonPath("$.path").value("/postulaciones"));

        verify(postulacionService, never()).crearPostulacion(any());
    }

    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void cuerpoLiteralDeLaIssue_responde400ConErrorDeRemuneracion() throws Exception {
        String body = """
            {"remuneracionPretendida": -15000.0, "oportunidadLaboral": {"id": 6}, "autor": {"id": 3}}
            """;

        mockMvc.perform(post("/postulaciones").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.remuneracionPretendida").value(MENSAJE_REMUNERACION));

        verify(postulacionService, never()).crearPostulacion(any());
    }

    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void remuneracionCero_tambienSeRechaza() throws Exception {
        String body = """
            {"titulo":"Reparacion electrica","contenido":"Tengo experiencia","autor":{"id":3},
             "oportunidadLaboral":{"id":6},"remuneracionPretendida":0}
            """;

        mockMvc.perform(post("/postulaciones").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.remuneracionPretendida").value(MENSAJE_REMUNERACION));

        verify(postulacionService, never()).crearPostulacion(any());
    }
}
