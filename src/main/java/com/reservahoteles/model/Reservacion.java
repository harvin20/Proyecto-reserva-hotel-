package com.reservahoteles.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "reservaciones")
public class Reservacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String nombreHuesped;

    @NotBlank @Email @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String correoHuesped;

    @NotNull @Column(nullable = false)
    private LocalDate fechaEntrada;

    @NotNull @Column(nullable = false)
    private LocalDate fechaSalida;

    @NotNull @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReservacion estado = EstadoReservacion.PENDIENTE;

    // Solo el maestro propaga persistencia y eliminacion a sus detalles.
    @OneToMany(mappedBy = "reservacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleReservacion> detalles = new ArrayList<>();

    protected Reservacion() { }

    public Reservacion(String nombreHuesped, String correoHuesped,
                       LocalDate fechaEntrada, LocalDate fechaSalida) {
        this.nombreHuesped = nombreHuesped;
        this.correoHuesped = correoHuesped;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
    }

    @AssertTrue(message = "La fecha de salida debe ser posterior a la fecha de entrada")
    public boolean isPeriodoValido() {
        return fechaEntrada == null || fechaSalida == null || fechaSalida.isAfter(fechaEntrada);
    }

    public void agregarDetalle(DetalleReservacion detalle) {
        Objects.requireNonNull(detalle, "El detalle es obligatorio");
        if (detalle.getReservacion() != null && detalle.getReservacion() != this) {
            throw new IllegalArgumentException("El detalle ya pertenece a otra reservacion");
        }
        if (!detalles.contains(detalle)) {
            detalles.add(detalle);
            detalle.asignarReservacion(this);
        }
    }

    public void quitarDetalle(DetalleReservacion detalle) {
        if (detalles.remove(detalle)) {
            detalle.asignarReservacion(null);
        }
    }

    public Long getId() { return id; }
    public String getNombreHuesped() { return nombreHuesped; }
    public void setNombreHuesped(String nombreHuesped) { this.nombreHuesped = nombreHuesped; }
    public String getCorreoHuesped() { return correoHuesped; }
    public void setCorreoHuesped(String correoHuesped) { this.correoHuesped = correoHuesped; }
    public LocalDate getFechaEntrada() { return fechaEntrada; }
    public LocalDate getFechaSalida() { return fechaSalida; }
    public void cambiarFechas(LocalDate entrada, LocalDate salida) {
        this.fechaEntrada = entrada;
        this.fechaSalida = salida;
    }
    public EstadoReservacion getEstado() { return estado; }
    public void setEstado(EstadoReservacion estado) { this.estado = estado; }
    public List<DetalleReservacion> getDetalles() { return Collections.unmodifiableList(detalles); }
}
