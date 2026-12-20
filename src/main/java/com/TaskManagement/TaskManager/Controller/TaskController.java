package com.TaskManagement.TaskManager.Controller;

import com.TaskManagement.TaskManager.DTO.TaskRequestDTO;
import com.TaskManagement.TaskManager.DTO.TaskResponseDTO;
import com.TaskManagement.TaskManager.DTO.TaskStatusUpdateDTO;
import com.TaskManagement.TaskManager.DTO.TaskUpdateDTO;
import com.TaskManagement.TaskManager.Service.TaskService;
import com.TaskManagement.TaskManager.Service.IdempotencyService;
import org.springframework.http.MediaType;
import com.TaskManagement.TaskManager.DTO.CursorPageResponse;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;
    private final IdempotencyService idempotencyService;

    @Autowired
    public TaskController(
            TaskService taskService,
            IdempotencyService idempotencyService
    ) {
        this.taskService = taskService;
        this.idempotencyService = idempotencyService;
    }

    // Get all tasks
//    @GetMapping
//    public ResponseEntity<List<TaskResponseDTO>> getAllTasks() {
//
//        return ResponseEntity.ok(taskService.getAllTasks());
//    }
    @GetMapping
    public ResponseEntity<CursorPageResponse<TaskResponseDTO>>
    getAllTasks(

            @RequestParam(
                    name = "limit",
                    defaultValue = "20"
            )
            int limit,

            @RequestParam(
                    name = "after",
                    required = false
            )
            String after,

            @RequestParam(
                    name = "status",
                    required = false
            )
            String status
    ) {

        return ResponseEntity.ok(
                taskService.getAllTasks(
                        limit,
                        after,
                        status
                )
        );
    }

    // Get task by ID
    @GetMapping("/{id}")
    public ResponseEntity<TaskResponseDTO> getTaskById(
            @PathVariable("id") Integer id
    ) {

        return ResponseEntity.ok(taskService.getTaskById(id));
    }

    // Create a task
    @PostMapping
    public ResponseEntity<String> createTask(

            @RequestHeader("Idempotency-Key")
            String idempotencyKey,

            @Valid @RequestBody TaskRequestDTO request,

            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer currentUserId = getCurrentUserId(jwt);

        String responseBody = idempotencyService.createTask(
                request,
                currentUserId,
                idempotencyKey
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(responseBody);
    }
    // Update a task
    @PutMapping("/{id}")
    public ResponseEntity<TaskResponseDTO> updateTask(
            @PathVariable("id") Integer id,
            @Valid @RequestBody TaskUpdateDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer currentUserId = getCurrentUserId(jwt);

        return ResponseEntity.ok(
                taskService.updateTask(id, request, currentUserId)
        );
    }

    // Delete a task
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable("id") Integer id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer currentUserId = getCurrentUserId(jwt);

        taskService.deleteTask(id, currentUserId);

        return ResponseEntity.noContent().build();
    }

    // Update task status
    @PatchMapping("/{id}/status")
    public ResponseEntity<TaskResponseDTO> updateTaskStatus(
            @PathVariable("id") Integer id,
            @Valid @RequestBody TaskStatusUpdateDTO request,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Integer currentUserId = getCurrentUserId(jwt);

        return ResponseEntity.ok(
                taskService.updateTaskStatus(
                        id, request, currentUserId
                )
        );
    }

    // Get tasks by status
    @GetMapping("/status")
    public ResponseEntity<List<TaskResponseDTO>> getTasksByStatus(
            @RequestParam("status") String status
    ) {

        return ResponseEntity.ok(
                taskService.getTasksByStatus(status)
        );
    }

    // Get overdue tasks
    @GetMapping("/overdue")
    public ResponseEntity<List<TaskResponseDTO>> getOverdueTasks() {

        return ResponseEntity.ok(
                taskService.getOverdueTasks()
        );
    }

    // Get tasks by user ID
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<TaskResponseDTO>> getTasksByUserId(
            @PathVariable("userId") Integer userId
    ) {

        return ResponseEntity.ok(
                taskService.getTasksByUserId(userId)
        );
    }

    // Get tasks by priority
    @GetMapping("/priority")
    public ResponseEntity<List<TaskResponseDTO>> getTasksByPriority(
            @RequestParam("priority") String priority
    ) {

        return ResponseEntity.ok(
                taskService.getTasksByPriority(priority)
        );
    }

    // Search tasks by title
    @GetMapping("/search")
    public ResponseEntity<List<TaskResponseDTO>> searchTasksByTitle(
            @RequestParam("title") String title
    ) {

        return ResponseEntity.ok(
                taskService.searchTasksByTitle(title)
        );
    }

    // Extract authenticated user ID from JWT
    private Integer getCurrentUserId(Jwt jwt) {

        return Integer.parseInt(jwt.getSubject());
    }
}