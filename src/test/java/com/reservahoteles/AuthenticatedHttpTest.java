package com.reservahoteles;

import com.reservahoteles.model.*;
import com.reservahoteles.repository.UsuarioRepository;
import com.reservahoteles.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import java.util.UUID;

abstract class AuthenticatedHttpTest extends ApiTestBase {
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtUtil jwt;

    @BeforeEach
    void autenticarAdministrador() {
        String nombre = "crud-admin";
        if (usuarios.findByUsername(nombre).isEmpty()) {
            usuarios.saveAndFlush(new Usuario(nombre, encoder.encode(UUID.randomUUID().toString()), Rol.ADMIN));
        }
        String token = jwt.generateToken(nombre);
        http.getRestTemplate().setInterceptors(List.of((request, body, execution) -> {
            request.getHeaders().setBearerAuth(token);
            return execution.execute(request, body);
        }));
    }
}
