package com.reservahoteles.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity
@Table(name = "detalles_reservacion", uniqueConstraints =
        @UniqueConstraint(name = "uk_reservacion_habitacion", columnNames = {"reservacion_id", "habitacion_id"}))
public class DetalleReservacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservacion_id", nullable = false)
    private Reservacion reservacion;

    // Sin Cascade: eliminar una reservacion nunca elimina el catalogo de habitaciones.
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habitacion_id", nullable = false)
    private Habitacion habitacion;

    // Copia historica del precio al reservar; no cambia con la tarifa del catalogo.
    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal tarifaPorNoche;

    @NotNull @Min(1)
    @Column(nullable = false)
    private Integer numeroHuespedes;

    protected DetalleReservacion() { }

    public DetalleReservacion(Habitacion habitacion, BigDecimal tarifaPorNoche, Integer numeroHuespedes) {
        this.habitacion = habitacion;
        this.tarifaPorNoche = tarifaPorNoche;
        this.numeroHuespedes = numeroHuespedes;
    }

    void asignarReservacion(Reservacion reservacion) { this.reservacion = reservacion; }
    public Long getId() { return id; }
    public Reservacion getReservacion() { return reservacion; }
    public Habitacion getHabitacion() { return habitacion; }
    public BigDecimal getTarifaPorNoche() { return tarifaPorNoche; }
    public Integer getNumeroHuespedes() { return numeroHuespedes; }
    public void setNumeroHuespedes(Integer numeroHuespedes) { this.numeroHuespedes = numeroHuespedes; }
}
