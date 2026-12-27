package com.al_lado.al_lado_project.docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Contrato OpenAPI versionado (#66, AL-DOC-002).
 *
 * <p>Levanta la aplicación completa sobre H2 (propiedades de
 * {@code src/test/resources}, sin PostgreSQL) y pide a springdoc el spec en
 * {@code /v3/api-docs.yaml}.</p>
 * <ul>
 *   <li>Con {@code -Dopenapi.export=true} escribe {@code docs/openapi.yaml}.</li>
 *   <li>Sin esa propiedad (corrida normal de {@code ./mvnw test}) falla si el
 *       archivo versionado no coincide con el generado.</li>
 * </ul>
 * <p>Además verifica que las operaciones que el spec marca como públicas
 * ({@code security: []}) sean las que la cadena de seguridad real deja pasar
 * sin token.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

    static final Path SPEC = Path.of("docs", "openapi.yaml");
    static final String REGENERAR =
            "cd Backend && ./mvnw test -Dtest=OpenApiContractTest -Dopenapi.export=true";

    @Autowired
    private MockMvc mockMvc;

    private String generarSpec() throws Exception {
        // SecurityConfig libera /v3/api-docs/** pero no la variante .yaml: se pide
        // con un usuario cualquiera (el contenido del spec no depende de él).
        return mockMvc.perform(get("/v3/api-docs.yaml").with(user("openapi")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    /**
     * Pide cada operación sin token (path y query params requeridos = 1, sin
     * cuerpo): una
     * operación pública no puede responder 401/403 y una protegida sí debe.
     */
    @Test
    void operacionesPublicasDelSpecCoincidenConSecurityConfig() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs").with(user("openapi")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode paths = new ObjectMapper().readTree(json).get("paths");
        Set<Integer> rechazos = Set.of(401, 403);
        List<String> inconsistentes = new ArrayList<>();
        int publicas = 0;

        for (var ruta : (Iterable<java.util.Map.Entry<String, JsonNode>>) paths::fields) {
            String url = ruta.getKey().replaceAll("\\{[^}]+}", "1");
            for (var op : (Iterable<java.util.Map.Entry<String, JsonNode>>) ruta.getValue()::fields) {
                JsonNode security = op.getValue().get("security");
                boolean publica = security != null && security.isEmpty();
                publicas += publica ? 1 : 0;
                var peticion = request(HttpMethod.valueOf(op.getKey().toUpperCase()), url);
                // Los query params requeridos se resuelven antes que @PreAuthorize.
                for (JsonNode param : op.getValue().path("parameters")) {
                    if ("query".equals(param.path("in").asText()) && param.path("required").asBoolean()) {
                        peticion.param(param.get("name").asText(), "1");
                    }
                }
                int estado = mockMvc.perform(peticion).andReturn().getResponse().getStatus();
                if (publica == rechazos.contains(estado)) {
                    inconsistentes.add(op.getKey().toUpperCase() + " " + ruta.getKey()
                            + (publica ? " (pública en el spec)" : " (protegida en el spec)")
                            + " -> " + estado + " sin token");
                }
            }
        }

        assertTrue(publicas > 0, "El spec no marca ninguna operación pública");
        assertEquals(List.of(), inconsistentes,
                "Las reglas públicas de OpenApiContratoGlobal no coinciden con SecurityConfig");
    }

    @Test
    void specVersionadoCoincideConElGenerado() throws Exception {
        String generado = generarSpec();

        if (Boolean.getBoolean("openapi.export")) {
            Files.createDirectories(SPEC.getParent());
            Files.writeString(SPEC, generado, StandardCharsets.UTF_8);
            return;
        }

        assertTrue(Files.exists(SPEC),
                "Falta " + SPEC.toAbsolutePath() + ". Generalo con: " + REGENERAR);
        List<String> versionado = Files.readAllLines(SPEC, StandardCharsets.UTF_8);
        List<String> actual = generado.lines().toList();
        int max = Math.max(versionado.size(), actual.size());
        for (int i = 0; i < max; i++) {
            String esperado = i < versionado.size() ? versionado.get(i) : "<fin de archivo>";
            String obtenido = i < actual.size() ? actual.get(i) : "<fin de archivo>";
            if (!esperado.equals(obtenido)) {
                fail(SPEC + " está desactualizado respecto del código (línea " + (i + 1) + ").\n"
                        + "  versionado: " + esperado + "\n"
                        + "  generado:   " + obtenido + "\n"
                        + "Regeneralo con: " + REGENERAR);
            }
        }
    }
}
