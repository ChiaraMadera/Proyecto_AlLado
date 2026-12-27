package com.al_lado.al_lado_project.config;

import com.al_lado.al_lado_project.dto.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Documentación común a todos los endpoints, aplicada por springdoc al generar
 * el spec (sin anotar cada método):
 * <ul>
 *   <li><b>Seguridad</b>: el requisito global {@code bearer-jwt} se quita de las
 *       operaciones públicas según {@code SecurityConfig}; una operación con
 *       {@code @PreAuthorize} siempre exige sesión.</li>
 *   <li><b>Errores</b>: respuestas reutilizables con el esquema
 *       {@link ErrorResponse} (ver {@code GlobalExceptionHandler}), agregadas a
 *       cada operación según su forma. Una {@code @ApiResponse} explícita en el
 *       controlador tiene prioridad.</li>
 *   <li><b>Orden</b>: rutas y respuestas ordenadas para que el export sea estable.</li>
 * </ul>
 */
final class OpenApiContratoGlobal {

    /** Marca interna (no llega al spec) de las operaciones con {@code @PreAuthorize}. */
    static final String MARCA_PRE_AUTHORIZE = "x-al-lado-pre-authorize";

    /**
     * Copia, en el mismo orden, de las reglas de {@code SecurityConfig} que
     * deciden si una ruta es pública (gana la primera que coincide; sin
     * coincidencia exige sesión). {@code OpenApiContractTest} verifica contra la
     * cadena de seguridad real que el spec no se aparte de ella.
     */
    private record Regla(HttpMethod metodo, boolean publica, List<String> patrones) { }

    private static final List<Regla> REGLAS = List.of(
            new Regla(HttpMethod.POST, false, List.of(
                    "/auth/logout", "/auth/password", "/auth/password/verify", "/auth/verificacion-email")),
            new Regla(HttpMethod.GET, false, List.of("/auth/me")),
            new Regla(null, true, List.of("/auth/**")),
            new Regla(HttpMethod.POST, true, List.of("/trabajadores", "/empleadores")),
            new Regla(HttpMethod.GET, false, List.of("/oportunidades/*/contacto")),
            new Regla(HttpMethod.GET, true, List.of(
                    "/oportunidades/**", "/comunicados/**", "/publicidades/**", "/foro/**")),
            new Regla(HttpMethod.POST, true, List.of("/oportunidades/publicas/filtrar")),
            new Regla(HttpMethod.POST, false, List.of("/oportunidades/filtrar")),
            new Regla(HttpMethod.GET, true, List.of(
                    "/etiquetas/**", "/trabajadores", "/trabajadores/{id}", "/empleadores",
                    "/empleadores/{id}", "/valoraciones/**", "/horarios/**",
                    "/portafolio-items/**", "/perfiles-empresariales/**")));

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private static final Set<PathItem.HttpMethod> MUTANTES = Set.of(
            PathItem.HttpMethod.POST, PathItem.HttpMethod.PUT,
            PathItem.HttpMethod.PATCH, PathItem.HttpMethod.DELETE);

    private static final String ESQUEMA_ERROR = "ErrorResponse";

    private static final Map<String, String[]> ERRORES = Map.of(
            "BadRequest", new String[] {"400", "Petición inválida: validación de campos (detalle en `errors`), "
                    + "cuerpo JSON mal formado, parámetro requerido ausente o regla de negocio violada."},
            "Unauthorized", new String[] {"401", "Sin token, token inválido, vencido o revocado. "
                    + "El rechazo del filtro de seguridad puede llegar sin cuerpo."},
            "Forbidden", new String[] {"403", "Autenticado sin el rol requerido o sin ser titular del recurso."},
            "NotFound", new String[] {"404", "No existe el recurso solicitado."},
            "MethodNotAllowed", new String[] {"405", "Método HTTP no soportado por la ruta (header `Allow`)."},
            "Conflict", new String[] {"409", "Recurso duplicado o violación de integridad de datos."},
            "InternalServerError", new String[] {"500", "Error inesperado; el mensaje es genérico."});

    private OpenApiContratoGlobal() {
    }

    static Operation marcarPreAuthorize(Operation operation, HandlerMethod handler) {
        if (handler.hasMethodAnnotation(PreAuthorize.class)
                || AnnotatedElementUtils.hasAnnotation(handler.getBeanType(), PreAuthorize.class)) {
            operation.addExtension(MARCA_PRE_AUTHORIZE, true);
        }
        return operation;
    }

    static void aplicar(OpenAPI openApi) {
        registrarErrores(openApi.getComponents());
        Paths ordenadas = new Paths();
        new TreeMap<>(openApi.getPaths()).forEach((ruta, item) -> {
            item.readOperationsMap().forEach((metodo, operacion) -> documentar(ruta, metodo, operacion));
            ordenadas.addPathItem(ruta, item);
        });
        openApi.setPaths(ordenadas);
    }

    static boolean esPublica(PathItem.HttpMethod metodo, String ruta) {
        for (Regla regla : REGLAS) {
            boolean metodoCoincide = regla.metodo() == null || regla.metodo().name().equals(metodo.name());
            if (metodoCoincide && regla.patrones().stream().anyMatch(p -> MATCHER.match(p, ruta))) {
                return regla.publica();
            }
        }
        return false;
    }

    private static void registrarErrores(Components components) {
        ModelConverters.getInstance().read(ErrorResponse.class).forEach(components::addSchemas);
        components.setSchemas(new LinkedHashMap<>(new TreeMap<>(components.getSchemas())));
        components.getSchemas().values().forEach(OpenApiContratoGlobal::ordenarPropiedades);
        new TreeMap<>(ERRORES).forEach((nombre, datos) -> components.addResponses(nombre, new ApiResponse()
                .description(datos[1])
                .content(new Content().addMediaType(org.springframework.http.MediaType.APPLICATION_JSON_VALUE,
                        new MediaType().schema(new Schema<>().$ref(ESQUEMA_ERROR))))));
    }

    /**
     * El orden de las propiedades que infiere springdoc (p. ej. de métodos
     * {@code @AssertTrue}) varía entre corridas: se ordenan alfabéticamente.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void ordenarPropiedades(Schema schema) {
        if (schema.getProperties() != null) {
            schema.setProperties(new LinkedHashMap<String, Schema>(new TreeMap<String, Schema>(schema.getProperties())));
        }
        if (schema.getAllOf() != null) {
            ((List<Schema>) schema.getAllOf()).forEach(OpenApiContratoGlobal::ordenarPropiedades);
        }
    }

    private static void documentar(String ruta, PathItem.HttpMethod metodo, Operation operacion) {
        boolean preAuthorize = operacion.getExtensions() != null
                && operacion.getExtensions().remove(MARCA_PRE_AUTHORIZE) != null;
        if (operacion.getExtensions() != null && operacion.getExtensions().isEmpty()) {
            operacion.setExtensions(null);
        }
        boolean publica = !preAuthorize && esPublica(metodo, ruta);
        if (publica) {
            operacion.setSecurity(List.of());
        }

        boolean conEntrada = operacion.getRequestBody() != null
                || (operacion.getParameters() != null && !operacion.getParameters().isEmpty());
        boolean conPathParam = operacion.getParameters() != null
                && operacion.getParameters().stream().anyMatch(p -> "path".equals(p.getIn()));

        ApiResponses respuestas = operacion.getResponses() != null ? operacion.getResponses() : new ApiResponses();
        if (conEntrada) agregar(respuestas, "BadRequest");
        if (!publica) {
            agregar(respuestas, "Unauthorized");
            agregar(respuestas, "Forbidden");
        }
        if (conPathParam) agregar(respuestas, "NotFound");
        if (MUTANTES.contains(metodo)) agregar(respuestas, "Conflict");
        agregar(respuestas, "InternalServerError");

        ApiResponses ordenadas = new ApiResponses();
        new TreeMap<>(respuestas).forEach(ordenadas::addApiResponse);
        operacion.setResponses(ordenadas);
    }

    private static void agregar(ApiResponses respuestas, String nombre) {
        respuestas.putIfAbsent(ERRORES.get(nombre)[0],
                new ApiResponse().$ref("#/components/responses/" + nombre));
    }
}
