
package org.springframework.samples.fitslot.configuration;

import static org.springframework.security.config.Customizer.withDefaults;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.samples.fitslot.configuration.jwt.AuthEntryPointJwt;
import org.springframework.samples.fitslot.configuration.jwt.AuthTokenFilter;
import org.springframework.samples.fitslot.configuration.services.UserDetailsServiceImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Autowired
    UserDetailsServiceImpl userDetailsService;

    @Autowired
    private AuthEntryPointJwt unauthorizedHandler;

    @Autowired
    DataSource dataSource;

    private static final String ADMIN = "ADMIN";
    private static final String GYM_OWNER = "GYM_OWNER";
    private static final String MEMBER = "MEMBER";
    private static final String RECEPTIONIST = "RECEPTIONIST";
    private static final String INSTRUCTOR = "INSTRUCTOR";

    @Bean
    protected SecurityFilterChain configure(HttpSecurity http)
            throws Exception {

        http
                .cors(withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.disable()))
                .exceptionHandling(exceptionHandling -> exceptionHandling.authenticationEntryPoint(
                        unauthorizedHandler))

                .authorizeHttpRequests(auth -> auth

                        // Static resources
                        .requestMatchers(
                                PathRequest.toStaticResources()
                                        .atCommonLocations())
                        .permitAll()

                        // H2 Console
                        .requestMatchers(
                                PathRequest.toH2Console())
                        .permitAll()

                        .requestMatchers("/h2-console/**")
                        .permitAll()

                        // Public pages
                        .requestMatchers("/", "/oups")
                        .permitAll()

                        // Swagger / OpenAPI
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/swagger-resources/**")
                        .permitAll()

                        // Public API
                        .requestMatchers("/api/v1/auth/**")
                        .permitAll()

                        .requestMatchers("/api/v1/developers")
                        .permitAll()

                        .requestMatchers("/api/v1/plan")
                        .permitAll()

                        .requestMatchers("/api/v1/gyms")
                        .permitAll()

                        // Own profile, for any signed-in user
                        .requestMatchers(HttpMethod.GET, "/api/v1/profile/me")
                        .authenticated()

                        // Administrator endpoints
                        .requestMatchers("/api/v1/users/**")
                        .hasAuthority(ADMIN)

                        .requestMatchers("/api/v1/gymOwners/all")
                        .hasAuthority(ADMIN)

                        .requestMatchers("/api/v1/classs/stats")
                        .hasAuthority(ADMIN)

                        .requestMatchers("/api/v1/instructors/stats")
                        .hasAuthority(ADMIN)

                        // Gym owner endpoints
                        .requestMatchers("/api/v1/gymOwners/**")
                        .hasAnyAuthority(ADMIN, GYM_OWNER)

                        // Member visits
                        .requestMatchers("/api/v1/visits/**")
                        .hasAnyAuthority(MEMBER, RECEPTIONIST)

                        // Existing class endpoints
                        .requestMatchers("/api/v1/classs")
                        .authenticated()

                        .requestMatchers("/api/v1/classs/**")
                        .authenticated()

                        // ========================================
                        // CLASS SCHEDULE AND AVAILABILITY
                        // Members can view scheduled classes
                        // and available spots.
                        // ========================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/class-sessions",
                                "/api/v1/class-sessions/*",
                                "/api/class-sessions",
                                "/api/class-sessions/*")
                        .hasAnyAuthority(
                                MEMBER,
                                GYM_OWNER,
                                ADMIN)

                        // ========================================
                        // INSTRUCTOR SUBSTITUTION
                        // Only gym owners can substitute instructors
                        // ========================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/class-sessions/*/available-instructors")
                        .hasAuthority(GYM_OWNER)

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/class-sessions/*/instructor")
                        .hasAuthority(GYM_OWNER)
                        // Members can book class sessions
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/class-sessions/*/reservations",
                                "/api/class-sessions/*/reservations")
                        .hasAuthority(MEMBER)
                        // Members can cancel their class reservations
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/class-sessions/*/reservations",
                                "/api/class-sessions/*/reservations")
                        .hasAuthority(MEMBER)

                        // Members can retrieve their own reservations
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/class-sessions/reservations/me",
                                "/api/class-sessions/reservations/me")
                        .hasAuthority(MEMBER)

                        // Other class session operations
                        .requestMatchers(
                                "/api/v1/class-sessions/**")
                        .hasAnyAuthority(GYM_OWNER, ADMIN)

                        .requestMatchers(
                                "/api/class-sessions/**")
                        .hasAnyAuthority(GYM_OWNER, ADMIN)

                        // Gym management
                        .requestMatchers("/api/v1/gyms/**")
                        .hasAnyAuthority(GYM_OWNER, ADMIN)

                        // Instructor availability
                        .requestMatchers(
                                "/api/v1/instructors/me/availability",
                                "/api/v1/instructors/me/availability/**")
                        .hasAuthority(INSTRUCTOR)

                        // Instructor information
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/instructors/me/classes",
                                "/api/v1/instructors/me/classes/**")
                        .hasAuthority(INSTRUCTOR)

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/instructors/me/classes/*/cancel")
                        .hasAuthority(INSTRUCTOR)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/instructors/**")
                        .authenticated()

                        // Creating an instructor also creates their account
                        .requestMatchers(HttpMethod.POST, "/api/v1/instructors")
                        .hasAuthority(GYM_OWNER)

                        // Other instructor operations
                        .requestMatchers("/api/v1/instructors/**")
                        .hasAnyAuthority(
                                ADMIN,
                                INSTRUCTOR,
                                GYM_OWNER)

                        // Members can retrieve only their own medical certificate
                        // and membership through the /me endpoints.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/members/me/medical-certificate",
                                "/api/v1/members/me/membership")
                        .hasAuthority(MEMBER)

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/members/me/membership/freezes")
                        .hasAuthority(MEMBER)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/members/me/notifications")
                        .hasAuthority(MEMBER)

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/members/me/notifications/*/read")
                        .hasAuthority(MEMBER)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/members/me/questions")
                        .hasAuthority(MEMBER)

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/members/me/questions")
                        .hasAuthority(MEMBER)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/receptionist/member-questions")
                        .hasAuthority(RECEPTIONIST)

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/receptionist/member-questions/*/answer")
                        .hasAuthority(RECEPTIONIST)

                        // Member records are available to staff, but the
                        // medical-certificate endpoints remain staff-restricted.
                        .requestMatchers(
                                "/api/v1/members/*/medical-certificates/**")
                        .hasAnyAuthority(ADMIN, RECEPTIONIST)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/members",
                                "/api/v1/members/*",
                                "/api/v1/members/*/remaining-passes")
                        .hasAnyAuthority(GYM_OWNER, ADMIN, RECEPTIONIST)

                        // Member management
                        .requestMatchers("/api/v1/members/**")
                        .hasAnyAuthority(ADMIN, RECEPTIONIST)

                        // Access management
                        .requestMatchers("/api/v1/access/**")
                        .hasAnyAuthority(ADMIN, RECEPTIONIST)

                        // Payments
                        .requestMatchers("/api/v1/payments/**")
                        .hasAnyAuthority(ADMIN, RECEPTIONIST)

                        // Membership tiers - Public price list
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/membership-tiers")
                        .permitAll()

                        // Membership tiers - Read
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/membership-tiers/**")
                        .hasAnyAuthority(
                                GYM_OWNER,
                                ADMIN,
                                RECEPTIONIST)

                        // Membership tiers - Management
                        .requestMatchers("/api/membership-tiers/**")
                        .hasAuthority(GYM_OWNER)

                        // Time bands
                        .requestMatchers("/api/time-bands/**")
                        .hasAuthority(GYM_OWNER)

                        // Deny all other requests
                        .anyRequest().denyAll())

                .addFilterBefore(
                        authenticationJwtTokenFilter(),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthTokenFilter authenticationJwtTokenFilter() {
        return new AuthTokenFilter();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
