//package com.globalconstruction.portal.user.repository;
//
//import com.globalconstruction.portal.user.entity.AuthUser;
//import org.springframework.data.jpa.repository.JpaRepository;
//
//import java.util.Optional;
//
//public interface AuthUserRepository extends JpaRepository<AuthUser, Long> {
//
//    Optional<AuthUser> findByUsernameIgnoreCase(String username);
//
//    Optional<AuthUser> findByEmailIgnoreCase(String email);
//
//    boolean existsByUsernameIgnoreCase(String username);
//
//    boolean existsByEmailIgnoreCase(String email);
//}