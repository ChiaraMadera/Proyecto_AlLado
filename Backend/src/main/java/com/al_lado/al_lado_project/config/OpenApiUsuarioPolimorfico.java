package com.al_lado.al_lado_project.config;

import com.al_lado.al_lado_project.dto.usuario.UsuarioDTO;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Discriminator;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Describe el discriminador {@code type} de {@link UsuarioDTO} solo donde
 * Jackson lo lee o lo escribe (ver la Javadoc de {@code UsuarioDTO}):
 * <ul>
 *   <li>cuerpos de entrada declarados como {@code UsuarioDTO}
 *       ({@code PUT /usuarios/{id}}): {@code type} obligatorio;</li>
 *   <li>colecciones de {@code UsuarioDTO} ({@code GET /usuarios}): cada
 *       elemento trae {@code type}.</li>
 * </ul>
 * <p>springdoc lo pone en el esquema base, y {@code TrabajadorDTO}/
 * {@code EmpleadorDTO} lo heredan por {@code allOf} aunque {@code /trabajadores}
 * y {@code /empleadores} ni lo exigen ni lo emiten (los subtipos anulan el
 * tipado con {@code @JsonTypeInfo(use = NONE)}). Por eso se quita del base y se
 * declara, con su {@code mapping}, en esos {@code oneOf}. Un objeto suelto
 * ({@code GET /usuarios/{id}}) se escribe sin {@code type}: su {@code oneOf}
 * queda sin discriminador. Los nombres salen de {@code @JsonSubTypes}.</p>
 */
final class OpenApiUsuarioPolimorfico {

    private static final String PREFIJO = "#/components/schemas/";

    private OpenApiUsuarioPolimorfico() {
    }

    static void aplicar(OpenAPI openApi) {
        String propiedad = UsuarioDTO.class.getAnnotation(JsonTypeInfo.class).property();
        Map<String, String> mapping = new TreeMap<>();
        for (JsonSubTypes.Type tipo : UsuarioDTO.class.getAnnotation(JsonSubTypes.class).value()) {
            mapping.put(tipo.name(), PREFIJO + tipo.value().getSimpleName());
        }
        Set<String> refs = Set.copyOf(mapping.values());

        Schema<?> base = openApi.getComponents().getSchemas().get(UsuarioDTO.class.getSimpleName());
        if (base != null) {
            base.setDiscriminator(null);
            if (base.getProperties() != null) base.getProperties().remove(propiedad);
            if (base.getRequired() != null) {
                List<String> requeridos = new ArrayList<>(base.getRequired());
                requeridos.remove(propiedad);
                base.setRequired(requeridos.isEmpty() ? null : requeridos);
            }
        }

        openApi.getPaths().values().forEach(item -> item.readOperations().forEach(op -> {
            if (op.getRequestBody() != null) {
                reemplazar(op.getRequestBody().getContent(), refs, propiedad, mapping, false);
            }
            if (op.getResponses() != null) {
                op.getResponses().values().forEach(r -> reemplazar(r.getContent(), refs, propiedad, mapping, true));
            }
        }));
    }

    @SuppressWarnings("rawtypes")
    private static void reemplazar(Content content, Set<String> refs, String propiedad,
                                   Map<String, String> mapping, boolean soloColecciones) {
        if (content == null) return;
        content.values().forEach(media -> {
            Schema schema = media.getSchema();
            if (schema == null) return;
            if (!soloColecciones && esUsuario(schema, refs)) {
                media.setSchema(conDiscriminador(propiedad, mapping));
            } else if (schema.getItems() != null && esUsuario(schema.getItems(), refs)) {
                schema.setItems(conDiscriminador(propiedad, mapping));
            }
        });
    }

    @SuppressWarnings("rawtypes")
    private static boolean esUsuario(Schema schema, Set<String> refs) {
        List<Schema> oneOf = schema.getOneOf();
        return oneOf != null
                && oneOf.stream().map(Schema::get$ref).collect(Collectors.toSet()).equals(refs);
    }

    /** Esquema nuevo: el {@code oneOf} original puede estar compartido con respuestas sueltas. */
    private static Schema<?> conDiscriminador(String propiedad, Map<String, String> mapping) {
        ComposedSchema schema = new ComposedSchema();
        mapping.values().forEach(ref -> schema.addOneOfItem(new Schema<>().$ref(ref)));
        StringSchema tipo = new StringSchema();
        tipo.setEnum(List.copyOf(mapping.keySet()));
        schema.addProperty(propiedad, tipo);
        schema.setRequired(List.of(propiedad));
        Discriminator discriminador = new Discriminator().propertyName(propiedad);
        mapping.forEach(discriminador::mapping);
        schema.setDiscriminator(discriminador);
        return schema;
    }
}
