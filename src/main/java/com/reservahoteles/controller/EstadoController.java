package com.reservahoteles.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Estado", description = "Comprobar acceso autenticado a la aplicacion.")
@SecurityRequirement(name = "bearerAuth")
public class EstadoController {
    @GetMapping("/api/estado")
    @Operation(summary = "Consultar estado", description = "Devuelve OK cuando la aplicacion responde y el token es valido.")
    @ApiResponse(responseCode = "200", description = "Aplicacion disponible")
    @ApiResponse(responseCode = "401", description = "Token ausente, invalido o vencido", content = @Content)
    @ApiResponse(responseCode = "403", description = "Usuario sin rol permitido", content = @Content)
    public Map<String, String> estado() {
        return Map.of("aplicacion", "Reserva-Hoteles", "estado", "OK");
    }
}
