package com.reservahoteles.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record LoginRequest(
    @NotBlank @Size(max = 100) String username,
    @Schema(description = "Contrasena local del usuario; nunca se devuelve", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotBlank @Size(max = 72) String password
) {}
