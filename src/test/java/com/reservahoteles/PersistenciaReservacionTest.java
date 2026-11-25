package com.reservahoteles;

import com.reservahoteles.model.*;
import com.reservahoteles.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("local")
class PersistenciaReservacionTest {
    @Autowired HabitacionRepository habitaciones;
    @Autowired ReservacionRepository reservaciones;
    @Autowired EntityManager entityManager;

    private Habitacion habitacion(String numero) {
        return habitaciones.saveAndFlush(new Habitacion(numero, "Doble", 2, new BigDecimal("950.00")));
    }

    private Reservacion reservacion() {
        return new Reservacion("Ana Perez", "ana@example.com",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12));
    }

    @Test
    void guardarMaestroPersisteDosDetallesYConservaTarifaHistorica() {
        Habitacion primera = habitacion("101");
        Habitacion segunda = habitacion("102");
        Reservacion reserva = reservacion();
        reserva.agregarDetalle(new DetalleReservacion(primera, primera.getTarifaPorNoche(), 2));
        reserva.agregarDetalle(new DetalleReservacion(segunda, segunda.getTarifaPorNoche(), 1));
        reservaciones.saveAndFlush(reserva);
        primera.setTarifaPorNoche(new BigDecimal("1200.00"));
        entityManager.flush();
        entityManager.clear();

        Reservacion recuperada = reservaciones.findById(reserva.getId()).orElseThrow();
        assertThat(recuperada.getDetalles()).hasSize(2).allSatisfy(detalle -> {
            assertThat(detalle.getId()).isNotNull();
            assertThat(detalle.getReservacion().getId()).isEqualTo(recuperada.getId());
            assertThat(detalle.getTarifaPorNoche()).isEqualByComparingTo("950.00");
        });
        assertThat(habitaciones.count()).isEqualTo(2);
    }

    @Test
    void eliminarMaestroEliminaDetallesPeroConservaHabitaciones() {
        Habitacion habitacion = habitacion("201");
        Reservacion reserva = reservacion();
        reserva.agregarDetalle(new DetalleReservacion(habitacion, habitacion.getTarifaPorNoche(), 1));
        reservaciones.saveAndFlush(reserva);
        Long detalleId = reserva.getDetalles().getFirst().getId();
        reservaciones.delete(reserva);
        reservaciones.flush();
        entityManager.clear();
        assertThat(entityManager.find(DetalleReservacion.class, detalleId)).isNull();
        assertThat(habitaciones.existsById(habitacion.getId())).isTrue();
    }

    @Test
    void quitarDetalleEliminaHuerfano() {
        Habitacion habitacion = habitacion("301");
        Reservacion reserva = reservacion();
        DetalleReservacion detalle = new DetalleReservacion(habitacion, habitacion.getTarifaPorNoche(), 1);
        reserva.agregarDetalle(detalle);
        reservaciones.saveAndFlush(reserva);
        Long detalleId = detalle.getId();
        reserva.quitarDetalle(detalle);
        reservaciones.flush();
        entityManager.clear();
        assertThat(entityManager.find(DetalleReservacion.class, detalleId)).isNull();
        assertThat(habitaciones.count()).isEqualTo(1);
    }

    @Test
    void rechazaCapacidadNulaAntesDeInsertar() {
        Habitacion habitacion = new Habitacion("401", "Individual", null, new BigDecimal("500.00"));
        assertThatThrownBy(() -> habitaciones.saveAndFlush(habitacion))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void rechazaFechaSalidaNoPosteriorAEntrada() {
        Reservacion reserva = reservacion();
        reserva.cambiarFechas(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 10));
        assertThatThrownBy(() -> reservaciones.saveAndFlush(reserva))
                .isInstanceOf(ConstraintViolationException.class);
    }
}
