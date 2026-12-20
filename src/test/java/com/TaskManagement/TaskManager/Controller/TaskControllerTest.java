package com.TaskManagement.TaskManager.Controller;

import com.TaskManagement.TaskManager.Controller.TaskController;
import com.TaskManagement.TaskManager.DTO.TaskRequestDTO;
import com.TaskManagement.TaskManager.DTO.TaskResponseDTO;
import com.TaskManagement.TaskManager.DTO.TaskStatusUpdateDTO;
import com.TaskManagement.TaskManager.DTO.TaskUpdateDTO;
import com.TaskManagement.TaskManager.Exceptions.GlobalExceptionHandler;
import com.TaskManagement.TaskManager.Exceptions.InvalidTaskPriorityException;
import com.TaskManagement.TaskManager.Exceptions.InvalidTaskStatusException;
import com.TaskManagement.TaskManager.Exceptions.TaskNotFoundException;
import com.TaskManagement.TaskManager.Service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TaskControllerTest {

    private static final LocalDate DUE_DATE = LocalDate.now().plusDays(3);
    private static final String DUE = DUE_DATE.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

    @Mock
    private TaskService taskService;
    @InjectMocks
    private TaskController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private TaskResponseDTO response(int id) {
        return new TaskResponseDTO(id, "Write tests", "desc", "PENDING", "HIGH", DUE_DATE, 1, "alice");
    }

    private String createJson() {
        return """
                {"title":"Write tests","description":"desc","status":"PENDING",
                 "priority":"HIGH","dueDate":"%s","userId":1}""".formatted(DUE);
    }

//    @Test
//    void getAllTasks_returns200() throws Exception {
//        when(taskService.getAllTasks()).thenReturn(List.of(response(1), response(2)));
//
//        mockMvc.perform(get("/api/tasks"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.length()").value(2))
//                .andExpect(jsonPath("$[0].title").value("Write tests"))
//                .andExpect(jsonPath("$[0].dueDate").value(DUE));
//    }

    @Test
    void getTaskById_returns200() throws Exception {
        when(taskService.getTaskById(1)).thenReturn(response(1));

        mockMvc.perform(get("/api/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(1))
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    void getTaskById_notFound_returns404() throws Exception {
        when(taskService.getTaskById(99)).thenThrow(new TaskNotFoundException(99));

        mockMvc.perform(get("/api/tasks/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

//    @Test
//    void createTask_valid_returns201() throws Exception {
//        when(taskService.createTask(any(TaskRequestDTO.class))).thenReturn(response(1));
//
//        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(createJson()))
//                .andExpect(status().isCreated())
//                .andExpect(jsonPath("$.taskId").value(1));
//    }

    @Test
    void createTask_invalidBody_returns400WithFieldErrors() throws Exception {
        String body = """
                {"title":"","status":"BAD","priority":"BAD","dueDate":"%s","userId":-1}""".formatted(DUE);

        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.status").exists())
                .andExpect(jsonPath("$.validationErrors.priority").exists())
                .andExpect(jsonPath("$.validationErrors.userId").exists());
        verifyNoInteractions(taskService);
    }

    @Test
    void createTask_wrongDateFormat_returns400() throws Exception {
        String body = createJson().replace(DUE, "2030-01-01");

        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("dd-MM-yyyy")));
    }

    @Test
    void createTask_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest());
    }

//    @Test
//    void updateTask_valid_returns200() throws Exception {
//        when(taskService.updateTask(eq(1), any(TaskUpdateDTO.class))).thenReturn(response(1));
//
//        mockMvc.perform(put("/api/tasks/1").contentType(MediaType.APPLICATION_JSON)
//                        .content("{\"title\":\"Updated title\"}"))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.taskId").value(1));
//    }

    @Test
    void updateTask_blankTitle_returns400() throws Exception {
        mockMvc.perform(put("/api/tasks/1").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists());
        verifyNoInteractions(taskService);
    }

//    @Test
//    void deleteTask_returns204() throws Exception {
//        mockMvc.perform(delete("/api/tasks/1")).andExpect(status().isNoContent());
//        verify(taskService).deleteTask(1);
//    }

//    @Test
//    void updateTaskStatus_valid_returns200() throws Exception {
//        when(taskService.updateTaskStatus(eq(1), any(TaskStatusUpdateDTO.class))).thenReturn(response(1));
//
//        mockMvc.perform(patch("/api/tasks/1/status").contentType(MediaType.APPLICATION_JSON)
//                        .content("{\"status\":\"COMPLETED\"}"))
//                .andExpect(status().isOk());
//    }

    @Test
    void updateTaskStatus_invalidStatus_returns400() throws Exception {
        mockMvc.perform(patch("/api/tasks/1/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.status").exists());
    }

//    @Test
//    void updateTaskStatus_reopenCompleted_returns400() throws Exception {
//        when(taskService.updateTaskStatus(eq(1), any(TaskStatusUpdateDTO.class)))
//                .thenThrow(new InvalidTaskStatusException("A COMPLETED task cannot be changed back to PENDING"));
//
//        mockMvc.perform(patch("/api/tasks/1/status").contentType(MediaType.APPLICATION_JSON)
//                        .content("{\"status\":\"PENDING\"}"))
//                .andExpect(status().isBadRequest())
//                .andExpect(jsonPath("$.message").value(containsString("COMPLETED")));
//    }

    @Test
    void getTasksByStatus_returns200() throws Exception {
        when(taskService.getTasksByStatus("PENDING")).thenReturn(List.of(response(1)));

        mockMvc.perform(get("/api/tasks/status").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void getTasksByStatus_invalid_returns400() throws Exception {
        when(taskService.getTasksByStatus("BAD")).thenThrow(new InvalidTaskStatusException("bad status"));

        mockMvc.perform(get("/api/tasks/status").param("status", "BAD"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getOverdueTasks_returns200() throws Exception {
        when(taskService.getOverdueTasks()).thenReturn(List.of(response(1)));

        mockMvc.perform(get("/api/tasks/overdue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void getTasksByUserId_returns200() throws Exception {
        when(taskService.getTasksByUserId(1)).thenReturn(List.of(response(1)));

        mockMvc.perform(get("/api/tasks/user/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(1));
    }

    @Test
    void getTasksByPriority_returns200() throws Exception {
        when(taskService.getTasksByPriority("HIGH")).thenReturn(List.of(response(1)));

        mockMvc.perform(get("/api/tasks/priority").param("priority", "HIGH"))
                .andExpect(status().isOk());
    }

    @Test
    void getTasksByPriority_invalid_returns400() throws Exception {
        when(taskService.getTasksByPriority("BAD")).thenThrow(new InvalidTaskPriorityException("bad priority"));

        mockMvc.perform(get("/api/tasks/priority").param("priority", "BAD"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchTasksByTitle_returns200() throws Exception {
        when(taskService.searchTasksByTitle("test")).thenReturn(List.of(response(1)));

        mockMvc.perform(get("/api/tasks/search").param("title", "test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}