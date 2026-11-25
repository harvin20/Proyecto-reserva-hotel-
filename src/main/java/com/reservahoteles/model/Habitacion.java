package com.reservahoteles.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity
@Table(name = "habitaciones")
public class Habitacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(max = 20)
    @Column(nullable = false, unique = true, length = 20)
    private String numero;

    @NotBlank @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String tipo;

    @NotNull @Min(1)
    @Column(nullable = false)
    private Integer capacidad;

    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal tarifaPorNoche;

    @NotNull
    @Column(nullable = false)
    private Boolean activa = true;

    protected Habitacion() { }

    public Habitacion(String numero, String tipo, Integer capacidad, BigDecimal tarifaPorNoche) {
        this.numero = numero;
        this.tipo = tipo;
        this.capacidad = capacidad;
        this.tarifaPorNoche = tarifaPorNoche;
    }

    public Long getId() { return id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public BigDecimal getTarifaPorNoche() { return tarifaPorNoche; }
    public void setTarifaPorNoche(BigDecimal tarifaPorNoche) { this.tarifaPorNoche = tarifaPorNoche; }
    public Boolean getActiva() { return activa; }
    public void setActiva(Boolean activa) { this.activa = activa; }
}
