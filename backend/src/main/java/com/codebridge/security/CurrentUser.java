package com.codebridge.security;

import com.codebridge.users.Role;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The logged-in user. It is stored in the session, so it holds no password after login. */
public record CurrentUser(Long id, String email, String passwordHash, Role role) implements UserDetails {

    public CurrentUser withoutPassword() {
        return new CurrentUser(id, email, null, role);
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    /** The id, because the session table limits this name to 100 characters. */
    @Override
    public String getUsername() {
        return String.valueOf(id);
    }

    @Override
    public String toString() {
        return "CurrentUser[" + id + "]";
    }
}
