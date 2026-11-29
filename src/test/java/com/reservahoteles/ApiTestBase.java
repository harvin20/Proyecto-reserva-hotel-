package com.reservahoteles;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import javax.crypto.SecretKey;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
abstract class ApiTestBase {
    static final SecretKey KEY = Jwts.SIG.HS256.key().build();
    @Autowired TestRestTemplate http;

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("app.security.jwt.secret", () -> Encoders.BASE64.encode(KEY.getEncoded()));
        registro.add("app.auth.bootstrap.enabled", () -> "false");
    }
}
