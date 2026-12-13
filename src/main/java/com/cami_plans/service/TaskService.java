package com.cami_plans.service;

import com.cami_plans.dto.TaskRequest;
import com.cami_plans.dto.TaskResponse;
import com.cami_plans.exception.ActiveTaskLimitExceededException;
import com.cami_plans.exception.InvalidTaskStateException;
import com.cami_plans.exception.TaskNotFoundException;
import com.cami_plans.model.Task;
import com.cami_plans.model.TaskStatus;
import com.cami_plans.model.User;
import com.cami_plans.repository.TaskRepository;
import com.cami_plans.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class TaskService {

    public static final int MAX_ACTIVE_TASKS = 5;

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(TaskRepository taskRepository, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listAll(String username) {
        User user = findUserOrThrow(username);
        return taskRepository.findByUserId(user.getId())
                .stream()
                .map(TaskResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listActive(String username) {
        User user = findUserOrThrow(username);
        return taskRepository.findByUserIdAndStatusNotOrderByDueDateAscIdAsc(
                        user.getId(),
                        TaskStatus.ARCHIVADA
                )
                .stream()
                .map(TaskResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listArchived(String username) {
        User user = findUserOrThrow(username);
        return taskRepository.findByUserIdAndStatusOrderByAchievedAtDesc(
                        user.getId(),
                        TaskStatus.ARCHIVADA
                )
                .stream()
                .map(TaskResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getById(Long id, String username) {
        User user = findUserOrThrow(username);
        return TaskResponse.fromEntity(findTaskOrThrow(id, user.getId()));
    }

    @Transactional
    public TaskResponse create(TaskRequest request, String username) {
        User user = findUserOrThrow(username);
        TaskStatus targetStatus = request.status() != null ? request.status() : TaskStatus.PORHACER;

        if (targetStatus == TaskStatus.ARCHIVADA) {
            throw new InvalidTaskStateException("No se puede crear una tarea directamente archivada.");
        }

        validateActiveLimit(user.getId());
        validateDueDateNotPast(request.dueDate());

        Task task = new Task();
        task.setName(request.name().trim());
        task.setDescription(request.description().trim());
        task.setDueDate(request.dueDate());
        task.setStatus(targetStatus);
        task.setAchievedAt(null);
        task.setUser(user);

        Task saved = taskRepository.save(task);
        return TaskResponse.fromEntity(saved);
    }

    @Transactional
    public TaskResponse update(Long id, TaskRequest request, String username) {
        User user = findUserOrThrow(username);
        Task existing = findTaskOrThrow(id, user.getId());

        if (!request.dueDate().equals(existing.getDueDate())) {
            validateDueDateNotPast(request.dueDate());
        }

        existing.setName(request.name().trim());
        existing.setDescription(request.description().trim());
        existing.setDueDate(request.dueDate());

        if (request.status() != null && request.status() != existing.getStatus()) {
            applyStatusTransition(existing, request.status(), user.getId());
        }

        Task saved = taskRepository.save(existing);
        return TaskResponse.fromEntity(saved);
    }

    @Transactional
    public TaskResponse updateStatus(Long id, TaskStatus newStatus, String username) {
        User user = findUserOrThrow(username);
        Task existing = findTaskOrThrow(id, user.getId());

        if (newStatus != existing.getStatus()) {
            applyStatusTransition(existing, newStatus, user.getId());
        }

        Task saved = taskRepository.save(existing);
        return TaskResponse.fromEntity(saved);
    }

    @Transactional
    public TaskResponse toggleStatus(Long id, String username) {
        User user = findUserOrThrow(username);
        Task existing = findTaskOrThrow(id, user.getId());

        if (existing.getStatus() == TaskStatus.ARCHIVADA) {
            throw new InvalidTaskStateException("No se puede alternar el estado de una tarea archivada.");
        }

        TaskStatus nextStatus = existing.getStatus() == TaskStatus.COMPLETADA
                ? TaskStatus.PORHACER
                : TaskStatus.COMPLETADA;

        existing.setStatus(nextStatus);
        existing.setAchievedAt(null);

        Task saved = taskRepository.save(existing);
        return TaskResponse.fromEntity(saved);
    }

    @Transactional
    public TaskResponse archive(Long id, String username) {
        User user = findUserOrThrow(username);
        Task existing = findTaskOrThrow(id, user.getId());
        applyStatusTransition(existing, TaskStatus.ARCHIVADA, user.getId());
        Task saved = taskRepository.save(existing);
        return TaskResponse.fromEntity(saved);
    }

    @Transactional
    public void remove(Long id, String username) {
        User user = findUserOrThrow(username);
        if (!taskRepository.existsByIdAndUserId(id, user.getId())) {
            throw new TaskNotFoundException(id);
        }
        taskRepository.deleteById(id);
    }

    private User findUserOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));
    }

    private Task findTaskOrThrow(Long id, Long userId) {
        return taskRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }

    private void validateActiveLimit(Long userId) {
        long activeCount = taskRepository.countByUserIdAndStatusNot(userId, TaskStatus.ARCHIVADA);
        if (activeCount >= MAX_ACTIVE_TASKS) {
            throw new ActiveTaskLimitExceededException(MAX_ACTIVE_TASKS);
        }
    }

    private void validateDueDateNotPast(LocalDate dueDate) {
        if (dueDate.isBefore(LocalDate.now())) {
            throw new InvalidTaskStateException("La fecha límite no puede ser anterior a hoy.");
        }
    }

    private void applyStatusTransition(Task task, TaskStatus targetStatus, Long userId) {
        TaskStatus currentStatus = task.getStatus();

        if (targetStatus == TaskStatus.ARCHIVADA) {
            if (currentStatus != TaskStatus.COMPLETADA) {
                throw new InvalidTaskStateException("Solo se pueden archivar tareas completadas.");
            }
            task.setStatus(TaskStatus.ARCHIVADA);
            task.setAchievedAt(Instant.now());
            return;
        }

        if (currentStatus == TaskStatus.ARCHIVADA) {
            validateActiveLimit(userId);
        }

        task.setStatus(targetStatus);
        task.setAchievedAt(null);
    }
}
