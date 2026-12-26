package com.al_lado.al_lado_project.dto.usuario;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.AssertTrue;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Destino de deserialización cuando un body de {@code /usuarios} no trae un
 * discriminador {@code type} válido (issue #108).
 *
 * <p>Nunca llega al servicio: su única validación siempre falla, así que
 * {@code @Valid} responde 400 con un mensaje claro en lugar de un error de
 * conversión genérico.</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NONE)
public final class UsuarioSinTipoDTO extends UsuarioDTO {

    @JsonIgnore
    @AssertTrue(message = "Indique el tipo de usuario en 'type': trabajador o empleador.")
    public boolean isTipoIndicado() {
        return false;
    }
}
