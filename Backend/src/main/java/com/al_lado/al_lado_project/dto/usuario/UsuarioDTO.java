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
 * con los mismos nombres que usa la entidad {@code Usuario}. Solo se aceptan
 * {@code trabajador} y {@code empleador}: los administradores se gestionan en
 * {@code /administradores}, así que {@code administrador} no se registra aquí y
 * nadie puede fijar un nivel de acceso por {@code /usuarios}. El body de entrada
 * exige {@code type}: si falta o no es uno de esos dos se deserializa como
 * {@link UsuarioSinTipoDTO}, que la validación rechaza con 400. El servicio, además,
 * exige que coincida con el tipo del usuario guardado (el rol no cambia por aquí).
 * En la salida solo aparece cuando la respuesta es una colección de
 * {@code UsuarioDTO}: {@code GET /usuarios} emite {@code "type"} en cada elemento
 * (decisión aceptada y documentada); los objetos sueltos, incluido
 * {@code GET /usuarios/{id}}, se escriben con su clase concreta, sin discriminador.
 * Esa lista solo contiene trabajadores y empleadores (el servicio no consulta
 * administradores), así que nunca aparece un {@code type} sin nombre registrado.</p>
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
        @JsonSubTypes.Type(value = TrabajadorDTO.class, name = "trabajador")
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