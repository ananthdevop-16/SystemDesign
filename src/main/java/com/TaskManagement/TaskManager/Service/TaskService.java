package com.TaskManagement.TaskManager.Service;

import com.TaskManagement.TaskManager.DTO.TaskRequestDTO;
import com.TaskManagement.TaskManager.DTO.TaskResponseDTO;
import com.TaskManagement.TaskManager.DTO.TaskUpdateDTO;
import com.TaskManagement.TaskManager.DTO.TaskStatusUpdateDTO;

import com.TaskManagement.TaskManager.Exceptions.UserNotFoundException;
import com.TaskManagement.TaskManager.Exceptions.InvalidTaskStatusException;
import com.TaskManagement.TaskManager.Exceptions.TaskNotFoundException;

import com.TaskManagement.TaskManager.Model.Task;
import com.TaskManagement.TaskManager.Model.TaskPriority;
import com.TaskManagement.TaskManager.Model.TaskStatus;
import com.TaskManagement.TaskManager.Model.User;

import com.TaskManagement.TaskManager.Repository.TaskRepository;
import com.TaskManagement.TaskManager.Repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.TaskManagement.TaskManager.DTO.CursorPageResponse;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TaskService {


    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final EmailJobService emailJobService;

    public TaskService(
            TaskRepository taskRepository,
            UserRepository userRepository,
            EmailJobService emailJobService
    ) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.emailJobService = emailJobService;
    }

    private Integer parseCursor(String after) {

        if (after == null) {
            return null;
        }

        try {

            Integer cursor = Integer.valueOf(after);

            if (cursor <= 0) {
                throw new NumberFormatException();
            }

            return cursor;

        } catch (NumberFormatException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination cursor"
            );
        }
    }
    // Get all tasks
//    public List<TaskResponseDTO> getAllTasks() {
//
//        return toResponseList(taskRepository.findAll());
//    }
    public CursorPageResponse<TaskResponseDTO> getAllTasks(
            int limit,
            String after,
            String status
    ) {

        // Validate page size

        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Limit must be between 1 and 100"
            );
        }

        // Convert cursor into task ID

        Integer cursor = parseCursor(after);

        // Convert status string into enum

        TaskStatus taskStatus = null;

        if (status != null && !status.isBlank()) {
            taskStatus = TaskStatus.fromString(status);
        }

        // Fetch one additional record to ensure additional records are there

        Pageable pageable = PageRequest.of(
                0,
                limit + 1
        );

        List<Task> tasks;

        // Case 1: First page without status filter

        if (cursor == null && taskStatus == null) {

            tasks = taskRepository
                    .findAllByOrderByTaskIdAsc(pageable);
        }

        // Case 2: Subsequent page without status filter

        else if (taskStatus == null) {

            tasks = taskRepository
                    .findByTaskIdGreaterThanOrderByTaskIdAsc(
                            cursor,
                            pageable
                    );
        }

        // Case 3: First page with status filter

        else if (cursor == null) {

            tasks = taskRepository
                    .findByStatusOrderByTaskIdAsc(
                            taskStatus,
                            pageable
                    );
        }

        // Case 4: Subsequent page with status filter

        else {

            tasks = taskRepository
                    .findByStatusAndTaskIdGreaterThanOrderByTaskIdAsc(
                            taskStatus,
                            cursor,
                            pageable
                    );
        }

        // Determine whether another page exists

        boolean hasMore = tasks.size() > limit;

        // Remove the additional record

        List<Task> pageItems = hasMore
                ? tasks.subList(0, limit)
                : tasks;

        // Generate next cursor

        String nextCursor = null;

        if (hasMore) {

            Task lastTask = pageItems.get(
                    pageItems.size() - 1
            );

            nextCursor = lastTask.getTaskId().toString();
        }

        // Convert entities into response DTOs

        return new CursorPageResponse<>(
                toResponseList(pageItems),
                nextCursor
        );
    }

    // Get task by ID
    public TaskResponseDTO getTaskById(Integer taskId) {

        return toResponseDTO(findTaskById(taskId));
    }

    // Create task
    @Transactional
    public TaskResponseDTO createTask(
            TaskRequestDTO request,
            Integer currentUserId
    ) {

        // Prevent creating tasks for another user
        if (request.getUserId() != null
                && !currentUserId.equals(request.getUserId())) {

            throw new AccessDeniedException(
                    "You cannot create a task for another user"
            );
        }

        // Assign task to the authenticated user
        User user = findUserById(currentUserId);

        Task task = new Task();

        task.setTitle(request.getTitle().trim());

        task.setDescription(request.getDescription());

        task.setStatus(
                TaskStatus.fromString(request.getStatus())
        );

        task.setPriority(
                TaskPriority.fromString(request.getPriority())
        );

        task.setDueDate(request.getDueDate());

        task.setUser(user);

        // Save task
        Task savedTask = taskRepository.save(task);

        // Create email job in the same transaction
        emailJobService.createTaskAssignmentJob(savedTask);

        // Return task response
        return toResponseDTO(savedTask);
    }

    // Update task
    @Transactional
    public TaskResponseDTO updateTask(
            Integer taskId,
            TaskUpdateDTO request,
            Integer currentUserId
    ) {

        Task task = findTaskById(taskId);

        // Verify task ownership
        validateTaskOwnership(task, currentUserId);

        // Prevent ownership transfer
        if (request.getUserId() != null
                && !currentUserId.equals(request.getUserId())) {

            throw new AccessDeniedException(
                    "You cannot transfer task ownership"
            );
        }

        if (request.getTitle() != null) {

            task.setTitle(request.getTitle().trim());
        }

        if (request.getDescription() != null) {

            task.setDescription(request.getDescription());
        }

        if (request.getStatus() != null) {

            changeStatus(
                    task,
                    TaskStatus.fromString(request.getStatus())
            );
        }

        if (request.getPriority() != null) {

            task.setPriority(
                    TaskPriority.fromString(request.getPriority())
            );
        }

        if (request.getDueDate() != null) {

            task.setDueDate(request.getDueDate());
        }

        Task updatedTask = taskRepository.save(task);

        return toResponseDTO(updatedTask);
    }

    // Delete task
    @Transactional
    public void deleteTask(
            Integer taskId,
            Integer currentUserId
    ) {

        Task task = findTaskById(taskId);

        // Verify task ownership
        validateTaskOwnership(task, currentUserId);

        taskRepository.delete(task);
    }

    // Get tasks by status
    public List<TaskResponseDTO> getTasksByStatus(String status) {

        TaskStatus taskStatus = TaskStatus.fromString(status);

        return toResponseList(
                taskRepository.findByStatus(taskStatus)
        );
    }

    // Get overdue tasks
    public List<TaskResponseDTO> getOverdueTasks() {

        List<Task> tasks = taskRepository
                .findByDueDateBeforeAndStatusNot(
                        LocalDate.now(),
                        TaskStatus.COMPLETED
                );

        return toResponseList(tasks);
    }

    // Update task status
    @Transactional
    public TaskResponseDTO updateTaskStatus(
            Integer taskId,
            TaskStatusUpdateDTO request,
            Integer currentUserId
    ) {

        Task task = findTaskById(taskId);

        // Verify task ownership
        validateTaskOwnership(task, currentUserId);

        changeStatus(
                task,
                TaskStatus.fromString(request.getStatus())
        );

        Task updatedTask = taskRepository.save(task);

        return toResponseDTO(updatedTask);
    }

    // Get tasks by user ID
    public List<TaskResponseDTO> getTasksByUserId(Integer userId) {

        if (!userRepository.existsById(userId)) {

            throw new UserNotFoundException(userId);
        }

        return toResponseList(
                taskRepository.findByUser_UserId(userId)
        );
    }

    // Get tasks by priority
    public List<TaskResponseDTO> getTasksByPriority(String priority) {

        TaskPriority taskPriority =
                TaskPriority.fromString(priority);

        return toResponseList(
                taskRepository.findByPriority(taskPriority)
        );
    }

    // Search tasks by title
    public List<TaskResponseDTO> searchTasksByTitle(String title) {

        return toResponseList(
                taskRepository.findByTitleContainingIgnoreCase(
                        title.trim()
                )
        );
    }

    // Find task by ID
    private Task findTaskById(Integer taskId) {

        return taskRepository.findById(taskId)
                .orElseThrow(
                        () -> new TaskNotFoundException(taskId)
                );
    }

    // Find user by ID
    private User findUserById(Integer userId) {

        return userRepository.findById(userId)
                .orElseThrow(
                        () -> new UserNotFoundException(userId)
                );
    }

    // Validate task ownership
    private void validateTaskOwnership(
            Task task,
            Integer currentUserId
    ) {

        Integer ownerId = task.getUser().getUserId();

        if (!ownerId.equals(currentUserId)) {

            throw new AccessDeniedException(
                    "You do not have permission to modify this task"
            );
        }
    }

    // A completed task cannot be reopened
    private void changeStatus(Task task, TaskStatus newStatus) {

        if (task.getStatus() == TaskStatus.COMPLETED
                && newStatus != TaskStatus.COMPLETED) {

            throw new InvalidTaskStatusException(
                    "A COMPLETED task cannot be changed back to "
                            + newStatus
            );
        }

        task.setStatus(newStatus);
    }

    // Convert task list to response DTO list
    private List<TaskResponseDTO> toResponseList(List<Task> tasks) {

        return tasks.stream()
                .map(this::toResponseDTO)
                .toList();
    }

    // Convert entity to response DTO
    private TaskResponseDTO toResponseDTO(Task task) {

        return new TaskResponseDTO(
                task.getTaskId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus().name(),
                task.getPriority().name(),
                task.getDueDate(),
                task.getUser().getUserId(),
                task.getUser().getUsername()
        );
    }
}