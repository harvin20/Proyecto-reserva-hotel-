package com.reservahoteles.controller;

import com.reservahoteles.dto.*;
import com.reservahoteles.service.ReservacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/reservaciones")
public class ReservacionController {
    private final ReservacionService service;

    public ReservacionController(ReservacionService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<List<ReservacionResponse>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservacionResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscar(id));
    }

    @PostMapping
    public ResponseEntity<ReservacionResponse> crear(@Valid @RequestBody ReservacionRequest datos) {
        return new ResponseEntity<>(service.crear(datos), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReservacionResponse> actualizar(@PathVariable Long id,
            @Valid @RequestBody ReservacionRequest datos) {
        return ResponseEntity.ok(service.actualizar(id, datos));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

