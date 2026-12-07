//package com.globalconstruction.portal.user.entity;
//
//import jakarta.persistence.*;
//import java.io.Serializable;
//
//@Entity
//@Table(name = "auth_user_role")
//@IdClass(AuthUserRole.AuthUserRoleId.class)
//public class AuthUserRole {
//
//    @Id
//    @Column(name = "user_id")
//    private Long userId;
//
//    @Id
//    @Column(name = "role_id")
//    private Long roleId;
//
//    public Long getUserId() {
//        return userId;
//    }
//
//    public void setUserId(Long userId) {
//        this.userId = userId;
//    }
//
//    public Long getRoleId() {
//        return roleId;
//    }
//
//    public void setRoleId(Long roleId) {
//        this.roleId = roleId;
//    }
//
//    public static class AuthUserRoleId implements Serializable {
//
//        private Long userId;
//        private Long roleId;
//
//        public AuthUserRoleId() {
//        }
//
//        public AuthUserRoleId(Long userId, Long roleId) {
//            this.userId = userId;
//            this.roleId = roleId;
//        }
//
//        @Override
//        public boolean equals(Object object) {
//            if (this == object) return true;
//            if (!(object instanceof AuthUserRoleId other)) return false;
//
//            return java.util.Objects.equals(userId, other.userId)
//                    && java.util.Objects.equals(roleId, other.roleId);
//        }
//
//        @Override
//        public int hashCode() {
//            return java.util.Objects.hash(userId, roleId);
//        }
//    }
//}