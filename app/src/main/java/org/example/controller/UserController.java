package org.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.example.aspect.CheckRole;
import org.example.aspect.CheckStatus;
import org.example.aspect.PasswordValidation;
import org.example.dto.*;
import org.example.model.ErrorLog;
import org.example.model.Role;
import org.example.model.User;
import org.example.model.UserLog;
import org.example.repository.ErrorLogRepository;
import org.example.repository.RoleRepository;
import org.example.repository.UserLogRepository;
import org.example.repository.UserRepository;
import org.example.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final RoleRepository roleRepository;
    private final UserLogRepository userLogRepository;
    private final ErrorLogRepository errorLogRepository;
    public UserController(UserRepository userRepository, JwtUtil jwtUtil, RoleRepository roleRepository, UserLogRepository userLogRepository, ErrorLogRepository errorLogRepository) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.roleRepository = roleRepository;
        this.userLogRepository = userLogRepository;
        this.errorLogRepository = errorLogRepository;
    }

    @CheckStatus
    @PasswordValidation
    @PostMapping("/change-password")
    public ResponseEntity<String> changePassword(HttpServletRequest request, @RequestBody PasswordRequest passwordRequest) {
        String header = request.getHeader("Authorization");
        String token = header.substring(7);
        String username = jwtUtil.extractUsername(token);
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isEmpty()) {
            throw new RuntimeException("User not found!");
        }
        User findedUser = user.get();

        UserLog userLog = new UserLog();
        userLog.setUsername(username);
        userLog.setAction("PASSWORD_CHANGE");
        userLog.setTimestamp(LocalDateTime.now());
        userLogRepository.save(userLog);

        findedUser.setPassword(passwordRequest.getNewPassword());
        userRepository.save(findedUser);
        return ResponseEntity.ok("Password changed successfully");
    }

    @CheckStatus
    @PostMapping("/refresh-token")
    public ResponseEntity<String> refreshToken(@RequestBody RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        if (refreshToken == null) {
            throw new IllegalArgumentException("Refresh token is required");
        }
        if (jwtUtil.isTokenExpired(refreshToken)) {
            throw new RuntimeException("Refresh token is expired");
        }
        String username = jwtUtil.extractUsername(refreshToken);
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isEmpty()) {
            throw new RuntimeException("Invalid refresh token");
        }
        String newAccessToken = jwtUtil.generateToken(username);

        UserLog userLog = new UserLog();
        userLog.setUsername(username);
        userLog.setAction("TOKEN_REFRESH");
        userLog.setTimestamp(LocalDateTime.now());
        userLogRepository.save(userLog);

        return ResponseEntity.ok(newAccessToken);
    }
    //////////////////////////////////////////////////////////////////////////////////////////////////
    // Admin rolü ile erişilebilecek endpointler

    @CheckStatus
    @CheckRole("Admin")
    @GetMapping("/get-all-users")
    public ResponseEntity<List<User>> getAllUsers() {
        System.out.println("Controller'a girildi!");
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }

    @CheckStatus
    @CheckRole("Admin")
    @PostMapping("/add-user")
    public ResponseEntity<String> addUser(@RequestBody UserAddRequest newUser) {
        if (userRepository.findByUsername(newUser.getUsername()).isPresent()) {
            throw new RuntimeException("User already exists");
        }
        Optional<Role> normalUserRole = roleRepository.findByName("NormalUser");
        if (normalUserRole.isEmpty()) {
            throw new RuntimeException("NormalUser rolü bulunamadı.");
        }
        User user = new User();
        user.setUsername(newUser.getUsername());
        user.setPassword(newUser.getPassword());
        user.setEmail(newUser.getEmail());
        user.setPhone(newUser.getPhone());
        user.setStatus(newUser.getStatus());
        user.setRole(normalUserRole.get());
        userRepository.save(user);
        return ResponseEntity.ok("User added successfully");
    }

    @CheckStatus
    @CheckRole("Admin")
    @PostMapping("/delete-user")
    public ResponseEntity<String> deleteUser(@RequestBody String username) {
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isPresent()) {
            userRepository.delete(user.get());
            return ResponseEntity.ok("User deleted successfully");
        } else {
            throw new RuntimeException("User not found");
        }
    }

    @CheckStatus
    @CheckRole("Admin")
    @PostMapping("/update-user-admin")
    public ResponseEntity<String> updateUserAdmin(@RequestBody UpdateUserRequestAdmin updateUserRequestAdmin) {
        String username = updateUserRequestAdmin.getUsername();
        Optional<Role> newRole = roleRepository.findByName(updateUserRequestAdmin.getRole());
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isPresent() && newRole.isPresent()) {
            User findedUser = user.get();
            findedUser.setUsername(username);
            findedUser.setEmail(updateUserRequestAdmin.getEmail());
            findedUser.setPhone(updateUserRequestAdmin.getPhone());
            findedUser.setStatus(updateUserRequestAdmin.getStatus());
            findedUser.setRole(newRole.get());
            userRepository.save(findedUser);
            return ResponseEntity.ok("User updated successfully with admin role");
        } else {
            throw new RuntimeException("User or new role not found");
        }
    }
    @CheckStatus
    @CheckRole("Admin")
    @GetMapping("/get-user-logs")
    public ResponseEntity<List<UserLog>> getAllUserLogs() {
        List<UserLog> userLogs = userLogRepository.findAll();
        return ResponseEntity.ok(userLogs);
    }
    @CheckStatus
    @CheckRole("Admin")
    @GetMapping("/get-error-logs")
    public ResponseEntity<List<ErrorLog>> getAllErrorLogs() {
        List<ErrorLog> errorLogs = errorLogRepository.findAll();
        return ResponseEntity.ok(errorLogs);
    }
    //////////////////////////////////////////////////////////////////////////////////////////////////
    // Normal kullanıcıların erişebileceği endpointler

    @CheckStatus
    @PostMapping("/update-user")
    public ResponseEntity<String> updateUser(@RequestBody UpdateUserRequest updateUserRequest) {
        String username = updateUserRequest.getUsername();
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isPresent()) {
            User findedUser = user.get();
            findedUser.setEmail(updateUserRequest.getEmail());
            findedUser.setPhone(updateUserRequest.getPhone());
            userRepository.save(findedUser);
            return ResponseEntity.ok("User updated successfully");
        } else {
            throw new RuntimeException("User not found");
        }
    }
}