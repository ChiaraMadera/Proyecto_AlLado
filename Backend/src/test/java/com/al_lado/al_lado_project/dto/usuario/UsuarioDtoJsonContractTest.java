package com.al_lado.al_lado_project.dto.usuario;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.http.MockHttpOutputMessage;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #108: contrato JSON de los DTO de usuario tal como los escribe/lee Spring MVC.
 *
 * <p>Los subtipos y sus listas no llevan {@code type}; solo una colección declarada
 * como {@code List<UsuarioDTO>} (GET /usuarios) lo emite (decisión L7). Al leer
 * {@code UsuarioDTO}, todo lo que no sea {@code trabajador}/{@code empleador} cae en
 * {@link UsuarioSinTipoDTO}.</p>
 */
class UsuarioDtoJsonContractTest {

    private final ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
    private final MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter(mapper);

    private static Type tipo(ParameterizedTypeReference<?> ref) {
        return ref.getType();
    }

    private JsonNode escribir(Object valor, Type declarado) throws Exception {
        MockHttpOutputMessage salida = new MockHttpOutputMessage();
        converter.write(valor, declarado, MediaType.APPLICATION_JSON, salida);
        return mapper.readTree(salida.getBodyAsString(StandardCharsets.UTF_8));
    }

    private Object leer(String json, Type declarado) throws Exception {
        MockHttpInputMessage entrada = new MockHttpInputMessage(json.getBytes(StandardCharsets.UTF_8));
        entrada.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return converter.read(declarado, null, entrada);
    }

    private static <T extends UsuarioDTO> T conId(T dto, long id) {
        dto.setId(id);
        dto.setNombre("N" + id);
        return dto;
    }

    @Test
    void subtiposSueltosNoEmitenType() throws Exception {
        assertThat(escribir(conId(new TrabajadorDTO(), 1), TrabajadorDTO.class).has("type")).isFalse();
        assertThat(escribir(conId(new EmpleadorDTO(), 2), EmpleadorDTO.class).has("type")).isFalse();
        AdministradorDTO admin = conId(new AdministradorDTO(), 3);
        admin.setNivelAcceso("TOTAL");
        assertThat(escribir(admin, AdministradorDTO.class).has("type")).isFalse();
    }

    @Test
    void usuarioDtoSueltoNoEmiteType() throws Exception {
        JsonNode json = escribir(conId(new TrabajadorDTO(), 1), UsuarioDTO.class);

        assertThat(json.has("type")).isFalse();
        assertThat(json.get("id").asLong()).isEqualTo(1);
    }

    @Test
    void listasDeSubtiposNoEmitenType() throws Exception {
        JsonNode trabajadores = escribir(List.of(conId(new TrabajadorDTO(), 1)),
                tipo(new ParameterizedTypeReference<List<TrabajadorDTO>>() {}));
        JsonNode empleadores = escribir(List.of(conId(new EmpleadorDTO(), 2)),
                tipo(new ParameterizedTypeReference<List<EmpleadorDTO>>() {}));
        AdministradorDTO admin = conId(new AdministradorDTO(), 3);
        JsonNode administradores = escribir(List.of(admin),
                tipo(new ParameterizedTypeReference<List<AdministradorDTO>>() {}));

        assertThat(trabajadores.get(0).has("type")).isFalse();
        assertThat(empleadores.get(0).has("type")).isFalse();
        assertThat(administradores.get(0).has("type")).isFalse();
    }

    /** Decisión L7 ("Dejarlo y documentarlo"): GET /usuarios emite el discriminador. */
    @Test
    void listaDeUsuarioDtoEmiteTypePorElemento() throws Exception {
        JsonNode lista = escribir(List.of(conId(new TrabajadorDTO(), 1), conId(new EmpleadorDTO(), 2)),
                tipo(new ParameterizedTypeReference<List<UsuarioDTO>>() {}));

        assertThat(lista.get(0).get("type").asText()).isEqualTo("trabajador");
        assertThat(lista.get(1).get("type").asText()).isEqualTo("empleador");
    }

    @Test
    void subtiposSeLeenSinType() throws Exception {
        String json = "{\"nombre\":\"Ana\",\"email\":\"a@x.com\",\"telefono\":\"1\",\"nivelAcceso\":\"TOTAL\"}";

        assertThat(leer(json, TrabajadorDTO.class)).isInstanceOf(TrabajadorDTO.class);
        assertThat(leer(json, EmpleadorDTO.class)).isInstanceOf(EmpleadorDTO.class);
        AdministradorDTO admin = (AdministradorDTO) leer(json, AdministradorDTO.class);
        assertThat(admin.getNivelAcceso()).isEqualTo("TOTAL");
    }

    @Test
    void usuarioDtoConTypeValidoLeeElSubtipo() throws Exception {
        assertThat(leer("{\"type\":\"trabajador\"}", UsuarioDTO.class)).isInstanceOf(TrabajadorDTO.class);
        assertThat(leer("{\"type\":\"empleador\"}", UsuarioDTO.class)).isInstanceOf(EmpleadorDTO.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"type\":\"administrador\",\"nombre\":\"Ana\"}",
            "{\"nombre\":\"Ana\"}",
            "{\"type\":null,\"nombre\":\"Ana\"}",
            "{\"type\":\"TRABAJADOR\",\"nombre\":\"Ana\"}"
    })
    void usuarioDtoSinTypeValidoCaeEnUsuarioSinTipo(String json) throws Exception {
        Object leido = leer(json, UsuarioDTO.class);

        assertThat(leido).isExactlyInstanceOf(UsuarioSinTipoDTO.class);
        assertThat(((UsuarioDTO) leido).getNombre()).isEqualTo("Ana");
    }
}
