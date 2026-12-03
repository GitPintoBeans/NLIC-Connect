
package org.nlic.connect.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Verifies that authenticated sessions retain valid
 * account status and current authorization roles.
 *
 * Prevents outdated session privileges after an
 * administrator changes a user's account.
 *
 * @author James Pinto
 */
public class AccountSessionValidationFilter
        extends OncePerRequestFilter {

    private final UserDetailsService userDetailsService;

    public AccountSessionValidationFilter(
            UserDetailsService userDetailsService) {

        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        // Anonymous requests continue through
        // the existing security configuration.
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof
                        AnonymousAuthenticationToken) {

            filterChain.doFilter(request, response);
            return;
        }

        try {

            // Retrieve the account's current database state.
            UserDetails currentUser = userDetailsService
                    .loadUserByUsername(
                            authentication.getName()
                    );

            // Compare application authorization roles only.
            // Spring Security may include authentication factor
            // authorities that are not stored as database roles.
            Set<String> sessionRoles =
                    authentication.getAuthorities()
                            .stream()
                            .map(GrantedAuthority::getAuthority)
                            .filter(role -> role != null
                                    && role.startsWith("ROLE_"))
                            .collect(Collectors.toSet());

            Set<String> currentRoles =
                    currentUser.getAuthorities()
                            .stream()
                            .map(GrantedAuthority::getAuthority)
                            .filter(role -> role != null
                                    && role.startsWith("ROLE_"))
                            .collect(Collectors.toSet());

            // Reject outdated or disabled sessions.
            if (!currentUser.isEnabled()
                    || !currentRoles.equals(sessionRoles)) {

                invalidateSession(request, response);
                return;
            }

        } catch (UsernameNotFoundException exception) {

            // The account no longer exists or
            // no longer has valid authorization roles.
            invalidateSession(request, response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Removes an outdated authenticated session.
     */
    private void invalidateSession(
            HttpServletRequest request,
            HttpServletResponse response) {

        SecurityContextHolder.clearContext();

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        response.setStatus(
                HttpServletResponse.SC_FORBIDDEN
        );
    }
}
