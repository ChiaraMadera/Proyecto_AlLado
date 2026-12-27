package com.al_lado.al_lado_project.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Documentación OpenAPI: título/versión y esquema Bearer JWT para que el
 * botón "Authorize" de Swagger UI emita el header Authorization.
 *
 * <p>Lo que aplica a todos los endpoints (qué operaciones son públicas y las
 * respuestas de error comunes) se agrega en {@link OpenApiContratoGlobal}; el
 * spec exportado se versiona en {@code Backend/docs/openapi.yaml}.</p>
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearer-jwt";

    @Bean
    public OpenAPI alLadoOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AlLado API")
                        .version("1.0")
                        .description("Plataforma barrial de oportunidades laborales: "
                                + "auth JWT, ofertas, postulaciones, perfiles, comunidad y administración. "
                                + "Roles: ADMIN, EMPLEADOR, TRABAJADOR. "
                                + "Las operaciones mutantes exigen ser titular del recurso o admin.\n\n"
                                + "**Autenticación:** header `Authorization: Bearer <token>` (obtenido en "
                                + "`POST /auth/login`). Las operaciones sin candado son públicas.\n\n"
                                + "**Errores:** los errores comunes se describen en `components.responses` "
                                + "con el esquema `ErrorResponse`. Un método HTTP no declarado para una ruta "
                                + "responde `405` (`MethodNotAllowed`) con el header `Allow`; una ruta "
                                + "inexistente responde `404`."))
                // URL relativa: el spec no depende del host que lo sirve (Swagger UI
                // la resuelve contra su propio origen) y el export es reproducible.
                .servers(List.of(new Server().url("/").description("Mismo origen que sirve la API")))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }

    @Bean
    public OperationCustomizer marcarOperacionesConPreAuthorize() {
        return OpenApiContratoGlobal::marcarPreAuthorize;
    }

    @Bean
    public OpenApiCustomizer contratoGlobal() {
        return OpenApiContratoGlobal::aplicar;
    }
}
