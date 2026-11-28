package com.reservahoteles.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record HabitacionRequest(
        @NotBlank @Size(max = 20) String numero,
        @NotBlank @Size(max = 80) String tipo,
        @NotNull @Min(1) Integer capacidad,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal tarifaPorNoche,
        @NotNull Boolean activa) { }
