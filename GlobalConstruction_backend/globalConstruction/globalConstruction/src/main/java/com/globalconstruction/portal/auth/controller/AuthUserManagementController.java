
package com.globalconstruction.portal.auth.controller;

import com.globalconstruction.portal.auth.dto.AuthUserResponse;
import com.globalconstruction.portal.auth.dto.CreateAuthUserRequest;
import com.globalconstruction.portal.auth.dto.UpdateAuthUserRequest;
import com.globalconstruction.portal.auth.service.AuthUserManagementService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class AuthUserManagementController {

    private final AuthUserManagementService userManagementService;

    public AuthUserManagementController(
            AuthUserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    // CREATE USER
    @PostMapping
    public ResponseEntity<AuthUserResponse> createUser(
            @Valid @RequestBody CreateAuthUserRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userManagementService.createUser(request));
    }

    // GET ALL USERS
    @GetMapping
    public ResponseEntity<List<AuthUserResponse>> getAllUsers() {

        return ResponseEntity.ok(
                userManagementService.getAllUsers()
        );
    }

    // GET USER BY ID
    @GetMapping("/{userId}")
    public ResponseEntity<AuthUserResponse> getUserById(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                userManagementService.getUserById(userId)
        );
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long userId) {

        userManagementService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    // PARTIALLY UPDATE USER
    @PatchMapping("/{userId}")
    public ResponseEntity<AuthUserResponse> updateUser(
            @PathVariable Long userId,
            @RequestBody UpdateAuthUserRequest request) {

        return ResponseEntity.ok(
                userManagementService.updateUser(userId, request, false)
        );
    }

    // REPLACE USER DETAILS
    @PutMapping("/{userId}")
    public ResponseEntity<AuthUserResponse> replaceUser(
            @PathVariable Long userId,
            @RequestBody UpdateAuthUserRequest request) {

        return ResponseEntity.ok(
                userManagementService.updateUser(userId, request, true)
        );
    }
}
