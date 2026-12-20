package com.TaskManagement.TaskManager.Service;


import com.TaskManagement.TaskManager.DTO.UserRequestDTO;
import com.TaskManagement.TaskManager.DTO.UserResponseDTO;
import com.TaskManagement.TaskManager.DTO.UserUpdateDTO;
import com.TaskManagement.TaskManager.Exceptions.EmailAlreadyExistsException;
import com.TaskManagement.TaskManager.Exceptions.UserNotFoundException;
import com.TaskManagement.TaskManager.Exceptions.UsernameAlreadyExistsException;
import com.TaskManagement.TaskManager.Model.User;
import com.TaskManagement.TaskManager.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepository userRepository,PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder=passwordEncoder;
    }

    // Get All Users
    /**
     * Retrieves all users from the database.
     *
     * @return a list of UserResponseDTO containing the details of all users.
     */
    public List<UserResponseDTO> getAllUsers() {

        List<UserResponseDTO>userDetail=userRepository.findAll().stream()
                .map(user->new UserResponseDTO(
                        user.getUserId(),
                        user.getUsername(),
                        user.getEmail())
                )
                .toList();

        return userDetail;
    }

    //To get User By ID
    public UserResponseDTO getUserById(Integer userId) {

        User user=userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return toResponseDTO(user);
    }

    // To Add a User
    /**
     * Creates a new user after checking whether the email already exists.
     *
     * @param request the user details provided for registration
     * @return UserResponseDTO containing the newly created user's details
     * @throws EmailAlreadyExistsException if the email is already registered
     */
    public UserResponseDTO createUser(UserRequestDTO request) {
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        if (userRepository.existsByUsername(request.getUsername().trim())) {
            throw new UsernameAlreadyExistsException(request.getUsername().trim());
        }
        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setEmail(email);

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );



        User savedUser = userRepository.save(user);
        return toResponseDTO(savedUser);
    }
    // To Update User
    /**
     * Updates the details of an existing user.
     *
     * @param userId the ID of the user to be updated
     * @param request the updated user details
     * @return UserResponseDTO containing the updated user's details
     * @throws UserNotFoundException if no user exists with the given ID
     */
    public UserResponseDTO updateUser(Integer userId, UserUpdateDTO request) {

        User user=userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        if (request.getUsername() != null) {
            String newUsername = request.getUsername().trim();

            if (!newUsername.equals(user.getUsername())
                    && userRepository.existsByUsername(newUsername)) {

                throw new UsernameAlreadyExistsException(newUsername);
            }

            user.setUsername(newUsername);
        }

        if (request.getEmail() != null) {
            String newEmail = request.getEmail().trim().toLowerCase();

            //if email is changed and the email is already exists throw exception
            if (!newEmail.equals(user.getEmail())
                    && userRepository.existsByEmail(newEmail)) {

                throw new EmailAlreadyExistsException(newEmail);
            }

            user.setEmail(newEmail);
        }

        if (request.getPassword() != null) {
            user.setPassword(
                    passwordEncoder.encode(request.getPassword())
            );
        }


        User updatedUser = userRepository.save(user);
        return toResponseDTO(updatedUser);
    }

    // To Delete a User by id
    public void deleteUser(Integer userId) {

        User user=userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        userRepository.delete(user);
    }


    // Entity -> Response DTO - password is deliberately left out
    private UserResponseDTO toResponseDTO(User user) {
        return new UserResponseDTO(user.getUserId(), user.getUsername(), user.getEmail());
    }

}
