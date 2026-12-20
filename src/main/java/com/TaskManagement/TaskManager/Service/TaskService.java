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

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(
            TaskRepository taskRepository,
            UserRepository userRepository
    ) {

        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    // Get all tasks
    public List<TaskResponseDTO> getAllTasks() {

        return toResponseList(taskRepository.findAll());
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

        Task savedTask = taskRepository.save(task);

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