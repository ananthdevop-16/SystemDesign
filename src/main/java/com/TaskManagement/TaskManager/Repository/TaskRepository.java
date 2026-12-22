package com.TaskManagement.TaskManager.Repository;

import com.TaskManagement.TaskManager.Model.Task;
import com.TaskManagement.TaskManager.Model.TaskPriority;
import com.TaskManagement.TaskManager.Model.TaskStatus;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TaskRepository
        extends JpaRepository<Task, Integer> {

    // Existing methods

    List<Task> findByStatus(TaskStatus status);

    List<Task> findByPriority(TaskPriority priority);

    List<Task> findByUser_UserId(Integer userId);

    List<Task> findByDueDateBeforeAndStatusNot(
            LocalDate date,
            TaskStatus status
    );

    List<Task> findByTitleContainingIgnoreCase(
            String title
    );

    // Cursor pagination - first page

    List<Task> findAllByOrderByTaskIdAsc(
            Pageable pageable
    );

    // Cursor pagination - subsequent pages

    List<Task> findByTaskIdGreaterThanOrderByTaskIdAsc(
            Integer cursor,
            Pageable pageable
    );

    // Status filtering - first page

    List<Task> findByStatusOrderByTaskIdAsc(
            TaskStatus status,
            Pageable pageable
    );

    // Status filtering - subsequent pages

    List<Task>
    findByStatusAndTaskIdGreaterThanOrderByTaskIdAsc(
            TaskStatus status,
            Integer cursor,
            Pageable pageable
    );
}