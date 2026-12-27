package com.al_lado.al_lado_project.dto.usuario;

import jakarta.validation.constraints.NotBlank;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
// #108: sin discriminador cuando se declara el subtipo concreto (ver UsuarioDTO).
@JsonTypeInfo(use = JsonTypeInfo.Id.NONE)
public class AdministradorDTO extends UsuarioDTO {

    @NotBlank(message = "El nivel de acceso es obligatorio.")
    private String nivelAcceso;
}