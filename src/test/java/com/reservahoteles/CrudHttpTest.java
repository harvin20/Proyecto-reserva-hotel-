package com.reservahoteles;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
class CrudHttpTest {
    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate sql;

    Map<String, Object> habitacion(String numero, int tarifa, boolean activa) {
        return Map.of("numero", numero, "tipo", "Doble", "capacidad", 2,
                "tarifaPorNoche", tarifa, "activa", activa);
    }

    long crearHabitacion() {
        var respuesta = http.postForEntity("/api/habitaciones",
                habitacion(UUID.randomUUID().toString().substring(0, 15), 800, true), JsonNode.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return respuesta.getBody().get("id").asLong();
    }

    Map<String, Object> reserva(String entrada, String salida, String estado, Object... detalles) {
        return Map.of("nombreHuesped", "Ana Perez", "correoHuesped", "ana@example.com",
                "fechaEntrada", entrada, "fechaSalida", salida, "estado", estado,
                "detalles", Arrays.asList(detalles));
    }

    Map<String, Object> detalle(long id, int huespedes) {
        return Map.of("habitacionId", id, "numeroHuespedes", huespedes);
    }

    ResponseEntity<JsonNode> enviar(HttpMethod metodo, String ruta, Object cuerpo) {
        return http.exchange(ruta, metodo, new HttpEntity<>(cuerpo), JsonNode.class);
    }

    @Test
    void crudHabitacionesYErroresDeIntegridad() {
        long id = crearHabitacion();
        String ruta = "/api/habitaciones/" + id;
        String numero = "N-" + id;
        assertThat(enviar(HttpMethod.PUT, ruta, habitacion(numero, 900, true)).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForEntity(ruta, JsonNode.class).getBody().get("tarifaPorNoche").asInt()).isEqualTo(900);
        assertThat(http.getForEntity("/api/habitaciones", JsonNode.class).getBody().isArray()).isTrue();
        assertThat(enviar(HttpMethod.POST, "/api/habitaciones", habitacion(numero, 800, true)).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(enviar(HttpMethod.POST, "/api/habitaciones", Map.of("numero", "sin datos")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(enviar(HttpMethod.DELETE, ruta, null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(http.getForEntity(ruta, JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(enviar(HttpMethod.PUT, ruta, habitacion(numero, 800, true)).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(enviar(HttpMethod.DELETE, ruta, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void maestroDetalleActualizaSinDuplicarYEliminaEnCascada() {
        long a = crearHabitacion(), b = crearHabitacion(), c = crearHabitacion();
        var creada = enviar(HttpMethod.POST, "/api/reservaciones",
                reserva("2026-12-10", "2026-12-12", "PENDIENTE", detalle(a, 1), detalle(b, 2)));
        assertThat(creada.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long id = creada.getBody().get("id").asLong();
        String ruta = "/api/reservaciones/" + id;
        long detalleId = creada.getBody().get("detalles").get(0).get("id").asLong();
        assertThat(sql.queryForObject("select count(*) from detalles_reservacion where reservacion_id = ?", Integer.class, id)).isEqualTo(2);
        assertThat(enviar(HttpMethod.DELETE, "/api/habitaciones/" + a, null).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        enviar(HttpMethod.PUT, "/api/habitaciones/" + a, habitacion("H-" + a, 1200, true));
        var cambio = reserva("2026-12-10", "2026-12-13", "CONFIRMADA", detalle(a, 2), detalle(c, 1));
        var actualizada = enviar(HttpMethod.PUT, ruta, cambio);
        assertThat(actualizada.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(actualizada.getBody().get("detalles").get(0).get("id").asLong()).isEqualTo(detalleId);
        assertThat(actualizada.getBody().get("detalles").get(0).get("tarifaPorNoche").asInt()).isEqualTo(800);
        assertThat(enviar(HttpMethod.PUT, ruta, cambio).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(sql.queryForObject("select count(*) from detalles_reservacion where reservacion_id = ?", Integer.class, id)).isEqualTo(2);
        assertThat(sql.queryForObject("select count(*) from detalles_reservacion where reservacion_id = ? and habitacion_id = ?", Integer.class, id, b)).isZero();
        assertThat(http.getForEntity(ruta, JsonNode.class).getBody().get("estado").asText()).isEqualTo("CONFIRMADA");
        assertThat(http.getForEntity("/api/reservaciones", JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(enviar(HttpMethod.DELETE, ruta, null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(sql.queryForObject("select count(*) from detalles_reservacion where reservacion_id = ?", Integer.class, id)).isZero();
        assertThat(http.getForEntity("/api/habitaciones/" + a, JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForEntity(ruta, JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(enviar(HttpMethod.PUT, ruta, cambio).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(enviar(HttpMethod.DELETE, ruta, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rechazaDatosInvalidosSinGuardarMaestrosParciales() {
        long a = crearHabitacion();
        int antes = sql.queryForObject("select count(*) from reservaciones", Integer.class);
        var invalidas = List.of(
                reserva("2026-12-10", "2026-12-10", "PENDIENTE", detalle(a, 1)),
                reserva("2026-12-10", "2026-12-12", "PENDIENTE"),
                reserva("2026-12-10", "2026-12-12", "PENDIENTE", detalle(a, 1), detalle(a, 1)),
                reserva("2026-12-10", "2026-12-12", "PENDIENTE", detalle(a, 3)),
                reserva("2026-12-10", "2026-12-12", "DESCONOCIDO", detalle(a, 1)),
                reserva("fecha", "2026-12-12", "PENDIENTE", detalle(a, 1)),
                reserva("2026-12-10", "2026-12-12", "PENDIENTE", (Object) null));
        for (var datos : invalidas) {
            assertThat(enviar(HttpMethod.POST, "/api/reservaciones", datos).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
        assertThat(enviar(HttpMethod.POST, "/api/reservaciones",
                reserva("2026-12-10", "2026-12-12", "PENDIENTE", detalle(a, 1), detalle(Long.MAX_VALUE, 1)))
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        enviar(HttpMethod.PUT, "/api/habitaciones/" + a, habitacion("I-" + a, 800, false));
        assertThat(enviar(HttpMethod.POST, "/api/reservaciones",
                reserva("2026-12-10", "2026-12-12", "PENDIENTE", detalle(a, 1)))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(sql.queryForObject("select count(*) from reservaciones", Integer.class)).isEqualTo(antes);
        assertThat(http.getForEntity("/api/reservaciones/texto", JsonNode.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void respetaDisponibilidadPeriodosContiguosYCancelacion() {
        long a = crearHabitacion();
        var original = reserva("2026-12-10", "2026-12-12", "PENDIENTE", detalle(a, 1));
        var creada = enviar(HttpMethod.POST, "/api/reservaciones", original);
        long id = creada.getBody().get("id").asLong();
        assertThat(enviar(HttpMethod.POST, "/api/reservaciones", original).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(enviar(HttpMethod.POST, "/api/reservaciones",
                reserva("2026-12-12", "2026-12-14", "PENDIENTE", detalle(a, 1))).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(enviar(HttpMethod.PUT, "/api/reservaciones/" + id,
                reserva("2026-12-11", "2026-12-13", "PENDIENTE", detalle(a, 1))).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(http.getForEntity("/api/reservaciones/" + id, JsonNode.class).getBody().get("fechaEntrada").asText()).isEqualTo("2026-12-10");
        assertThat(enviar(HttpMethod.PUT, "/api/reservaciones/" + id,
                reserva("2026-12-10", "2026-12-12", "CANCELADA", detalle(a, 1))).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(enviar(HttpMethod.POST, "/api/reservaciones", original).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }
}
