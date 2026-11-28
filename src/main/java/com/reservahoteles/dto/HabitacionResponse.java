package com.reservahoteles.dto;

import com.reservahoteles.model.Habitacion;
import java.math.BigDecimal;

public record HabitacionResponse(Long id, String numero, String tipo, Integer capacidad,
                                 BigDecimal tarifaPorNoche, Boolean activa) {
    public static HabitacionResponse de(Habitacion habitacion) {
        return new HabitacionResponse(habitacion.getId(), habitacion.getNumero(),
                habitacion.getTipo(), habitacion.getCapacidad(),
                habitacion.getTarifaPorNoche(), habitacion.getActiva());
    }
}
