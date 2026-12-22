package com.ES.tickets.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Security expressions for ADMIN-only operations.
 * Used with @PreAuthorize("@adminSecurity.isAdmin(authentication)")
 */
@Component("adminSecurity")
public class AdminSecurity {

    /**
     * Checks if the authenticated user has ADMIN role.
     *
     * @param auth the authentication object
     * @return true if user has ROLE_ADMIN authority
     */
    public boolean isAdmin(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}