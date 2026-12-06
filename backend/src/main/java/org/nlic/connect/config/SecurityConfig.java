
package org.nlic.connect.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import jakarta.servlet.DispatcherType;

/**
 * Configures authentication, authorization, sessions,
 * CSRF protection, and CORS for NLIC Connect.
 *
 * @author James Pinto
 */
@Configuration
public class SecurityConfig {

        /**
     * Frontend origin permitted to communicate
     * with the application API.
     */
    @Value("${nlic.cors.allowed-origin:http://localhost:5173}")
    private String allowedOrigin = "http://localhost:5173";

    /**
     * Defines access control and security rules.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UserDetailsService userDetailsService) throws Exception {

        // Allow communication with the React frontend.
        http.cors(cors ->
                cors.configurationSource(corsConfigurationSource())
        );

        // Protect state-changing requests against CSRF.
        http.csrf(csrf ->
                csrf.csrfTokenRepository(
                        new HttpSessionCsrfTokenRepository()
                )
        );

        // Allow Spring Security to use HTTP sessions.
        http.sessionManagement(session ->
                session.sessionCreationPolicy(
                        SessionCreationPolicy.IF_REQUIRED
                )
        );

        // Configure public and protected endpoints.
        http.authorizeHttpRequests(authorize -> authorize

                // Allow internal error dispatches so validation
                // errors return the appropriate HTTP status.
                .dispatcherTypeMatchers(
                        DispatcherType.ERROR
                ).permitAll()

                // Public authentication endpoints.
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/auth/register",
                        "/api/auth/login"
                ).permitAll()

                // CSRF token retrieval for the frontend.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/auth/csrf"
                ).permitAll()

                // Public health endpoint.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/health"
                ).permitAll()

                // Public event viewing.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/events",
                        "/api/events/**"
                ).permitAll()

                // Authenticated members can view public
                // prayer requests on the Community Prayer Wall.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/prayer-requests/public"
                ).authenticated()

                // All other prayer request retrieval
                // remains restricted to church leadership.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/prayer-requests",
                        "/api/prayer-requests/**"
                ).hasAnyRole("ADMIN", "LEADER")

                // Members can submit prayer requests.
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/prayer-requests"
                ).authenticated()

                // Volunteer management is restricted to authorized
                // administrators and ministry leaders.
                .requestMatchers(
                        "/api/volunteer/management",
                        "/api/volunteer/management/**"
                ).hasAnyRole("ADMIN", "LEADER")

                // Authenticated members can view
                // their own volunteer signup history.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/volunteer/signups/me"
                ).authenticated()

                // Authenticated members can register
                // themselves for volunteer opportunities.
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/volunteer/signups"
                ).authenticated()

                // Access to another member's signup
                // history is restricted to administrators.
                .requestMatchers(
                        "/api/volunteer/signups/**"
                ).hasRole("ADMIN")

                // New Life Path leadership management is restricted
                // to administrators and authorized ministry leaders.
                .requestMatchers(
                        "/api/new-life-path/management",
                        "/api/new-life-path/management/**"
                ).hasAnyRole("ADMIN", "LEADER")

                // Authenticated members can view
                // their own New Life Path progress.
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/new-life-path/progress/me"
                ).authenticated()

                // Authenticated members can complete
                // steps in their own discipleship journey.
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/new-life-path/progress/me/*/complete"
                ).authenticated()

                // Access to another member's progress
                // remains restricted to administrators.
                .requestMatchers(
                        "/api/new-life-path/progress/**"
                ).hasRole("ADMIN")

                // Iteration 3: only leaders can list all event registrants.
                .requestMatchers(HttpMethod.GET,
                        "/api/event-registrations/event/*")
                    .hasAnyRole("ADMIN", "LEADER")

                // A member can see and manage only their own RSVPs.
                .requestMatchers(HttpMethod.GET,
                        "/api/event-registrations/me").authenticated()
                .requestMatchers(HttpMethod.POST,
                        "/api/event-registrations").authenticated()
                .requestMatchers(HttpMethod.DELETE,
                        "/api/event-registrations/*").authenticated()

                // Deny any other registration paths by default.
                .requestMatchers("/api/event-registrations/**").denyAll()

                // Aggregate dashboard reports are restricted to administrators.
                .requestMatchers("/api/admin/dashboard", "/api/admin/dashboard/**")
                    .hasRole("ADMIN")

                // Member and role management is restricted to administrators.
                .requestMatchers(
                        "/api/admin/members",
                        "/api/admin/members/**"
                ).hasRole("ADMIN")

                // Leader/admin event management; checked by Spring Security.
                .requestMatchers("/api/admin/events", "/api/admin/events/**")
                    .hasAnyRole("ADMIN", "LEADER")

                // All remaining requests require login.
                .anyRequest().authenticated()
        );

        // Disable HTTP Basic authentication.
        http.httpBasic(AbstractHttpConfigurer::disable);

        // Disable Spring's default HTML login form.
        http.formLogin(AbstractHttpConfigurer::disable);

        // Configure session logout.
        http.logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler(
                        (request, response, authentication) ->
                                response.setStatus(
                                        HttpStatus.NO_CONTENT.value()
                                )
                )
        );

        // Verify that authenticated sessions reflect
        // current account status and authorization roles.
        http.addFilterBefore(
                new AccountSessionValidationFilter(
                        userDetailsService
                ),
                AuthorizationFilter.class
        );
        return http.build();
    }

        /**
         * Configures the permitted frontend origin for
         * local development and production deployment.
         */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(
        List.of(allowedOrigin)
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Content-Type",
                        "X-CSRF-TOKEN"
                )
        );

        // Allow browser session cookies.
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/api/**",
                configuration
        );

        return source;
    }
}
