//package com.globalconstruction.portal.user.controller;
//
//import com.globalconstruction.portal.user.dto.CreateUserRequest;
//import com.globalconstruction.portal.user.dto.UserResponse;
//import com.globalconstruction.portal.user.service.UserService;
//
//import jakarta.validation.Valid;
//
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.Set;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/api/users")
//public class UserController {
//
//    private final UserService userService;
//
//    public UserController(UserService userService) {
//        this.userService = userService;
//    }
//
//    @PostMapping
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<UserResponse> createUser(
//            @Valid @RequestBody CreateUserRequest request) {
//
//        return ResponseEntity.status(HttpStatus.CREATED)
//                .body(userService.createUser(request));
//    }
//
//    @GetMapping
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<Set<UserResponse>> getAllUsers() {
//
//        return ResponseEntity.ok(userService.getAllUsers());
//    }
//
//    @PatchMapping("/{userId}/status")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<?> changeStatus(
//            @PathVariable Long userId,
//            @RequestBody Map<String, Boolean> request) {
//
//        Boolean enabled = request.get("enabled");
//
//        if (enabled == null) {
//            return ResponseEntity.badRequest()
//                    .body(Map.of("message", "enabled is required"));
//        }
//
//        userService.changeUserStatus(userId, enabled);
//
//        return ResponseEntity.ok(
//                Map.of("message", "User status updated successfully"));
//    }
//}