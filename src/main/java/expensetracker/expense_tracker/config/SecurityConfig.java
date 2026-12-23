package expensetracker.expense_tracker.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Main Spring Security configuration for the REST API.
 *
 * How requests are secured:
 * - The client logs in and receives a JWT access token.
 * - It sends that token in the header "Authorization: Bearer <token>".
 * - Spring Security's resource server support reads the header and checks
 *   the token with the JwtDecoder bean from JwtConfig. No custom filter
 *   is needed.
 *
 * This class does not create a JwtDecoder or a PasswordEncoder. Those beans
 * already exist in JwtConfig and PasswordEncoderConfig.
 */
// @Configuration marks this class as a source of beans.
// @EnableWebSecurity turns on Spring Security's web protection.
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Defines the security rules as a SecurityFilterChain: a list of
     * security filters that every HTTP request passes through.
     *
     * HttpSecurity is the builder used to describe those rules.
     * Spring injects it automatically.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF (Cross-Site Request Forgery) attacks abuse cookies that
                // browsers send automatically. This API never uses cookies for
                // authentication. The token is added manually in the
                // Authorization header, so CSRF protection is not needed.
                .csrf(AbstractHttpConfigurer::disable)

                // STATELESS: the server never creates or uses an HTTP session.
                // Every request must carry its own token.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Turn off login methods that this API does not use.
                // Form login is the HTML login page, and HTTP Basic sends
                // the username and password with every request.
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)

                // Rules are checked from top to bottom, and the first match wins.
                .authorizeHttpRequests(auth -> auth
                        // Spring forwards failed requests internally to an "error"
                        // dispatch to build the error response. Allowing it lets
                        // Spring produce the correct status and body.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        // Public endpoints: anyone can register or log in,
                        // because they have no token yet.
                        .requestMatchers(HttpMethod.POST,
                                "/api/users/register",
                                "/api/users/login").permitAll()

                        // Public read-only access to categories.
                        // Only GET is allowed. Other methods fall to denyAll() below.
                        .requestMatchers(HttpMethod.GET,
                                "/api/categories",
                                "/api/categories/{id}").permitAll()

                        // Expenses are private. A valid token is required.
                        .requestMatchers("/api/expenses", "/api/expenses/**").authenticated()

                        // Deny everything else by default. A new endpoint stays
                        // blocked until you deliberately allow it above.
                        // Wallet endpoints require JWT authentication.
                        .requestMatchers(
                          "/api/wallets",
                        "/api/wallets/**"
                        ).authenticated()
                        .anyRequest().denyAll()
                )

                // Resource server: the API accepts JWTs from the Bearer header.
                // Customizer.withDefaults() uses the JwtDecoder bean from JwtConfig.
                //
                // Error responses with the default setup:
                // - 401 Unauthorized: no token, or an invalid or expired token.
                //   The response includes a WWW-Authenticate: Bearer header.
                // - 403 Forbidden: the user is logged in but not allowed.
                //   Requests to blocked URLs also get 401 when no valid token
                //   was sent, and 403 when a valid token was sent.
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

        // CORS is not configured here, so browsers on other origins are not
        // given access. If a web front end needs it later, add a
        // CorsConfigurationSource bean that lists only your exact origins,
        // and never "*".

        return http.build();
    }
}