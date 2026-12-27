package com.al_lado.al_lado_project.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.al_lado.al_lado_project.controller.trabajo.PostulacionController;
import com.al_lado.al_lado_project.exception.ResourceNotFoundException;
import com.al_lado.al_lado_project.security.config.SecurityConfig;
import com.al_lado.al_lado_project.security.jwt.JwtAuthenticationFilter;
import com.al_lado.al_lado_project.service.trabajo.PostulacionService;

/**
 * Issue #107: un método HTTP no soportado debe responder 405 (con el header
 * {@code Allow}) y una ruta inexistente 404, ambos con el formato
 * {@code ErrorResponse}, en lugar de caer en el 500 genérico.
 */
@WebMvcTest(PostulacionController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class MetodoNoSoportadoTest {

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
    void deletePostulacion_responde405ConAllow() throws Exception {
        mockMvc.perform(delete("/postulaciones/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string(HttpHeaders.ALLOW, "GET"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"))
                .andExpect(jsonPath("$.message").value("El método DELETE no está permitido para este recurso."))
                .andExpect(jsonPath("$.path").value("/postulaciones/1"))
                .andExpect(jsonPath("$.timestamp").exists());

        verifyNoInteractions(postulacionService);
    }

    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void rutaInexistente_responde404() throws Exception {
        mockMvc.perform(get("/ruta-inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No existe el recurso solicitado."))
                .andExpect(jsonPath("$.path").value("/ruta-inexistente"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void jsonMalFormado_responde400SinLlamarAlServicio() throws Exception {
        mockMvc.perform(post("/postulaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\": \"sin cerrar\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("El cuerpo de la petición es inválido o está mal formado."))
                .andExpect(jsonPath("$.path").value("/postulaciones"));

        verify(postulacionService, never()).crearPostulacion(any());
    }

    @Test
    void deleteAnonimo_sigueRespondiendo401() throws Exception {
        mockMvc.perform(delete("/postulaciones/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "TRABAJADOR")
    void recursoNoEncontrado_sigueRespondiendo404ConMensajeDelServicio() throws Exception {
        when(postulacionService.obtenerPorId(99L))
                .thenThrow(new ResourceNotFoundException("Postulación no encontrada con ID: 99"));

        mockMvc.perform(get("/postulaciones/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Postulación no encontrada con ID: 99"))
                .andExpect(jsonPath("$.path").value("/postulaciones/99"));
    }
}
