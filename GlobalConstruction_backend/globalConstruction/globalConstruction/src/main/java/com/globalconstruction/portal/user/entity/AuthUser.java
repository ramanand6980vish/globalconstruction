//package com.globalconstruction.portal.user.entity;
//
//import jakarta.persistence.*;
//import java.time.LocalDateTime;
//import java.util.HashSet;
//import java.util.Set;
//
//@Entity
//@Table(name = "auth_user")
//public class AuthUser {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    @Column(name = "user_id")
//    private Long userId;
//
//    @Column(nullable = false, unique = true, length = 100)
//    private String username;
//
//    @Column(nullable = false, unique = true, length = 150)
//    private String email;
//
//    @Column(name = "password_hash", nullable = false)
//    private String passwordHash;
//
//    @Column(name = "full_name", nullable = false, length = 150)
//    private String fullName;
//
//    @Column(name = "company_id", length = 30)
//    private String companyId;
//
//    @Column(name = "employee_id", length = 36)
//    private String employeeId;
//
//    @Column(nullable = false)
//    private boolean enabled = true;
//
//    @Column(name = "account_non_locked", nullable = false)
//    private boolean accountNonLocked = true;
//
//    @Column(name = "created_at", insertable = false, updatable = false)
//    private LocalDateTime createdAt;
//
//    @Column(name = "updated_at", insertable = false, updatable = false)
//    private LocalDateTime updatedAt;
//    
//    @Column(name = "profile_pic_url", length = 500)
//    private String profilePicUrl;
//
//    @ManyToMany(fetch = FetchType.EAGER)
//    @JoinTable(
//        name = "auth_user_role",
//        joinColumns = @JoinColumn(name = "user_id"),
//        inverseJoinColumns = @JoinColumn(name = "role_id")
//    )
//    private Set<AuthRole> roles = new HashSet<>();
//
//    public Long getUserId() { return userId; }
//    public void setUserId(Long userId) { this.userId = userId; }
//
//    public String getUsername() { return username; }
//    public void setUsername(String username) { this.username = username; }
//
//    public String getEmail() { return email; }
//    public void setEmail(String email) { this.email = email; }
//
//    public String getPasswordHash() { return passwordHash; }
//    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
//
//    public String getFullName() { return fullName; }
//    public void setFullName(String fullName) { this.fullName = fullName; }
//
//    public String getCompanyId() { return companyId; }
//    public void setCompanyId(String companyId) { this.companyId = companyId; }
//
//    public String getEmployeeId() { return employeeId; }
//    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
//
//    public boolean isEnabled() { return enabled; }
//    public void setEnabled(boolean enabled) { this.enabled = enabled; }
//
//    public boolean isAccountNonLocked() { return accountNonLocked; }
//    public void setAccountNonLocked(boolean accountNonLocked) {
//        this.accountNonLocked = accountNonLocked;
//    }
//
//    public LocalDateTime getCreatedAt() { return createdAt; }
//    public LocalDateTime getUpdatedAt() { return updatedAt; }
//
//    public Set<AuthRole> getRoles() { return roles; }
//    public void setRoles(Set<AuthRole> roles) { this.roles = roles; }
//    
//    public String getProfilePicUrl() {
//        return profilePicUrl;
//    }
//
//    public void setProfilePicUrl(String profilePicUrl) {
//        this.profilePicUrl = profilePicUrl;
//    }
//}