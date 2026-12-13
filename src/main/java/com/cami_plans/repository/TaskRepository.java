package com.cami_plans.repository;

import com.cami_plans.model.Task;
import com.cami_plans.model.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByUserId(Long userId);

    Optional<Task> findByIdAndUserId(Long id, Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);

    long countByUserIdAndStatusNot(Long userId, TaskStatus status);

    List<Task> findByUserIdAndStatusNotOrderByDueDateAscIdAsc(Long userId, TaskStatus status);

    List<Task> findByUserIdAndStatusOrderByAchievedAtDesc(Long userId, TaskStatus status);
}
