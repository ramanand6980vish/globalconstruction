
package com.globalconstruction.portal.auth.service;

import com.globalconstruction.portal.auth.dto.AuthUserResponse;
import com.globalconstruction.portal.auth.dto.CreateAuthUserRequest;
import com.globalconstruction.portal.auth.dto.UpdateAuthUserRequest;
import com.globalconstruction.portal.auth.entity.AuthRole;
import com.globalconstruction.portal.auth.entity.AuthUser;
import com.globalconstruction.portal.auth.repository.AuthRoleRepository;
import com.globalconstruction.portal.auth.repository.AuthUserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Set;

@Service
public class AuthUserManagementService {

    private final AuthUserRepository authUserRepository;
    private final AuthRoleRepository authRoleRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthUserManagementService(
            AuthUserRepository authUserRepository,
            AuthRoleRepository authRoleRepository,
            PasswordEncoder passwordEncoder) {

        this.authUserRepository = authUserRepository;
        this.authRoleRepository = authRoleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthUserResponse createUser(CreateAuthUserRequest request) {

        // Normalize input
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String roleName = request.getRole().trim().toUpperCase(Locale.ROOT);

        // Only ADMIN and SUPERVISOR can be created through this API
        if (!Set.of("ADMIN", "SUPERVISOR").contains(roleName)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only ADMIN and SUPERVISOR roles are allowed"
            );
        }

        // Check duplicate username
        if (authUserRepository.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists"
            );
        }

        // Check duplicate email
        if (authUserRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        // Find role from auth_role table
        AuthRole role = authRoleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Role not found: " + roleName
                ));

        // Create new user
        AuthUser user = new AuthUser();

        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());

        user.setCompanyId(request.getCompanyId());
        user.setEmployeeId(request.getEmployeeId());

        user.setEnabled(true);
        user.setAccountNonLocked(true);

        user.setRoles(new java.util.HashSet<>(Set.of(role)));

        // Save user
        AuthUser savedUser = authUserRepository.save(user);

        // Return safe response (never return password hash)
        return toResponse(savedUser);
    }
    

@Transactional(readOnly = true)
public java.util.List<AuthUserResponse> getAllUsers() {

    return authUserRepository.findAll()
            .stream()
            .map(this::toResponse)
            .toList();
}

@Transactional(readOnly = true)
public AuthUserResponse getUserById(Long userId) {

    AuthUser user = authUserRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found with ID: " + userId
            ));

    return toResponse(user);
}

@Transactional
public void deleteUser(Long userId) {

    AuthUser user = authUserRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found with ID: " + userId
            ));

    authUserRepository.delete(user);
}

@Transactional
public AuthUserResponse updateUser(
        Long userId,
        UpdateAuthUserRequest request,
        boolean replaceAll) {

    AuthUser user = authUserRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found with ID: " + userId
            ));

    // PUT requires the main editable fields.
    if (replaceAll) {
        if (isBlank(request.getUsername())
                || isBlank(request.getEmail())
                || isBlank(request.getFullName())
                || isBlank(request.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Username, email, full name and role are required for PUT"
            );
        }
    }

    // Update username
    if (request.getUsername() != null) {
        String username = request.getUsername().trim();

        if (username.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Username cannot be blank"
            );
        }

        authUserRepository.findByUsernameIgnoreCase(username)
                .ifPresent(existing -> {
                    if (!existing.getUserId().equals(user.getUserId())) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Username already exists"
                        );
                    }
                });

        user.setUsername(username);
    }

    // Update email
    if (request.getEmail() != null) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (email.isBlank() || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter a valid email address"
            );
        }

        authUserRepository.findByEmailIgnoreCase(email)
                .ifPresent(existing -> {
                    if (!existing.getUserId().equals(user.getUserId())) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Email already exists"
                        );
                    }
                });

        user.setEmail(email);
    }

    // Update full name
    if (request.getFullName() != null) {
        if (request.getFullName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Full name cannot be blank"
            );
        }
        user.setFullName(request.getFullName().trim());
    }

    // Update company and employee association
    if (request.getCompanyId() != null) {
        user.setCompanyId(request.getCompanyId().trim());
    }

    if (request.getEmployeeId() != null) {
        user.setEmployeeId(request.getEmployeeId().trim());
    }

    // Update role
    if (request.getRole() != null) {
        String roleName = request.getRole().trim().toUpperCase(Locale.ROOT);

        AuthRole role = authRoleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Role not found: " + roleName
                ));

        user.setRoles(new java.util.HashSet<>(Set.of(role)));
    }

    // Update account status
    if (request.getEnabled() != null) {
        user.setEnabled(request.getEnabled());
    }

    if (request.getAccountNonLocked() != null) {
        user.setAccountNonLocked(request.getAccountNonLocked());
    }

    // Update profile picture URL
    if (request.getProfilePicUrl() != null) {
        String url = request.getProfilePicUrl().trim();

        if (!url.isEmpty()
                && (!url.startsWith("https://")
                || !url.contains("res.cloudinary.com"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid profile picture URL"
            );
        }

        user.setProfilePicUrl(url.isEmpty() ? null : url);
    }

    AuthUser updatedUser = authUserRepository.save(user);

    return toResponse(updatedUser);
}

private boolean isBlank(String value) {
    return value == null || value.isBlank();
}


    private AuthUserResponse toResponse(AuthUser user) {

        AuthUserResponse response = new AuthUserResponse();

        response.setUserId(user.getUserId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setFullName(user.getFullName());
        response.setCompanyId(user.getCompanyId());
        response.setEmployeeId(user.getEmployeeId());
        response.setProfilePicUrl(user.getProfilePicUrl());
        response.setEnabled(user.isEnabled());
        response.setAccountNonLocked(user.isAccountNonLocked());
        response.setCreatedAt(user.getCreatedAt());
        response.setUpdatedAt(user.getUpdatedAt());

        response.setRoles(
                user.getRoles()
                        .stream()
                        .map(AuthRole::getRoleName)
                        .collect(java.util.stream.Collectors.toSet())
        );

        return response;
    }
}
