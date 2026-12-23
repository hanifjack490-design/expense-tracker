package expensetracker.expense_tracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * @Configuration tells Spring that this class contains bean definitions.
 * When the application starts, Spring scans this class (because it lives
 * under the base package expensetracker.expense_tracker) and processes
 * every @Bean method inside it.
 */
@Configuration
public class PasswordEncoderConfig {

    /**
     * @Bean tells Spring to call this method once at startup and keep the
     * returned object in the Spring container (the ApplicationContext).
     * Any other class, such as a future UserService, can then receive this
     * object through constructor injection instead of creating it manually.
     *
     * PasswordEncoder is an interface from Spring Security that defines
     * two main operations:
     *   - encode(rawPassword): converts a plain-text password into a hash
     *   - matches(rawPassword, encodedPassword): checks a plain-text
     *     password against a stored hash
     * Returning the interface type (not the concrete class) keeps the rest
     * of the application independent of the hashing algorithm, so it can be
     * changed later without touching the code that uses it.
     *
     * BCryptPasswordEncoder is the implementation of PasswordEncoder that
     * uses the BCrypt hashing algorithm. BCrypt is deliberately slow and
     * automatically adds a random salt to every password, so the same
     * password produces a different hash each time. Passwords are never
     * stored in plain text, and the hash cannot be reversed to recover the
     * original password.
     *
     * @return a BCrypt-based PasswordEncoder managed by Spring
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}