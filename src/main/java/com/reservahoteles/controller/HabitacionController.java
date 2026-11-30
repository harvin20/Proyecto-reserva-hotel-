package com.reservahoteles.controller;

import com.reservahoteles.dto.*;
import com.reservahoteles.service.HabitacionService;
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
@RequestMapping("/api/habitaciones")
@Tag(name = "Habitaciones", description = "USER y ADMIN consultan; solo ADMIN modifica el catalogo.")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "401", description = "Token ausente, invalido o vencido", content = @Content)
@ApiResponse(responseCode = "403", description = "Usuario autenticado sin permisos", content = @Content)
public class HabitacionController {
    private final HabitacionService service;

    public HabitacionController(HabitacionService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Listar habitaciones", description = "Obtiene todos los registros. Una lista vacia es una respuesta valida.")
    @ApiResponse(responseCode = "200", description = "Lista obtenida")
    public ResponseEntity<List<HabitacionResponse>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar habitacion", description = "Busca el registro por su identificador.")
    @ApiResponse(responseCode = "200", description = "Registro encontrado")
    @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Registro inexistente", content = @Content)
    public ResponseEntity<HabitacionResponse> buscar(
            @Parameter(description = "ID devuelto al crear el registro", example = "1", required = true)
            @PathVariable Long id) {
        return ResponseEntity.ok(service.buscar(id));
    }

    @PostMapping
    @Operation(summary = "Crear habitacion", description = "Crea una habitacion con numero unico. Solo ADMIN.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", examples = @ExampleObject(name = "Ejemplo valido", value = """
{
  "numero": "101",
  "tipo": "Doble",
  "capacidad": 2,
  "tarifaPorNoche": 800,
  "activa": true
}
"""))))
    @ApiResponse(responseCode = "201", description = "Registro creado; la respuesta contiene su ID")
    @ApiResponse(responseCode = "400", description = "Datos incompletos o invalidos", content = @Content)
    @ApiResponse(responseCode = "409", description = "Numero de habitacion repetido", content = @Content)
    public ResponseEntity<HabitacionResponse> crear(@Valid @RequestBody HabitacionRequest datos) {
        return new ResponseEntity<>(service.crear(datos), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar habitacion", description = "Reemplaza los datos del catalogo sin cambiar las tarifas historicas de reservaciones. Solo ADMIN.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = "application/json", examples = @ExampleObject(name = "Ejemplo valido", value = """
{
  "numero": "101",
  "tipo": "Doble",
  "capacidad": 2,
  "tarifaPorNoche": 800,
  "activa": true
}
"""))))
    @ApiResponse(responseCode = "200", description = "Registro actualizado")
    @ApiResponse(responseCode = "400", description = "Datos o identificador invalidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Registro o referencia inexistente", content = @Content)
    @ApiResponse(responseCode = "409", description = "Numero de habitacion repetido", content = @Content)
    public ResponseEntity<HabitacionResponse> actualizar(
            @Parameter(description = "ID del registro a actualizar", example = "1", required = true)
            @PathVariable Long id, @Valid @RequestBody HabitacionRequest datos) {
        return ResponseEntity.ok(service.actualizar(id, datos));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar habitacion", description = "Elimina una habitacion sin reservaciones asociadas. Devuelve 409 si esta referenciada. Solo ADMIN.")
    @ApiResponse(responseCode = "204", description = "Registro eliminado; respuesta sin cuerpo", content = @Content)
    @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Registro inexistente", content = @Content)
    @ApiResponse(responseCode = "409", description = "Habitacion referenciada por una reservacion", content = @Content)
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "ID del registro a eliminar", example = "1", required = true)
            @PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

