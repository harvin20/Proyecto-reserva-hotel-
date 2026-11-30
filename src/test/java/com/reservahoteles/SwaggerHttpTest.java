package com.reservahoteles;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class SwaggerHttpTest extends ApiTestBase {
    @Test
    void documentaSeguridadRespuestasParametrosYEjemplos() throws Exception {
        http.getRestTemplate().setInterceptors(List.of());
        var respuesta = http.getForEntity("/v3/api-docs", JsonNode.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode doc = respuesta.getBody();
        assertThat(doc.at("/components/securitySchemes/bearerAuth/type").asText()).isEqualTo("http");
        assertThat(doc.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        var paths = doc.get("paths");
        assertThat(paths.get("/auth/login").get("post").path("security").isMissingNode()
                || paths.get("/auth/login").get("post").path("security").isEmpty()).isTrue();
        for (String ruta : List.of("/api/habitaciones", "/api/reservaciones")) {
            for (String metodo : List.of("get", "post")) comprobarOperacion(paths.get(ruta).get(metodo));
            for (String metodo : List.of("get", "put", "delete")) {
                var operacion = paths.get(ruta + "/{id}").get(metodo);
                comprobarOperacion(operacion);
                assertThat(operacion.at("/responses/404").isMissingNode()).isFalse();
                assertThat(operacion.get("parameters").get(0).get("description").asText()).isNotBlank();
            }
            assertThat(paths.get(ruta).get("post").at("/responses/201").isMissingNode()).isFalse();
            assertThat(paths.get(ruta + "/{id}").get("delete").at("/responses/204").isMissingNode()).isFalse();
            for (String metodo : List.of("post", "put")) {
                var op = paths.get(metodo.equals("post") ? ruta : ruta + "/{id}").get(metodo);
                var ejemplo = op.at("/requestBody/content/application~1json/examples/Ejemplo valido/value");
                assertThat(ejemplo.isMissingNode()).isFalse();
                JsonNode json = ejemplo.isTextual() ? new ObjectMapper().readTree(ejemplo.asText()) : ejemplo;
                if (ruta.endsWith("reservaciones")) assertThat(json.get("detalles").size()).isEqualTo(2);
                else assertThat(json.get("numero").asText()).isEqualTo("101");
            }
        }
        assertThat(http.getForEntity("/swagger-ui.html", String.class).getStatusCode().is2xxSuccessful()).isTrue();
    }

    private void comprobarOperacion(JsonNode op) {
        assertThat(op.get("summary").asText()).isNotBlank();
        assertThat(op.get("description").asText()).isNotBlank();
        assertThat(op.get("security").get(0).has("bearerAuth")).isTrue();
        assertThat(op.at("/responses/401").isMissingNode()).isFalse();
        assertThat(op.at("/responses/403").isMissingNode()).isFalse();
    }
}
