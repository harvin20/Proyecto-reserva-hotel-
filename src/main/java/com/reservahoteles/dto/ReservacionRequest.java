package com.reservahoteles.dto;

import com.reservahoteles.model.EstadoReservacion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record ReservacionRequest(
        @NotBlank @Size(max = 120) String nombreHuesped,
        @NotBlank @Email @Size(max = 254) String correoHuesped,
        @NotNull LocalDate fechaEntrada,
        @NotNull LocalDate fechaSalida,
        @NotNull EstadoReservacion estado,
        @NotEmpty List<@NotNull @Valid DetalleRequest> detalles) {
    public record DetalleRequest(@NotNull @Min(1) Long habitacionId,
                                 @NotNull @Min(1) Integer numeroHuespedes) { }
}
