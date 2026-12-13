package com.cami_plans.controller;

import com.cami_plans.dto.TaskRequest;
import com.cami_plans.dto.TaskResponse;
import com.cami_plans.dto.UpdateTaskStatusRequest;
import com.cami_plans.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@Tag(name = "Tareas", description = "Gestión de tareas activas y logros archivados del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    @Operation(summary = "Listar tareas del usuario (opcional filter=active o filter=archived)")
    public ResponseEntity<List<TaskResponse>> list(
            @RequestParam(required = false) String filter,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        if ("active".equalsIgnoreCase(filter)) {
            return ResponseEntity.ok(taskService.listActive(username));
        }
        if ("archived".equalsIgnoreCase(filter)) {
            return ResponseEntity.ok(taskService.listArchived(username));
        }
        return ResponseEntity.ok(taskService.listAll(username));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una tarea por ID")
    public ResponseEntity<TaskResponse> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(taskService.getById(id, userDetails.getUsername()));
    }

    @PostMapping
    @Operation(summary = "Crear una nueva tarea (máximo 5 activas)")
    public ResponseEntity<TaskResponse> create(
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        TaskResponse created = taskService.create(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar una tarea existente")
    public ResponseEntity<TaskResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(taskService.update(id, request, userDetails.getUsername()));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cambiar el estado de una tarea")
    public ResponseEntity<TaskResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskStatusRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(taskService.updateStatus(id, request.status(), userDetails.getUsername()));
    }

    @PatchMapping("/{id}/toggle")
    @Operation(summary = "Alternar estado entre PORHACER y COMPLETADA")
    public ResponseEntity<TaskResponse> toggleStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(taskService.toggleStatus(id, userDetails.getUsername()));
    }

    @PatchMapping("/{id}/archive")
    @Operation(summary = "Archivar una tarea completada como logro")
    public ResponseEntity<TaskResponse> archive(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(taskService.archive(id, userDetails.getUsername()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una tarea")
    public ResponseEntity<Void> remove(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        taskService.remove(id, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }
}
