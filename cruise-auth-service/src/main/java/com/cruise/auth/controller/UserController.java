package com.cruise.auth.controller;

import com.cruise.auth.entity.User;
import com.cruise.auth.service.UserService;
import com.cruise.common.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * Controller quản lý tài khoản người dùng và hành khách
 */
@RestController
@RequestMapping("/api/auth/users")
public class UserController {

    private final UserService userService;
    private final com.cruise.auth.service.JwtService jwtService;

    @org.springframework.beans.factory.annotation.Autowired
    public UserController(UserService userService, @org.springframework.lang.Nullable com.cruise.auth.service.JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    public UserController(UserService userService) {
        this(userService, (com.cruise.auth.service.JwtService) null);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<java.util.List<com.cruise.auth.dto.UserResponseDto>>> getAllUsers() {
        java.util.List<com.cruise.auth.dto.UserResponseDto> users = userService.getAllUsers().stream()
                .map(this::mapToResponseDto)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved successfully", users));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<com.cruise.auth.dto.UserResponseDto>> createUser(@jakarta.validation.Valid @RequestBody com.cruise.auth.dto.UserDto userDto) {
        try {
            User user = new User();
            user.setUsername(userDto.getUsername());
            user.setPassword(userDto.getPassword());
            user.setFullName(userDto.getFullName());
            user.setEmail(userDto.getEmail());
            user.setRole(userDto.getRole());
            user.setCabinNumber(userDto.getCabinNumber());
            user.setRfidTag(userDto.getRfidTag());
            if (userDto.getActive() != null) {
                user.setActive(userDto.getActive());
            }

            User created = userService.registerUser(user);
            com.cruise.auth.dto.UserResponseDto responseDto = mapToResponseDto(created);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.ok("User created successfully", responseDto));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(ex.getMessage()));
        }
    }

    @GetMapping("/{identifier}")
    public ResponseEntity<ApiResponse<com.cruise.auth.dto.UserResponseDto>> getUserByUsername(@PathVariable String identifier) {
        Optional<User> user = Optional.empty();
        if (identifier != null && identifier.matches("\\d+")) {
            user = userService.getUserById(Long.parseLong(identifier));
        }
        if (user.isEmpty()) {
            user = userService.getUserByUsername(identifier);
        }
        return user.map(u -> ResponseEntity.ok(ApiResponse.ok("User found", mapToResponseDto(u))))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("User not found: " + identifier)));
    }

    @DeleteMapping("/{username}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable String username,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Missing or invalid Authorization header"));
        }
        String token = authHeader.substring(7).trim();
        if (jwtService == null || !jwtService.validateToken(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid or expired authentication token"));
        }
        String role = jwtService.extractRole(token);
        if (!isAdministrator(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Access denied: Administrator privileges required"));
        }
        userService.deleteUserByUsername(username);
        return ResponseEntity.ok(ApiResponse.ok("User deleted successfully", null));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<com.cruise.auth.dto.UserResponseDto>> activateUser(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return updateUserActiveStatus(id, true, authHeader);
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<com.cruise.auth.dto.UserResponseDto>> deactivateUser(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return updateUserActiveStatus(id, false, authHeader);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<com.cruise.auth.dto.UserResponseDto>> updateUser(
            @PathVariable Long id,
            @RequestBody com.cruise.auth.dto.UserDto userDto,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Missing or invalid Authorization header"));
        }
        String token = authHeader.substring(7).trim();
        if (jwtService == null || !jwtService.validateToken(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid or expired authentication token"));
        }
        String role = jwtService.extractRole(token);
        if (!isAdministrator(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Access denied: Administrator privileges required"));
        }
        try {
            User updated = userService.updateUser(id, userDto);
            return ResponseEntity.ok(ApiResponse.ok("User updated successfully", mapToResponseDto(updated)));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(ex.getMessage()));
        }
    }

    private ResponseEntity<ApiResponse<com.cruise.auth.dto.UserResponseDto>> updateUserActiveStatus(
            Long id,
            boolean active,
            String authHeader
    ) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Missing or invalid Authorization header"));
        }
        String token = authHeader.substring(7).trim();
        if (jwtService == null || !jwtService.validateToken(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid or expired authentication token"));
        }
        String role = jwtService.extractRole(token);
        if (!isAdministrator(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Access denied: Administrator privileges required"));
        }
        try {
            User updated = userService.setUserActive(id, active);
            return ResponseEntity.ok(ApiResponse.ok(
                    active ? "User activated successfully" : "User deactivated successfully",
                    mapToResponseDto(updated)
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(ex.getMessage()));
        }
    }

    private com.cruise.auth.dto.UserResponseDto mapToResponseDto(User user) {
        return com.cruise.auth.dto.UserResponseDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .cabinNumber(user.getCabinNumber())
                .rfidTag(user.getRfidTag())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
    }

    private static final java.util.Set<String> ADMIN_ROLES = java.util.Set.of(
            "SYSTEM_ADMIN", "ADMIN", "OPERATIONS_MANAGER"
    );

    private boolean isAdministrator(String role) {
        if (role == null) {
            return false;
        }
        String normalized = role.startsWith("ROLE_") ? role.substring(5) : role;
        return ADMIN_ROLES.contains(normalized.toUpperCase(java.util.Locale.ROOT));
    }
}
