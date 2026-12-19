package com.TaskManagement.TaskManager.Service;
import com.TaskManagement.TaskManager.DTO.UserRequestDTO;
import com.TaskManagement.TaskManager.DTO.UserResponseDTO;
import com.TaskManagement.TaskManager.DTO.UserUpdateDTO;
import com.TaskManagement.TaskManager.Exceptions.EmailAlreadyExistsException;
import com.TaskManagement.TaskManager.Exceptions.UserNotFoundException;
import com.TaskManagement.TaskManager.Model.User;
import com.TaskManagement.TaskManager.Repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private UserService userService;

    private User user(int id, String name, String email) {
        User u = new User();
        u.setUserId(id);
        u.setUsername(name);
        u.setEmail(email);
        u.setPassword("secret1");
        return u;
    }

    @Test
    void getAllUsers_mapsWithoutPassword() {
        when(userRepository.findAll()).thenReturn(List.of(user(1, "alice", "a@x.com"), user(2, "bob", "b@x.com")));

        List<UserResponseDTO> result = userService.getAllUsers();

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).getUserId());
        assertEquals("alice", result.get(0).getUsername());
        assertEquals("a@x.com", result.get(0).getEmail());
    }

    @Test
    void getUserById_found() {
        when(userRepository.findById(1)).thenReturn(Optional.of(user(1, "alice", "a@x.com")));
        assertEquals("alice", userService.getUserById(1).getUsername());
    }

    @Test
    void getUserById_notFound_throws() {
        when(userRepository.findById(1)).thenReturn(Optional.empty());
        assertThrows(UserNotFoundException.class, () -> userService.getUserById(1));
    }

    @Test
    void createUser_success_normalisesInput() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setUserId(5);
            return u;
        });

        UserResponseDTO res = userService.createUser(new UserRequestDTO("  John  ", "  John@Example.COM ", "pass123"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("John", saved.getUsername());
        assertEquals("john@example.com", saved.getEmail());
        assertEquals("pass123", saved.getPassword());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(5, res.getUserId());
        assertEquals("john@example.com", res.getEmail());
    }

    @Test
    void createUser_duplicateEmail_throws() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);
        UserRequestDTO request = new UserRequestDTO("John", "john@example.com", "pass123");

        assertThrows(EmailAlreadyExistsException.class, () -> userService.createUser(request));
        verify(userRepository, never()).save(any());
    }

    //All received fields are null, so only the updatedAt timestamp should be changed
    @Test
    void updateUser_allFieldsNull_onlyTouchesTimestamp() {
        User existing = user(1, "alice", "a@x.com");
        when(userRepository.findById(1)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponseDTO res = userService.updateUser(1, new UserUpdateDTO());

        assertEquals("alice", res.getUsername());
        assertEquals("a@x.com", res.getEmail());
        assertEquals("secret1", existing.getPassword());
        assertNotNull(existing.getUpdatedAt());
        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    void updateUser_allFieldsChanged() {
        User existing = user(1, "alice", "a@x.com");
        when(userRepository.findById(1)).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmail("new@x.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponseDTO res = userService.updateUser(1, new UserUpdateDTO("  Alice2 ", " NEW@x.com ", "newpass1"));

        assertEquals("Alice2", res.getUsername());
        assertEquals("new@x.com", res.getEmail());
        assertEquals("newpass1", existing.getPassword());
    }

    @Test
    void updateUser_sameEmail_skipsUniquenessCheck() {
        User existing = user(1, "alice", "a@x.com");
        when(userRepository.findById(1)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponseDTO res = userService.updateUser(1, new UserUpdateDTO(null, " A@X.com ", null));

        assertEquals("a@x.com", res.getEmail());
        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    void updateUser_emailTakenByAnotherUser_throws() {
        when(userRepository.findById(1)).thenReturn(Optional.of(user(1, "alice", "a@x.com")));
        when(userRepository.existsByEmail("taken@x.com")).thenReturn(true);
        UserUpdateDTO req = new UserUpdateDTO(null, "taken@x.com", null);

        assertThrows(EmailAlreadyExistsException.class, () -> userService.updateUser(1, req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateUser_notFound_throws() {
        when(userRepository.findById(1)).thenReturn(Optional.empty());
        assertThrows(UserNotFoundException.class, () -> userService.updateUser(1, new UserUpdateDTO()));
    }

    @Test
    void deleteUser_success() {
        User existing = user(1, "alice", "a@x.com");
        when(userRepository.findById(1)).thenReturn(Optional.of(existing));

        userService.deleteUser(1);

        verify(userRepository).delete(existing);
    }

    @Test
    void deleteUser_notFound_throws() {
        when(userRepository.findById(1)).thenReturn(Optional.empty());
        assertThrows(UserNotFoundException.class, () -> userService.deleteUser(1));
        verify(userRepository, never()).delete(any());
    }
}