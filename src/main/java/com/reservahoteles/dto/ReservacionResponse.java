package com.reservahoteles.dto;

import com.reservahoteles.model.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public record ReservacionResponse(Long id, String nombreHuesped, String correoHuesped,
        LocalDate fechaEntrada, LocalDate fechaSalida, EstadoReservacion estado,
        List<DetalleResponse> detalles) {
    public record DetalleResponse(Long id, Long habitacionId, String numeroHabitacion,
                                  Integer numeroHuespedes, BigDecimal tarifaPorNoche) { }

    public static ReservacionResponse de(Reservacion reservacion) {
        List<DetalleResponse> detalles = new ArrayList<>();
        for (DetalleReservacion detalle : reservacion.getDetalles()) {
            detalles.add(new DetalleResponse(detalle.getId(), detalle.getHabitacion().getId(),
                    detalle.getHabitacion().getNumero(), detalle.getNumeroHuespedes(),
                    detalle.getTarifaPorNoche()));
        }
        return new ReservacionResponse(reservacion.getId(), reservacion.getNombreHuesped(),
                reservacion.getCorreoHuesped(), reservacion.getFechaEntrada(),
                reservacion.getFechaSalida(), reservacion.getEstado(), detalles);
    }
}
