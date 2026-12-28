package com.al_lado.al_lado_project.docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.al_lado.al_lado_project.controller.auth.AuthController;
import com.al_lado.al_lado_project.controller.trabajo.OportunidadLaboralController;
import com.al_lado.al_lado_project.controller.trabajo.PostulacionController;
import com.al_lado.al_lado_project.controller.usuario.EmpleadorController;
import com.al_lado.al_lado_project.controller.usuario.TrabajadorController;
import com.al_lado.al_lado_project.controller.usuario.UsuarioController;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Documentación de los controladores del flujo principal (#66, segunda tanda):
 * cada operación tiene resumen y un tag legible (no el {@code <x>-controller}
 * que springdoc asigna por defecto), declarado con descripción en el spec.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiFlujoPrincipalTest {

    private static final List<Class<?>> CONTROLADORES = List.of(
            AuthController.class, OportunidadLaboralController.class, PostulacionController.class,
            UsuarioController.class, TrabajadorController.class, EmpleadorController.class);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    /** Prefijo del operationId que deriva {@code OpenApiContratoGlobal}. */
    private static String prefijo(Class<?> controlador) {
        return StringUtils.uncapitalize(controlador.getSimpleName().replaceFirst("Controller$", ""));
    }

    @Test
    void operacionesDelFlujoPrincipalTienenResumenYTag() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode spec = new ObjectMapper().readTree(json);

        Set<String> prefijos = CONTROLADORES.stream().map(OpenApiFlujoPrincipalTest::prefijo)
                .collect(Collectors.toSet());
        Set<String> tagsDeclarados = new HashSet<>();
        spec.path("tags").forEach(t -> {
            if (!t.path("description").asText().isBlank()) tagsDeclarados.add(t.path("name").asText());
        });

        List<String> problemas = new ArrayList<>();
        int cubiertas = 0;
        for (var ruta : (Iterable<Map.Entry<String, JsonNode>>) spec.get("paths")::fields) {
            for (var op : (Iterable<Map.Entry<String, JsonNode>>) ruta.getValue()::fields) {
                String id = op.getValue().path("operationId").asText();
                if (prefijos.stream().noneMatch(p -> id.startsWith(p)
                        && id.length() > p.length() && Character.isUpperCase(id.charAt(p.length())))) {
                    continue;
                }
                cubiertas++;
                String clave = op.getKey().toUpperCase() + " " + ruta.getKey();
                if (op.getValue().path("summary").asText().isBlank()) problemas.add(clave + " sin summary");
                JsonNode tags = op.getValue().path("tags");
                if (tags.isEmpty()) problemas.add(clave + " sin tag");
                tags.forEach(t -> {
                    if (t.asText().endsWith("-controller")) problemas.add(clave + " con tag por defecto " + t.asText());
                    else if (!tagsDeclarados.contains(t.asText())) problemas.add(clave + " tag sin descripción " + t.asText());
                });
            }
        }
        assertEquals(List.of(), problemas);

        long handlers = handlerMapping.getHandlerMethods().values().stream()
                .filter(h -> CONTROLADORES.contains(h.getBeanType()))
                .count();
        assertEquals(handlers, cubiertas, "cada handler de los 6 controladores aparece en el spec");
    }
}
