
package com.globalconstruction.portal.common.security;

import com.globalconstruction.portal.auth.entity.AuthUser;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;

public class AuthUserPrincipal implements UserDetails {

    private final AuthUser user;

    public AuthUserPrincipal(AuthUser user) {
        this.user = user;
    }

    public Long getUserId() {
        return user.getUserId();
    }

    public String getCompanyId() {
        return user.getCompanyId();
    }

    public String getEmployeeId() {
        return user.getEmployeeId();
    }

    public AuthUser getUser() {
        return user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(
                        "ROLE_" + role.getRoleName()))
                .toList();
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return user.isAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return user.isEnabled();
    }
}
