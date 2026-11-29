package com.reservahoteles.security;

import com.reservahoteles.repository.UsuarioRepository;
import com.reservahoteles.model.Usuario;
import com.reservahoteles.model.Rol;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(name = "app.auth.bootstrap.enabled", havingValue = "true")
public class BootstrapUser implements ApplicationRunner {
    private final UsuarioRepository users;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;
    private final Rol rol;

    public BootstrapUser(UsuarioRepository users, PasswordEncoder encoder,
                         @Value("${app.auth.bootstrap.username:}") String username,
                         @Value("${app.auth.bootstrap.password:}") String password,
                         @Value("${app.auth.bootstrap.role:USER}") Rol rol) {
        this.users = users;
        this.encoder = encoder;
        this.username = username;
        this.password = password;
        this.rol = rol;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (username.isBlank() || username.length() > 100 || password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Configure un usuario y password validos para inicializar el acceso");
        }
        if (users.findByUsername(username).isEmpty()) {
            users.save(new Usuario(username, encoder.encode(password), rol));
        }
    }
}
