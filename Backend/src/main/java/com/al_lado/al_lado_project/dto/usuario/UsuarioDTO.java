package com.al_lado.al_lado_project.dto.usuario;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Base abstracta de los perfiles de usuario.
 *
 * <p>Issue #108: cuando el tipo declarado es {@code UsuarioDTO} (endpoints
 * {@code /usuarios}), Jackson resuelve el subtipo con el discriminador {@code type},
 * el mismo que usa la entidad {@code Usuario}: {@code trabajador}, {@code empleador}
 * o {@code administrador}. El body de entrada lo exige: si falta o es desconocido se
 * deserializa como {@link UsuarioSinTipoDTO}, que la validación rechaza con 400.
 * En la salida solo aparece cuando la respuesta es una colección de
 * {@code UsuarioDTO} ({@code GET /usuarios}); los objetos sueltos se escriben con
 * su clase concreta, que no lleva discriminador.</p>
 *
 * <p>Cada subtipo concreto anula el tipado con {@code @JsonTypeInfo(use = NONE)}:
 * así los endpoints que declaran el subtipo ({@code /trabajadores},
 * {@code /empleadores}, {@code /administradores}) ni exigen ni emiten {@code type}.</p>
 */
@Data
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type",
        defaultImpl = UsuarioSinTipoDTO.class)
@JsonSubTypes({
        @JsonSubTypes.Type(value = EmpleadorDTO.class, name = "empleador"),
        @JsonSubTypes.Type(value = TrabajadorDTO.class, name = "trabajador"),
        @JsonSubTypes.Type(value = AdministradorDTO.class, name = "administrador")
})
public abstract class UsuarioDTO {

    private Long id;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String nombre;

    @NotBlank(message = "El email es obligatorio.")
    @Email(message = "Formato de email inválido.")
    @Size(max = 150, message = "El email no puede superar los 150 caracteres.")
    private String email;

    @NotBlank(message = "El teléfono es obligatorio.")
    @Size(max = 20, message = "El teléfono no puede superar los 20 caracteres.")
    private String telefono; // RF-01, HU-04: campo teléfono obligatorio con código de país

    // Solo lectura administrativa: indica si la cuenta está suspendida.
    private boolean habilitado;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
}