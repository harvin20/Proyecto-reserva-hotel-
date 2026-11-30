package com.reservahoteles.controller;

import com.reservahoteles.dto.LoginRequest;
import com.reservahoteles.dto.TokenResponse;
import com.reservahoteles.security.JwtUtil;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticacion", description = "Iniciar sesion y obtener el token para Authorize.")
@SecurityRequirements
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion", description = "Usa tus credenciales locales. Copia el campo token de la respuesta en Authorize, sin escribir Bearer.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                    {"username":"admin-hotel","password":"REEMPLAZA_CON_TU_CONTRASENA_LOCAL"}
                    """))))
    @ApiResponse(responseCode = "200", description = "Token JWT, tipo Bearer y duracion en segundos")
    @ApiResponse(responseCode = "400", description = "Campos vacios o formato invalido", content = @Content)
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o usuario deshabilitado", content = @Content)
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        if (request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas");
        }
        try {
            var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
            var body = new TokenResponse(jwtUtil.generateToken(authentication.getName()),
                "Bearer", jwtUtil.getExpirationSeconds());
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas");
        }
    }
}
