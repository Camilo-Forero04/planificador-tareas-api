package com.cami_plans.dto;

import com.cami_plans.model.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record TaskRequest(
        @NotBlank(message = "El nombre de la tarea es obligatorio")
        String name,

        @NotBlank(message = "La descripción de la tarea es obligatoria")
        String description,

        @NotNull(message = "La fecha límite es obligatoria")
        LocalDate dueDate,

        TaskStatus status
) {
}
