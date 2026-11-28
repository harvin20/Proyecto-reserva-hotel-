package com.reservahoteles.service;

import com.reservahoteles.dto.*;
import com.reservahoteles.model.Habitacion;
import com.reservahoteles.repository.HabitacionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class HabitacionService {
    private final HabitacionRepository repository;

    public HabitacionService(HabitacionRepository repository) { this.repository = repository; }

    public List<HabitacionResponse> listar() {
        List<HabitacionResponse> respuesta = new ArrayList<>();
        for (Habitacion habitacion : repository.findAll()) {
            respuesta.add(HabitacionResponse.de(habitacion));
        }
        return respuesta;
    }

    public HabitacionResponse buscar(Long id) { return HabitacionResponse.de(buscarEntidad(id)); }

    private Habitacion buscarEntidad(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "La habitacion no existe"));
    }

    @Transactional
    public HabitacionResponse crear(HabitacionRequest datos) {
        Habitacion habitacion = new Habitacion(datos.numero(), datos.tipo(),
                datos.capacidad(), datos.tarifaPorNoche());
        habitacion.setActiva(datos.activa());
        return HabitacionResponse.de(repository.saveAndFlush(habitacion));
    }

    @Transactional
    public HabitacionResponse actualizar(Long id, HabitacionRequest datos) {
        Habitacion habitacion = buscarEntidad(id);
        habitacion.setNumero(datos.numero());
        habitacion.setTipo(datos.tipo());
        habitacion.setCapacidad(datos.capacidad());
        habitacion.setTarifaPorNoche(datos.tarifaPorNoche());
        habitacion.setActiva(datos.activa());
        return HabitacionResponse.de(repository.saveAndFlush(habitacion));
    }

    @Transactional
    public void eliminar(Long id) {
        repository.delete(buscarEntidad(id));
        repository.flush();
    }
}
