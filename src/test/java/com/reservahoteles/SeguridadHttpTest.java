package com.reservahoteles;

import com.fasterxml.jackson.databind.JsonNode;
import com.reservahoteles.model.*;
import com.reservahoteles.repository.UsuarioRepository;
import com.reservahoteles.security.*;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.Instant;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class SeguridadHttpTest extends ApiTestBase {
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtUtil jwt;
    String username;
    String password;
    Usuario usuario;

    @BeforeEach
    void preparar() {
        http.getRestTemplate().setInterceptors(List.of());
        username = "qa-" + UUID.randomUUID();
        password = UUID.randomUUID().toString();
        usuario = usuarios.saveAndFlush(new Usuario(username, encoder.encode(password), Rol.USER));
    }

    @AfterEach
    void limpiar() { usuarios.deleteById(usuario.getId()); }

    ResponseEntity<JsonNode> login(String nombre, String clave) {
        return http.postForEntity("/auth/login", Map.of("username", nombre, "password", clave), JsonNode.class);
    }

    ResponseEntity<JsonNode> pedir(HttpMethod metodo, String ruta, String token, Object datos) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) headers.setBearerAuth(token);
        return http.exchange(ruta, metodo, new HttpEntity<>(datos, headers), JsonNode.class);
    }

    @Test
    void loginCorrectoDevuelveJwtYContrasenaSoloSeGuardaComoHash() {
        var respuesta = login(username, password);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getHeaders().getCacheControl()).contains("no-store");
        assertThat(respuesta.getBody().get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(respuesta.getBody().get("expiresIn").asLong()).isEqualTo(3600);
        String token = respuesta.getBody().get("token").asText();
        assertThat(jwt.extractUsername(token)).isEqualTo(username);
        assertThat(pedir(HttpMethod.GET, "/api/habitaciones", token, null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(usuario.getPasswordHash()).isNotEqualTo(password).startsWith("$2");
        assertThat(encoder.matches(password, usuario.getPasswordHash())).isTrue();
        assertThat(respuesta.getBody().has("password")).isFalse();
        assertThat(respuesta.getHeaders().get("Set-Cookie")).isNull();
    }

    @Test
    void loginIncorrectoInexistenteDeshabilitadoYJsonInvalido() {
        assertThat(login(username, "incorrecta").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(login("no-existe", password).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        usuario.setEnabled(false);
        usuarios.saveAndFlush(usuario);
        assertThat(login(username, password).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(login("", "").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(login(username, "x".repeat(73)).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(login(username, "ñ".repeat(40)).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void sinTokenYTokensInvalidosExpiradosOSinClaimsDevuelven401() {
        for (String ruta : List.of("/api/estado", "/api/habitaciones", "/api/reservaciones")) {
            var respuesta = pedir(HttpMethod.GET, ruta, null, null);
            assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(respuesta.getHeaders().getFirst("WWW-Authenticate")).isEqualTo("Bearer");
        }
        Instant ahora = Instant.now();
        String expirado = Jwts.builder().issuer("reserva-hoteles-api").subject(username)
                .expiration(Date.from(ahora.minusSeconds(5))).signWith(KEY).compact();
        String firmaAjena = Jwts.builder().issuer("reserva-hoteles-api").subject(username)
                .expiration(Date.from(ahora.plusSeconds(60))).signWith(Jwts.SIG.HS256.key().build()).compact();
        String emisorAjeno = Jwts.builder().issuer("otra-api").subject(username)
                .expiration(Date.from(ahora.plusSeconds(60))).signWith(KEY).compact();
        String sinCaducidad = Jwts.builder().issuer("reserva-hoteles-api").subject(username).signWith(KEY).compact();
        String sinUsuario = Jwts.builder().issuer("reserva-hoteles-api")
                .expiration(Date.from(ahora.plusSeconds(60))).signWith(KEY).compact();
        for (String token : List.of("invalido", "", expirado, firmaAjena, emisorAjeno, sinCaducidad, sinUsuario)) {
            assertThat(pedir(HttpMethod.GET, "/api/habitaciones", token, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
    }

    @Test
    void userRecibe403EnEscrituraDeHabitacionesYAdminTieneAcceso() {
        String token = login(username, password).getBody().get("token").asText();
        Map<String, Object> datos = Map.of("numero", UUID.randomUUID().toString().substring(0, 15),
                "tipo", "Doble", "capacidad", 2, "tarifaPorNoche", 800, "activa", true);
        assertThat(pedir(HttpMethod.POST, "/api/habitaciones", token, datos).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(pedir(HttpMethod.PUT, "/api/habitaciones/999999", token, datos).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(pedir(HttpMethod.DELETE, "/api/habitaciones/999999", token, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        // El filtro consulta el rol actual en BD; no confia en un rol enviado por el cliente.
        usuario.setRol(Rol.ADMIN);
        usuarios.saveAndFlush(usuario);
        var creada = pedir(HttpMethod.POST, "/api/habitaciones", token, datos);
        assertThat(creada.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long id = creada.getBody().get("id").asLong();
        usuario.setRol(Rol.USER);
        usuarios.saveAndFlush(usuario);
        assertThat(pedir(HttpMethod.DELETE, "/api/habitaciones/" + id, token, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        usuario.setRol(Rol.ADMIN);
        usuarios.saveAndFlush(usuario);
        assertThat(pedir(HttpMethod.DELETE, "/api/habitaciones/" + id, token, null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void tokenDeUsuarioDeshabilitadoOEliminadoDejaDeFuncionar() {
        String token = jwt.generateToken(username);
        usuario.setEnabled(false);
        usuarios.saveAndFlush(usuario);
        assertThat(pedir(HttpMethod.GET, "/api/estado", token, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        usuarios.deleteById(usuario.getId());
        assertThat(pedir(HttpMethod.GET, "/api/estado", token, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        // El cleanup tolera que el usuario ya se haya eliminado.
    }

    @Test
    void rutasSwaggerSonPublicasYElRestoRequiereAutenticacion() {
        // Swagger aun no esta instalado: estas rutas devuelven 404, no 401/403.
        for (String ruta : List.of("/swagger-ui.html", "/swagger-ui/index.html", "/v3/api-docs", "/v3/api-docs/swagger-config")) {
            assertThat(pedir(HttpMethod.GET, ruta, null, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }
        assertThat(pedir(HttpMethod.GET, "/api/ruta-inexistente", null, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(pedir(HttpMethod.GET, "/api/ruta-inexistente", jwt.generateToken(username), null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void claveDebilYDuracionInvalidaSeRechazan() {
        assertThatThrownBy(() -> new JwtUtil(Encoders.BASE64.encode(new byte[16]), 3600))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JwtUtil(Encoders.BASE64.encode(KEY.getEncoded()), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void inicializacionGuardaBcryptYNoSobrescribeUsuariosExistentes() {
        usuarios.deleteById(usuario.getId());
        new BootstrapUser(usuarios, encoder, username, password, Rol.ADMIN).run(null);
        usuario = usuarios.findByUsername(username).orElseThrow();
        String hash = usuario.getPasswordHash();
        assertThat(encoder.matches(password, hash)).isTrue();
        assertThat(usuario.getRol()).isEqualTo(Rol.ADMIN);
        new BootstrapUser(usuarios, encoder, username, UUID.randomUUID().toString(), Rol.USER).run(null);
        assertThat(usuarios.findByUsername(username).orElseThrow().getPasswordHash()).isEqualTo(hash);
        assertThat(usuarios.findByUsername(username).orElseThrow().getRol()).isEqualTo(Rol.ADMIN);
    }

    @Test
    void inicializacionRechazaContrasenasCortasYMayoresAlLimiteDeBcrypt() {
        assertThatThrownBy(() -> new BootstrapUser(usuarios, encoder, username, "corta", Rol.ADMIN).run(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BootstrapUser(usuarios, encoder, username, "ñ".repeat(40), Rol.ADMIN).run(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
