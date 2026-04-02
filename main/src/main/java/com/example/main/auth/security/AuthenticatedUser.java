package com.example.main.auth.security;

import com.example.main.auth.entity.User;
import com.example.main.auth.enums.RoleType;
import com.example.main.auth.enums.UserStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class AuthenticatedUser implements UserDetails, OAuth2User {

    private final User user;
    private final Map<String, Object> attributes;

    private AuthenticatedUser(User user, Map<String, Object> attributes) {
        this.user = user;
        this.attributes = attributes == null ? Collections.emptyMap() : attributes;
    }

    public static AuthenticatedUser fromUser(User user) {
        return new AuthenticatedUser(user, Collections.emptyMap());
    }

    public static AuthenticatedUser fromUser(User user, Map<String, Object> attributes) {
        return new AuthenticatedUser(user, attributes);
    }

    public User getUser() {
        return user;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<RoleType> roles = user.getRoles();
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .collect(Collectors.toSet());
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public String getName() {
        return user.getId().toString();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return user.getStatus() != UserStatus.BLOCKED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return user.getStatus() != UserStatus.BLOCKED;
    }
}