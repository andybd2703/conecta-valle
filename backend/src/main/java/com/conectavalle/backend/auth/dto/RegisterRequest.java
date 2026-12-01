package com.conectavalle.backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100)
    String firstName,

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 100)
    String lastName,

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es válido")
    @Size(max = 254)
    String email,

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(
        min = 12,
        max = 72,
        message = "La contraseña debe tener entre 12 y 72 caracteres"
    )
    String password

) {
}