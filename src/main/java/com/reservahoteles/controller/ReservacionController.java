package com.reservahoteles.controller;

import com.reservahoteles.dto.*;
import com.reservahoteles.service.ReservacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

@RestController
@RequestMapping("/api/reservaciones")
@Tag(name = "Reservaciones", description = "USER y ADMIN gestionan reservaciones con detalles guardados por Cascade.")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "401", description = "Token ausente, invalido o vencido", content = @Content)
@ApiResponse(responseCode = "403", description = "Usuario autenticado sin permisos", content = @Content)
public class ReservacionController {
    private final ReservacionService service;

    public ReservacionController(ReservacionService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Listar reservaciones", description = "Obtiene todos los registros. Una lista vacia es una respuesta valida.")
    @ApiResponse(responseCode = "200", description = "Lista obtenida")
    public ResponseEntity<List<ReservacionResponse>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar reservacion", description = "Busca el registro por su identificador.")
    @ApiResponse(responseCode = "200", description = "Registro encontrado")
    @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Registro inexistente", content = @Content)
    public ResponseEntity<ReservacionResponse> buscar(
            @Parameter(description = "ID devuelto al crear el registro", example = "1", required = true)
            @PathVariable Long id) {
        return ResponseEntity.ok(service.buscar(id));
    }

    @PostMapping
    @Operation(summary = "Crear reservacion", description = "Guarda maestro y detalles en una transaccion. Sustituye habitacionId por IDs reales de GET habitaciones; no envies tarifas ni IDs de detalle.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", examples = @ExampleObject(name = "Ejemplo valido", value = """
{
  "nombreHuesped": "Ana Perez",
  "correoHuesped": "ana@example.com",
  "fechaEntrada": "2026-12-10",
  "fechaSalida": "2026-12-12",
  "estado": "PENDIENTE",
  "detalles": [
    {
      "habitacionId": 1,
      "numeroHuespedes": 2
    },
    {
      "habitacionId": 2,
      "numeroHuespedes": 1
    }
  ]
}
"""))))
    @ApiResponse(responseCode = "201", description = "Registro creado; la respuesta contiene su ID")
    @ApiResponse(responseCode = "400", description = "Datos incompletos o invalidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Una habitacion indicada no existe", content = @Content)
    @ApiResponse(responseCode = "409", description = "Habitacion ocupada en las fechas solicitadas", content = @Content)
    public ResponseEntity<ReservacionResponse> crear(@Valid @RequestBody ReservacionRequest datos) {
        return new ResponseEntity<>(service.crear(datos), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar reservacion", description = "Reemplaza datos y lista completa de detalles. Conserva tarifas de habitaciones que permanecen y elimina los detalles omitidos mediante orphanRemoval.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", examples = @ExampleObject(name = "Ejemplo valido", value = """
{
  "nombreHuesped": "Ana Perez",
  "correoHuesped": "ana@example.com",
  "fechaEntrada": "2026-12-10",
  "fechaSalida": "2026-12-12",
  "estado": "PENDIENTE",
  "detalles": [
    {
      "habitacionId": 1,
      "numeroHuespedes": 2
    },
    {
      "habitacionId": 2,
      "numeroHuespedes": 1
    }
  ]
}
"""))))
    @ApiResponse(responseCode = "200", description = "Registro actualizado")
    @ApiResponse(responseCode = "400", description = "Datos o identificador invalidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Registro o referencia inexistente", content = @Content)
    @ApiResponse(responseCode = "409", description = "Habitacion ocupada en las fechas solicitadas", content = @Content)
    public ResponseEntity<ReservacionResponse> actualizar(
            @Parameter(description = "ID del registro a actualizar", example = "1", required = true)
            @PathVariable Long id, @Valid @RequestBody ReservacionRequest datos) {
        return ResponseEntity.ok(service.actualizar(id, datos));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar reservacion", description = "Elimina el maestro y sus detalles mediante Cascade, conservando las habitaciones.")
    @ApiResponse(responseCode = "204", description = "Registro eliminado; respuesta sin cuerpo", content = @Content)
    @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Registro inexistente", content = @Content)
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "ID del registro a eliminar", example = "1", required = true)
            @PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

