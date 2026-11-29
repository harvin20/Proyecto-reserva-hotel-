package com.reservahoteles.security;

import com.reservahoteles.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioDetailsService implements UserDetailsService {
    private final UsuarioRepository repository;

    public UsuarioDetailsService(UsuarioRepository repository) { this.repository = repository; }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        var usuario = repository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("Credenciales invalidas"));
        return User.withUsername(usuario.getUsername())
            .password(usuario.getPasswordHash())
            .roles(usuario.getRol().name())
            .disabled(!usuario.isEnabled())
            .build();
    }
}
