package com.globalconstruction.portal.common.security;

import com.globalconstruction.portal.auth.entity.AuthRole;
import com.globalconstruction.portal.auth.entity.AuthUser;
import com.globalconstruction.portal.auth.repository.AuthRoleRepository;
import com.globalconstruction.portal.auth.repository.AuthUserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@Configuration
public class AdminBootstrap {

    @Bean
    public ApplicationRunner createInitialAdmin(
            AuthUserRepository userRepository,
            AuthRoleRepository roleRepository,
            PasswordEncoder passwordEncoder,

            @Value("${app.bootstrap-admin.username:}")
            String username,

            @Value("${app.bootstrap-admin.email:}")
            String email,

            @Value("${app.bootstrap-admin.password:}")
            String password,

            @Value("${app.bootstrap-admin.full-name:System Administrator}")
            String fullName,

            @Value("${app.bootstrap-admin.company-id:}")
            String companyId) {

        return args -> {

            // Do not create an Admin if credentials are not configured.
            if (username.isBlank() || email.isBlank() || password.isBlank()) {
                System.out.println(
                        "Initial Admin bootstrap skipped: credentials not configured.");
                return;
            }

            if (password.length() < 10 || password.length() > 72) {
                throw new IllegalStateException(
                        "Bootstrap Admin password must be between 10 and 72 characters.");
            }

            AuthRole adminRole = roleRepository
                    .findByRoleName("ADMIN")
                    .orElseThrow(() -> new IllegalStateException(
                            "ADMIN role is missing. Check Flyway V12."));

            if (userRepository.existsByUsernameIgnoreCase(username)
                    || userRepository.existsByEmailIgnoreCase(email)) {

                System.out.println(
                        "Initial Admin already exists. Bootstrap skipped.");
                return;
            }

            AuthUser admin = new AuthUser();

            admin.setUsername(username.trim());
            admin.setEmail(email.trim().toLowerCase());
            admin.setFullName(fullName);
            admin.setPasswordHash(passwordEncoder.encode(password));
            admin.setCompanyId(
                    companyId.isBlank() ? null : companyId);
            admin.setEnabled(true);
            admin.setAccountNonLocked(true);
            admin.setRoles(Set.of(adminRole));

            userRepository.save(admin);

            System.out.println("Initial Admin account created.");
        };
    }
}