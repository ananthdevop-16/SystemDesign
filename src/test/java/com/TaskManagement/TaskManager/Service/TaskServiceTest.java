//package com.TaskManagement.TaskManager.Service;
//
//import com.TaskManagement.TaskManager.DTO.TaskRequestDTO;
//import com.TaskManagement.TaskManager.DTO.TaskResponseDTO;
//import com.TaskManagement.TaskManager.DTO.TaskStatusUpdateDTO;
//import com.TaskManagement.TaskManager.DTO.TaskUpdateDTO;
//import com.TaskManagement.TaskManager.Exceptions.InvalidTaskStatusException;
//import com.TaskManagement.TaskManager.Exceptions.TaskNotFoundException;
//import com.TaskManagement.TaskManager.Exceptions.UserNotFoundException;
//import com.TaskManagement.TaskManager.Model.Task;
//import com.TaskManagement.TaskManager.Model.TaskPriority;
//import com.TaskManagement.TaskManager.Model.TaskStatus;
//import com.TaskManagement.TaskManager.Model.User;
//import com.TaskManagement.TaskManager.Repository.TaskRepository;
//import com.TaskManagement.TaskManager.Repository.UserRepository;
//import com.TaskManagement.TaskManager.Service.TaskService;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.ArgumentCaptor;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Optional;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.eq;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//class TaskServiceTest {
//
//    private static final LocalDate DUE = LocalDate.of(2030, 1, 15);
//
//    @Mock
//    private TaskRepository taskRepository;
//    @Mock
//    private UserRepository userRepository;
//    @InjectMocks
//    private TaskService taskService;
//
//    // ---------- helpers ----------
//    private User user(int id, String name) {
//        User u = new User();
//        u.setUserId(id);
//        u.setUsername(name);
//        u.setEmail(name + "@mail.com");
//        u.setPassword("secret1");
//        return u;
//    }
//
//    private Task task(int id, TaskStatus status) {
//        Task t = new Task();
//        t.setTaskId(id);
//        t.setTitle("Task " + id);
//        t.setDescription("Desc");
//        t.setStatus(status);
//        t.setPriority(TaskPriority.MEDIUM);
//        t.setDueDate(DUE);
//        t.setUser(user(1, "alice"));
//        return t;
//    }
//
//    // ---------- getAllTasks / getTaskById ----------
//    @Test
//    void getAllTasks_returnsMappedDtos() {
//        when(taskRepository.findAll()).thenReturn(List.of(task(1, TaskStatus.PENDING), task(2, TaskStatus.COMPLETED)));
//
//        List<TaskResponseDTO> result = taskService.getAllTasks();
//
//        assertEquals(2, result.size());
//        TaskResponseDTO first = result.get(0);
//        assertEquals(1, first.getTaskId());
//        assertEquals("Task 1", first.getTitle());
//        assertEquals("Desc", first.getDescription());
//        assertEquals("PENDING", first.getStatus());
//        assertEquals("MEDIUM", first.getPriority());
//        assertEquals(DUE, first.getDueDate());
//        assertEquals(1, first.getUserId());
//        assertEquals("alice", first.getUsername());
//        assertEquals("COMPLETED", result.get(1).getStatus());
//    }
//
//    @Test
//    void getTaskById_found() {
//        when(taskRepository.findById(1)).thenReturn(Optional.of(task(1, TaskStatus.PENDING)));
//        assertEquals(1, taskService.getTaskById(1).getTaskId());
//    }
//
//    @Test
//    void getTaskById_notFound_throws() {
//        when(taskRepository.findById(99)).thenReturn(Optional.empty());
//        assertThrows(TaskNotFoundException.class, () -> taskService.getTaskById(99));
//    }
//
//    // ---------- createTask ----------
//    @Test
//    void createTask_success_trimsTitleAndParsesEnums() {
//        when(userRepository.findById(1)).thenReturn(Optional.of(user(1, "alice")));
//        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
//            Task t = inv.getArgument(0);
//            t.setTaskId(10);
//            return t;
//        });
//        TaskRequestDTO request = new TaskRequestDTO("  Write tests  ", "desc", "pending", "high", DUE, 1);
//
//        TaskResponseDTO response = taskService.createTask(request);
//
//        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
//        verify(taskRepository).save(captor.capture());
//        Task saved = captor.getValue();
//        assertEquals("Write tests", saved.getTitle());
//        assertEquals(TaskStatus.PENDING, saved.getStatus());
//        assertEquals(TaskPriority.HIGH, saved.getPriority());
//        assertEquals(10, response.getTaskId());
//        assertEquals("alice", response.getUsername());
//    }
//
//    @Test
//    void createTask_userNotFound_throws() {
//        when(userRepository.findById(5)).thenReturn(Optional.empty());
//        TaskRequestDTO request = new TaskRequestDTO("Title", "d", "PENDING", "LOW", DUE, 5);
//
//        assertThrows(UserNotFoundException.class, () -> taskService.createTask(request));
//        verify(taskRepository, never()).save(any());
//    }
//
//    // ---------- updateTask ----------
//    @Test
//    void updateTask_allFieldsNull_changesNothing() {
//        Task existing = task(1, TaskStatus.PENDING);
//        when(taskRepository.findById(1)).thenReturn(Optional.of(existing));
//        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
//
//        TaskResponseDTO res = taskService.updateTask(1, new TaskUpdateDTO());
//
//        assertEquals("Task 1", res.getTitle());
//        assertEquals("Desc", res.getDescription());
//        assertEquals("PENDING", res.getStatus());
//        assertEquals("MEDIUM", res.getPriority());
//        assertEquals(DUE, res.getDueDate());
//        assertEquals(1, res.getUserId());
//        verify(userRepository, never()).findById(any());
//    }
//
//    @Test
//    void updateTask_allFieldsSet_updatesEverything() {
//        Task existing = task(1, TaskStatus.PENDING);
//        when(taskRepository.findById(1)).thenReturn(Optional.of(existing));
//        when(userRepository.findById(2)).thenReturn(Optional.of(user(2, "bob")));
//        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
//        TaskUpdateDTO req = new TaskUpdateDTO("  New title  ", "New desc", "in_progress", "low", DUE.plusDays(1), 2);
//
//        TaskResponseDTO res = taskService.updateTask(1, req);
//
//        assertEquals("New title", res.getTitle());
//        assertEquals("New desc", res.getDescription());
//        assertEquals("IN_PROGRESS", res.getStatus());
//        assertEquals("LOW", res.getPriority());
//        assertEquals(DUE.plusDays(1), res.getDueDate());
//        assertEquals(2, res.getUserId());
//        assertEquals("bob", res.getUsername());
//    }
//
//    @Test
//    void updateTask_taskNotFound_throws() {
//        when(taskRepository.findById(7)).thenReturn(Optional.empty());
//        assertThrows(TaskNotFoundException.class, () -> taskService.updateTask(7, new TaskUpdateDTO()));
//    }
//
//    @Test
//    void updateTask_newUserNotFound_throws() {
//        when(taskRepository.findById(1)).thenReturn(Optional.of(task(1, TaskStatus.PENDING)));
//        when(userRepository.findById(8)).thenReturn(Optional.empty());
//        TaskUpdateDTO req = new TaskUpdateDTO();
//        req.setUserId(8);
//
//        assertThrows(UserNotFoundException.class, () -> taskService.updateTask(1, req));
//        verify(taskRepository, never()).save(any());
//    }
//
//    @Test
//    void updateTask_reopeningCompletedTask_throws() {
//        when(taskRepository.findById(1)).thenReturn(Optional.of(task(1, TaskStatus.COMPLETED)));
//        TaskUpdateDTO req = new TaskUpdateDTO();
//        req.setStatus("PENDING");
//
//        assertThrows(InvalidTaskStatusException.class, () -> taskService.updateTask(1, req));
//        verify(taskRepository, never()).save(any());
//    }
//
//    // ---------- deleteTask ----------
//    @Test
//    void deleteTask_success() {
//        Task existing = task(1, TaskStatus.PENDING);
//        when(taskRepository.findById(1)).thenReturn(Optional.of(existing));
//
//        taskService.deleteTask(1);
//
//        verify(taskRepository).delete(existing);
//    }
//
//    @Test
//    void deleteTask_notFound_throws() {
//        when(taskRepository.findById(1)).thenReturn(Optional.empty());
//        assertThrows(TaskNotFoundException.class, () -> taskService.deleteTask(1));
//        verify(taskRepository, never()).delete(any());
//    }
//
//    // ---------- queries ----------
//    @Test
//    void getTasksByStatus_usesParsedEnum() {
//        when(taskRepository.findByStatus(TaskStatus.IN_PROGRESS)).thenReturn(List.of(task(1, TaskStatus.IN_PROGRESS)));
//
//        List<TaskResponseDTO> res = taskService.getTasksByStatus("in_progress");
//
//        assertEquals(1, res.size());
//        assertEquals("IN_PROGRESS", res.get(0).getStatus());
//    }
//
//    @Test
//    void getOverdueTasks_excludesCompleted() {
//        when(taskRepository.findByDueDateBeforeAndStatusNot(any(LocalDate.class), eq(TaskStatus.COMPLETED)))
//                .thenReturn(List.of(task(1, TaskStatus.PENDING)));
//
//        List<TaskResponseDTO> res = taskService.getOverdueTasks();
//
//        assertEquals(1, res.size());
//        verify(taskRepository).findByDueDateBeforeAndStatusNot(LocalDate.now(), TaskStatus.COMPLETED);
//    }
//
//    @Test
//    void getTasksByUserId_userExists() {
//        when(userRepository.existsById(1)).thenReturn(true);
//        when(taskRepository.findByUser_UserId(1)).thenReturn(List.of(task(1, TaskStatus.PENDING)));
//
//        assertEquals(1, taskService.getTasksByUserId(1).size());
//    }
//
//    @Test
//    void getTasksByUserId_userMissing_throws() {
//        when(userRepository.existsById(1)).thenReturn(false);
//
//        assertThrows(UserNotFoundException.class, () -> taskService.getTasksByUserId(1));
//        verify(taskRepository, never()).findByUser_UserId(any());
//    }
//
//    @Test
//    void getTasksByPriority_usesParsedEnum() {
//        when(taskRepository.findByPriority(TaskPriority.HIGH)).thenReturn(List.of(task(1, TaskStatus.PENDING)));
//        assertEquals(1, taskService.getTasksByPriority("high").size());
//    }
//
//    @Test
//    void searchTasksByTitle_trimsInput() {
//        when(taskRepository.findByTitleContainingIgnoreCase("report")).thenReturn(List.of(task(1, TaskStatus.PENDING)));
//
//        assertEquals(1, taskService.searchTasksByTitle("  report  ").size());
//        verify(taskRepository).findByTitleContainingIgnoreCase("report");
//    }
//
//    // ---------- updateTaskStatus / changeStatus branches ----------
//    @Test
//    void updateTaskStatus_pendingToInProgress() {
//        when(taskRepository.findById(1)).thenReturn(Optional.of(task(1, TaskStatus.PENDING)));
//        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
//
//        TaskResponseDTO res = taskService.updateTaskStatus(1, new TaskStatusUpdateDTO("IN_PROGRESS"));
//
//        assertEquals("IN_PROGRESS", res.getStatus());
//    }
//
//    @Test
//    void updateTaskStatus_completedToCompleted_isAllowed() {
//        when(taskRepository.findById(1)).thenReturn(Optional.of(task(1, TaskStatus.COMPLETED)));
//        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
//
//        assertEquals("COMPLETED", taskService.updateTaskStatus(1, new TaskStatusUpdateDTO("completed")).getStatus());
//    }
//
//    @Test
//    void updateTaskStatus_completedToPending_throws() {
//        when(taskRepository.findById(1)).thenReturn(Optional.of(task(1, TaskStatus.COMPLETED)));
//
//        assertThrows(InvalidTaskStatusException.class,
//                () -> taskService.updateTaskStatus(1, new TaskStatusUpdateDTO("PENDING")));
//        verify(taskRepository, never()).save(any());
//    }
//
//    @Test
//    void updateTaskStatus_notFound_throws() {
//        when(taskRepository.findById(1)).thenReturn(Optional.empty());
//        assertThrows(TaskNotFoundException.class,
//                () -> taskService.updateTaskStatus(1, new TaskStatusUpdateDTO("PENDING")));
//    }
//}