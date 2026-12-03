
package org.nlic.connect.config;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression tests for account session validation.
 *
 * Verifies that valid sessions remain authenticated
 * while outdated or disabled sessions are rejected.
 *
 * @author James Pinto
 */
class AccountSessionValidationFilterTest {

    private static final String EMAIL =
            "session.test@example.com";

    private UserDetailsService userDetailsService;
    private AccountSessionValidationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockHttpSession session;
    private FilterChain chain;

    @BeforeEach
    void setUp() {

        SecurityContextHolder.clearContext();

        userDetailsService = mock(UserDetailsService.class);
        chain = mock(FilterChain.class);

        filter = new AccountSessionValidationFilter(
                userDetailsService
        );

        request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setRequestURI("/api/auth/me");

        response = new MockHttpServletResponse();

        session = new MockHttpSession();
        request.setSession(session);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Creates an authenticated session containing
     * an application role and password factor.
     */
    private void authenticate(String role) {

        var authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        EMAIL,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + role
                                ),
                                new SimpleGrantedAuthority(
                                        "FACTOR_PASSWORD"
                                )
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    /**
     * Simulates the account's current database state.
     */
    private void currentAccount(
            String role,
            boolean active) {

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenReturn(
                        User.withUsername(EMAIL)
                                .password("unused-test-password")
                                .roles(role)
                                .disabled(!active)
                                .build()
                );
    }

    /**
     * Verifies that rejected sessions cannot
     * continue to protected application endpoints.
     */
    private void assertSessionRejected()
            throws Exception {

        assertEquals(403, response.getStatus());

        assertTrue(session.isInvalid());

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verify(chain, never())
                .doFilter(request, response);
    }

    /**
     * Regression coverage for the authentication
     * factor authority mismatch discovered during
     * member administration integration testing.
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "MEMBER",
            "LEADER",
            "ADMIN"
    })
    void unchangedRoleWithPasswordFactorShouldPass(
            String role) throws Exception {

        authenticate(role);
        currentAccount(role, true);

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertFalse(session.isInvalid());

        assertNotNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verify(chain).doFilter(request, response);
    }

    /**
     * Rejects outdated sessions following
     * account promotion or demotion.
     */
    @ParameterizedTest
    @CsvSource({
            "MEMBER, LEADER",
            "LEADER, MEMBER"
    })
    void changedRoleShouldInvalidateSession(
            String previousRole,
            String currentRole) throws Exception {

        authenticate(previousRole);
        currentAccount(currentRole, true);

        filter.doFilter(request, response, chain);

        assertSessionRejected();
    }

    @Test
    void disabledAccountShouldInvalidateSession()
            throws Exception {

        authenticate("MEMBER");
        currentAccount("MEMBER", false);

        filter.doFilter(request, response, chain);

        assertSessionRejected();
    }

    @Test
    void missingAccountShouldInvalidateSession()
            throws Exception {

        authenticate("MEMBER");

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenThrow(
                        new UsernameNotFoundException(
                                "Account unavailable"
                        )
                );

        filter.doFilter(request, response, chain);

        assertSessionRejected();
    }

    @Test
    void anonymousRequestShouldContinue()
            throws Exception {

        var authentication =
                new AnonymousAuthenticationToken(
                        "test-key",
                        "anonymousUser",
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_ANONYMOUS"
                                )
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void unauthenticatedRequestShouldContinue()
            throws Exception {

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(userDetailsService);
    }
}
