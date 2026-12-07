//package com.globalconstruction.portal.user.service;
//
//import com.globalconstruction.portal.user.dto.CreateUserRequest;
//import com.globalconstruction.portal.user.dto.UserResponse;
//import com.globalconstruction.portal.user.entity.AuthRole;
//import com.globalconstruction.portal.user.entity.AuthUser;
//import com.globalconstruction.portal.user.repository.AuthRoleRepository;
//import com.globalconstruction.portal.user.repository.AuthUserRepository;
//
//import org.springframework.http.HttpStatus;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//import org.springframework.web.server.ResponseStatusException;
//
//import java.util.Set;
//import java.util.Locale;
//import java.util.stream.Collectors;
//
//@Service
//public class UserService {
//
//    private final AuthUserRepository userRepository;
//    private final AuthRoleRepository roleRepository;
//    private final PasswordEncoder passwordEncoder;
//
//    public UserService(
//            AuthUserRepository userRepository,
//            AuthRoleRepository roleRepository,
//            PasswordEncoder passwordEncoder) {
//        this.userRepository = userRepository;
//        this.roleRepository = roleRepository;
//        this.passwordEncoder = passwordEncoder;
//    }
//
//    @Transactional
//    public UserResponse createUser(CreateUserRequest request) {
//
//        String username = request.getUsername().trim();
//        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
//
//        if (userRepository.existsByUsernameIgnoreCase(username)) {
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT, "Username already exists");
//        }
//
//        if (userRepository.existsByEmailIgnoreCase(email)) {
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT, "Email already exists");
//        }
//
//        Set<AuthRole> roles = request.getRoles().stream()
//                .map(String::trim)
//                .map(roleName -> roleName.toUpperCase(Locale.ROOT))
//                .map(roleName -> roleRepository.findByRoleName(roleName)
//                        .orElseThrow(() -> new ResponseStatusException(
//                                HttpStatus.BAD_REQUEST,
//                                "Invalid role: " + roleName)))
//                .collect(Collectors.toSet());
//
//        AuthUser user = new AuthUser();
//
//        user.setUsername(username);
//        user.setEmail(email);
//        user.setFullName(request.getFullName().trim());
//        user.setPasswordHash(
//                passwordEncoder.encode(request.getPassword()));
//        user.setCompanyId(request.getCompanyId());
//        user.setEmployeeId(request.getEmployeeId());
//        user.setEnabled(true);
//        user.setAccountNonLocked(true);
//        user.setRoles(roles);
//
//        return toResponse(userRepository.save(user));
//    }
//
//    @Transactional(readOnly = true)
//    public Set<UserResponse> getAllUsers() {
//
//        return userRepository.findAll().stream()
//                .map(this::toResponse)
//                .collect(Collectors.toSet());
//    }
//
//    @Transactional
//    public void changeUserStatus(Long userId, boolean enabled) {
//
//        AuthUser user = userRepository.findById(userId)
//                .orElseThrow(() -> new ResponseStatusException(
//                        HttpStatus.NOT_FOUND, "User not found"));
//
//        user.setEnabled(enabled);
//
//        if (!enabled) {
//            // Disable all existing refresh tokens for this account.
//            // Existing access JWTs expire naturally within their short lifetime.
//        }
//    }
//
//    private UserResponse toResponse(AuthUser user) {
//
//        UserResponse response = new UserResponse();
//
//        response.setUserId(user.getUserId());
//        response.setUsername(user.getUsername());
//        response.setEmail(user.getEmail());
//        response.setFullName(user.getFullName());
//        response.setCompanyId(user.getCompanyId());
//        response.setEmployeeId(user.getEmployeeId());
//        response.setEnabled(user.isEnabled());
//
//        response.setRoles(user.getRoles().stream()
//                .map(AuthRole::getRoleName)
//                .collect(Collectors.toSet()));
//
//        return response;
//    }
//}