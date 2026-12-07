//package com.globalconstruction.portal.user.entity;
//
//import jakarta.persistence.*;
//
//@Entity
//@Table(name = "auth_role")
//public class AuthRole {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    @Column(name = "role_id")
//    private Long roleId;
//
//    @Column(name = "role_name", nullable = false, unique = true, length = 40)
//    private String roleName;
//
//    @Column(length = 200)
//    private String description;
//
//    public Long getRoleId() {
//        return roleId;
//    }
//
//    public void setRoleId(Long roleId) {
//        this.roleId = roleId;
//    }
//
//    public String getRoleName() {
//        return roleName;
//    }
//
//    public void setRoleName(String roleName) {
//        this.roleName = roleName;
//    }
//
//    public String getDescription() {
//        return description;
//    }
//
//    public void setDescription(String description) {
//        this.description = description;
//    }
//}