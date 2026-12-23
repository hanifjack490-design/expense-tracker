package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.dto.LoginRequest;
import expensetracker.expense_tracker.dto.LoginResponse;
import expensetracker.expense_tracker.dto.UserResponse;
import expensetracker.expense_tracker.entity.User;
import expensetracker.expense_tracker.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

/**
 * Checks a user's email and password and, if they are correct,
 * creates a JWT access token.
 *
 * Security rules followed in this class:
 * - Every failure uses the same message, "Invalid email or password".
 *   This stops attackers from learning which emails are registered.
 * - A BCrypt comparison runs even when the email is unknown, so unknown
 *   emails and wrong passwords take about the same time to answer.
 * - Passwords are never trimmed, changed, logged or stored.
 * - Hashes and tokens are never logged.
 *
 * Note for later: BadCredentialsException should be handled in
 * GlobalExceptionHandler and mapped to HTTP 401. Without a specific
 * handler, its catch-all handler would turn this exception into a 500.
 */
// @Service marks this class as a service component, so Spring creates
// it once and can inject it into other classes.
@Service
public class AuthenticationService {

    // One message for every failure, so responses reveal nothing extra.
    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password";

    // BCrypt only uses the first 72 bytes of a password. This is counted in
    // bytes, not characters, because some characters take 2 to 4 bytes in UTF-8.
    private static final int MAX_PASSWORD_BYTES = 72;

    // final: these values are set once in the constructor and never replaced.
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    // A real BCrypt hash that belongs to no user. It is compared against when
    // the email is unknown, so the work done is the same as for a real user.
    // It is created once at startup, because hashing is slow on purpose.
    private final String dummyHash;

    // Constructor injection: Spring passes in the three dependencies.
    // With only one constructor, @Autowired is not needed.
    public AuthenticationService(UserRepository userRepository,
                                 JwtService jwtService,
                                 PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;

        // A random value, so the dummy hash cannot match any password
        // that an attacker could guess.
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Logs a user in.
     *
     * @Transactional(readOnly = true) wraps the method in a database
     * transaction that only reads. Nothing is saved here.
     *
     * @param request the email and password sent by the client
     * @return the access token, its lifetime and the safe user details
     * @throws BadCredentialsException if the credentials are missing or wrong
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        // A null request is a programming mistake, not a wrong password.
        if (request == null) {
            throw new IllegalArgumentException("Login request must not be null");
        }

        String rawEmail = request.getEmail();
        String rawPassword = request.getPassword();

        // Reject missing or blank credentials.
        // isBlank() only checks the text. It does not change the password.
        if (rawEmail == null || rawEmail.isBlank()
                || rawPassword == null || rawPassword.isBlank()) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        // Enforce BCrypt's limit. This check depends only on the password the
        // client sent, so it reveals nothing about any account.
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        // Normalize the email: remove surrounding spaces and use lower case.
        // Locale.ROOT gives the same result on every computer. Without it,
        // some languages (such as Turkish) change letters like "I" differently.
        // This assumes emails are also stored in lower case when users register.
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);

        // orElse(null) gives null when no user has this email.
        User user = userRepository.findByEmail(email).orElse(null);

        // NOTE: this assumes User has getPassword() returning the BCrypt hash.
        // Change it if your getter has another name, such as getPasswordHash().
        String storedHash = (user != null) ? user.getPassword() : null;

        // The user can only be authenticated if it exists and has a stored hash.
        boolean userUsable = user != null && storedHash != null && !storedHash.isBlank();

        // Always run exactly one BCrypt comparison. When there is no usable
        // user, compare against the dummy hash and ignore the result.
        String hashToCheck = userUsable ? storedHash : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(rawPassword, hashToCheck);

        // Unknown email, missing hash and wrong password all end the same way.
        if (!userUsable || !passwordMatches) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        // Only now, after successful authentication, is a token created.
        String accessToken = jwtService.generateToken(user);

        // UserResponse contains only id, name and email, never the password.
        return new LoginResponse(
                accessToken,
                jwtService.getExpirationSeconds(),
                UserResponse.fromEntity(user)
        );
    }
}