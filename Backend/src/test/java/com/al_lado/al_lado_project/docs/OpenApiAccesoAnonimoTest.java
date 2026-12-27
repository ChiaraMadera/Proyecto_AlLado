package com.al_lado.al_lado_project.docs;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * El spec OpenAPI es público en sus dos formatos (JSON y YAML), sin abrir
 * otras rutas: un endpoint protegido sigue exigiendo token.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiAccesoAnonimoTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void specYamlEsPublico() throws Exception {
        mockMvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(startsWith("openapi: 3.")));
    }

    @Test
    void specJsonSigueSiendoPublico() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());
    }

    @Test
    void soloLasRutasExactasDelSpecSonPublicas() throws Exception {
        for (String ruta : new String[] {
                "/v3/api-docs.yml", "/v3/api-docs.json", "/v3/api-docs.yaml/x", "/v3/api-docs.yamlx"}) {
            mockMvc.perform(get(ruta)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void endpointProtegidoSigueExigiendoToken() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isUnauthorized());
    }
}
