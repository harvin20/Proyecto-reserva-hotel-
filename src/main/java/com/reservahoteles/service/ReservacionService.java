package com.reservahoteles.service;

import com.reservahoteles.dto.*;
import com.reservahoteles.model.*;
import com.reservahoteles.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ReservacionService {
    private final ReservacionRepository repository;
    private final HabitacionRepository habitaciones;

    public ReservacionService(ReservacionRepository repository, HabitacionRepository habitaciones) {
        this.repository = repository;
        this.habitaciones = habitaciones;
    }

    public List<ReservacionResponse> listar() {
        List<ReservacionResponse> respuesta = new ArrayList<>();
        for (Reservacion reservacion : repository.findAll()) {
            respuesta.add(ReservacionResponse.de(reservacion));
        }
        return respuesta;
    }

    public ReservacionResponse buscar(Long id) { return ReservacionResponse.de(buscarEntidad(id)); }

    private Reservacion buscarEntidad(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "La reservacion no existe"));
    }

    @Transactional
    public ReservacionResponse crear(ReservacionRequest datos) {
        Reservacion reservacion = new Reservacion(datos.nombreHuesped(), datos.correoHuesped(),
                datos.fechaEntrada(), datos.fechaSalida());
        aplicar(reservacion, datos);
        return ReservacionResponse.de(repository.saveAndFlush(reservacion));
    }

    @Transactional
    public ReservacionResponse actualizar(Long id, ReservacionRequest datos) {
        Reservacion reservacion = buscarEntidad(id);
        aplicar(reservacion, datos);
        return ReservacionResponse.de(repository.saveAndFlush(reservacion));
    }

    private void aplicar(Reservacion reservacion, ReservacionRequest datos) {
        if (!datos.fechaSalida().isAfter(datos.fechaEntrada())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La salida debe ser posterior a la entrada");
        }
        Set<Long> ids = new HashSet<>();
        List<Habitacion> seleccionadas = new ArrayList<>();
        for (ReservacionRequest.DetalleRequest detalle : datos.detalles()) {
            if (!ids.add(detalle.habitacionId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No repita habitaciones en el detalle");
            }
            Habitacion habitacion = habitaciones.findById(detalle.habitacionId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "La habitacion no existe"));
            if (!habitacion.getActiva() || detalle.numeroHuespedes() > habitacion.getCapacidad()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Habitacion inactiva o capacidad insuficiente");
            }
            seleccionadas.add(habitacion);
        }
        // Dos periodos se cruzan si la entrada de cada uno es anterior a la salida del otro.
        if (datos.estado() != EstadoReservacion.CANCELADA) {
            for (Reservacion otra : repository.findAll()) {
                if (Objects.equals(otra.getId(), reservacion.getId())
                        || otra.getEstado() == EstadoReservacion.CANCELADA) continue;
                if (datos.fechaEntrada().isBefore(otra.getFechaSalida())
                        && datos.fechaSalida().isAfter(otra.getFechaEntrada())) {
                    for (DetalleReservacion detalle : otra.getDetalles()) {
                        if (ids.contains(detalle.getHabitacion().getId())) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT, "Habitacion ocupada en esas fechas");
                        }
                    }
                }
            }
        }
        reservacion.setNombreHuesped(datos.nombreHuesped());
        reservacion.setCorreoHuesped(datos.correoHuesped());
        reservacion.cambiarFechas(datos.fechaEntrada(), datos.fechaSalida());
        reservacion.setEstado(datos.estado());
        // PUT reemplaza la lista, conservando la tarifa historica de las habitaciones que siguen.
        for (DetalleReservacion anterior : new ArrayList<>(reservacion.getDetalles())) {
            if (!ids.contains(anterior.getHabitacion().getId())) reservacion.quitarDetalle(anterior);
        }
        for (int i = 0; i < seleccionadas.size(); i++) {
            Habitacion habitacion = seleccionadas.get(i);
            DetalleReservacion existente = null;
            for (DetalleReservacion detalle : reservacion.getDetalles()) {
                if (detalle.getHabitacion().getId().equals(habitacion.getId())) existente = detalle;
            }
            if (existente == null) {
                reservacion.agregarDetalle(new DetalleReservacion(habitacion,
                        habitacion.getTarifaPorNoche(), datos.detalles().get(i).numeroHuespedes()));
            } else {
                existente.setNumeroHuespedes(datos.detalles().get(i).numeroHuespedes());
            }
        }
    }

    @Transactional
    public void eliminar(Long id) {
        repository.delete(buscarEntidad(id));
        repository.flush();
    }
}
