package expensetracker.expense_tracker.service;

import java.nio.charset.StandardCharsets;

import java.sql.SQLException;

import java.util.Locale;

import java.util.NoSuchElementException;

import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import expensetracker.expense_tracker.entity.User;

import expensetracker.expense_tracker.exception.BusinessConflictException;

import expensetracker.expense_tracker.repository.UserRepository;

/**

 * Business logic for user accounts: registration, lookup, profile update and

 * password change.

 *

 * IMPORTANT - AUTHORIZATION:

 * This class only contains business rules. It does NOT check WHO is calling it.

 * For example, changePassword(5L, ...) will happily change user 5's password no

 * matter who asked. Before any of these methods are exposed through a

 * controller, the security layer (Spring Security + JWT, added later) must

 * make sure the logged-in user is only allowed to read or change their own

 * account (or is an admin). Never trust an id sent by the client without

 * that check.

 *

 * IMPORTANT - PASSWORD HASHES:

 * The methods below return the User entity, which contains the password hash.

 * That is fine inside the service layer, but controllers must NEVER return

 * the User entity directly. Map it to a response DTO (id, name, email only)

 * later. Do not "clear" the password on the returned entity, because a

 * managed entity that is modified inside a transaction can be saved to the

 * database automatically (dirty checking) and you would wipe the stored hash.

 *

 * Raw passwords are never trimmed, logged, or stored. This class has no

 * logging on purpose, and no exception message ever contains a password.

 */

@Service

public class UserService {

    // Limits that mirror the database column sizes and password rules.

    private static final int MAX_NAME_LENGTH = 100;

    private static final int MAX_EMAIL_LENGTH = 255;

    private static final int MIN_PASSWORD_LENGTH = 8;

    // BCrypt only uses the first 72 BYTES of a password. A longer password

    // would be silently cut (or rejected), so we reject it up front.

    // Note: bytes, not characters. Some characters (for example emoji or

    // accented letters) use more than 1 byte in UTF-8.

    private static final int MAX_PASSWORD_BYTES = 72;

    // A deliberately simple email shape check: something@something.something

    // with no spaces. It is not a full RFC check. Bean Validation (@Email)

    // can be added at the controller/DTO layer later.

    private static final Pattern EMAIL_PATTERN =

            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    // "private final" means these are set once in the constructor and can

    // never be reassigned, which makes the class safer and easier to test.

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    // Constructor injection: Spring sees the constructor, finds the

    // UserRepository and PasswordEncoder beans (the latter from

    // PasswordEncoderConfig) and passes them in. With a single constructor,

    // @Autowired is not needed.

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;

        this.passwordEncoder = passwordEncoder;

    }

    /**

     * Registers a new user.

     *

     * @throws IllegalArgumentException if name, email or password is invalid

     * @throws BusinessConflictException    if the email is already registered

     */

    @Transactional

    public User registerUser(String name, String email, String password) {

        String cleanName = validateAndCleanName(name);

        String normalizedEmail = validateAndNormalizeEmail(email);

        validatePassword(password);

        // Friendly early check. It gives a clear message in the normal case,

        // but two requests can pass this check at the same moment, so it is

        // NOT enough on its own (see the catch block below).

        if (userRepository.existsByEmail(normalizedEmail)) {

            throw new BusinessConflictException("Email is already registered");

        }

        User user = new User();

        user.setName(cleanName);

        user.setEmail(normalizedEmail);

        // Hash BEFORE saving. Only the hash ever reaches the database.

        user.setPassword(passwordEncoder.encode(password));

        return saveAndTranslateDuplicateEmail(user);

    }

    /**

     * Finds a user by id.

     *

     * @throws IllegalArgumentException if id is null

     * @throws NoSuchElementException   if no user has that id

     */

    @Transactional(readOnly = true)

    public User getUserById(Long id) {

        return findUserOrThrow(id);

    }

    /**

     * Finds a user by email (the email is normalized first, so

     * "  Alice@Example.COM " finds "alice@example.com").

     *

     * @throws IllegalArgumentException if the email is invalid

     * @throws NoSuchElementException   if no user has that email

     */

    @Transactional(readOnly = true)

    public User getUserByEmail(String email) {

        String normalizedEmail = validateAndNormalizeEmail(email);

        return userRepository.findByEmail(normalizedEmail)

                .orElseThrow(() -> new NoSuchElementException("User not found"));

    }

    /**

     * Updates a user's name and email. The password is not touched here;

     * use changePassword for that.

     *

     * @throws IllegalArgumentException if id, name or email is invalid

     * @throws NoSuchElementException   if the user does not exist

     * @throws BusinessConflictException    if the new email belongs to another user

     */

    @Transactional

    public User updateUser(Long id, String name, String email) {

        User user = findUserOrThrow(id);

        String cleanName = validateAndCleanName(name);

        String normalizedEmail = validateAndNormalizeEmail(email);

        // Only check for duplicates when the email actually changes,

        // otherwise a user would "conflict" with their own current email.

        if (!normalizedEmail.equals(user.getEmail())

                && userRepository.existsByEmail(normalizedEmail)) {

            throw new BusinessConflictException("Email is already registered");

        }

        user.setName(cleanName);

        user.setEmail(normalizedEmail);

        return saveAndTranslateDuplicateEmail(user);

    }

    /**

     * Changes a user's password after verifying the current one.

     *

     * @throws IllegalArgumentException if the current password is wrong, or

     *                                  the new password is invalid or the

     *                                  same as the current one

     * @throws NoSuchElementException   if the user does not exist

     */

    @Transactional

    public void changePassword(Long id, String oldPassword, String newPassword) {

        User user = findUserOrThrow(id);

        if (oldPassword == null || oldPassword.isBlank()) {

            throw new IllegalArgumentException("Current password is required");

        }

        if (oldPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {

            throw new IllegalArgumentException("Current password is invalid");

        }

        validatePassword(newPassword);

        // matches(raw, hash) hashes the raw password with the salt stored

        // inside the hash and compares the results. You cannot compare

        // passwords with equals(), because BCrypt hashes are different

        // every time.

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {

            throw new IllegalArgumentException("Current password is incorrect");

        }

        if (passwordEncoder.matches(newPassword, user.getPassword())) {

            throw new IllegalArgumentException(

                    "New password must be different from the current password");

        }

        user.setPassword(passwordEncoder.encode(newPassword));

        // No save() call is needed: the user is a managed entity inside this

        // transaction, so Hibernate writes the change when it commits.

        // This is called "dirty checking".

    }

    // ------------------------------------------------------------------

    // Private helper methods

    // ------------------------------------------------------------------

    private User findUserOrThrow(Long id) {

        if (id == null) {

            throw new IllegalArgumentException("User id is required");

        }

        return userRepository.findById(id)

                .orElseThrow(() -> new NoSuchElementException("User not found"));

    }

    /**

     * Saves and flushes immediately so a UNIQUE constraint violation on the

     * email column happens here, inside this method, instead of later at

     * commit time. The database constraint is the FINAL protection against

     * duplicate emails; the existsByEmail check above is only a convenience.

     */

    private User saveAndTranslateDuplicateEmail(User user) {

        try {

            return userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException ex) {

            // Two requests can pass the email check before either one saves.

            // Only translate duplicate keys. Other database problems must propagate.

            if (isMySqlDuplicateKey(ex)) {

                throw new BusinessConflictException("The request conflicts with existing data.", ex);

            }

            throw ex;

        }

    }

    // MySQL 1062 means duplicate key. Do not parse or expose SQL error text.

    private boolean isMySqlDuplicateKey(Throwable cause) {

        while (cause != null) {

            if (cause instanceof SQLException sql && sql.getErrorCode() == 1062) {

                return true;

            }

            cause = cause.getCause();

        }

        return false;

    }

    private String validateAndCleanName(String name) {

        if (name == null || name.isBlank()) {

            throw new IllegalArgumentException("Name is required");

        }

        String cleanName = name.trim();

        if (cleanName.length() > MAX_NAME_LENGTH) {

            throw new IllegalArgumentException(

                    "Name must be at most " + MAX_NAME_LENGTH + " characters");

        }

        return cleanName;

    }

    private String validateAndNormalizeEmail(String email) {

        if (email == null || email.isBlank()) {

            throw new IllegalArgumentException("Email is required");

        }

        // Locale.ROOT makes lower-casing behave the same on every computer.

        // Without it, some locales (for example Turkish) change letters like

        // "I" in unexpected ways.

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (normalizedEmail.length() > MAX_EMAIL_LENGTH) {

            throw new IllegalArgumentException(

                    "Email must be at most " + MAX_EMAIL_LENGTH + " characters");

        }

        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {

            throw new IllegalArgumentException("Email format is invalid");

        }

        return normalizedEmail;

    }

    /**

     * Checks the password rules. The password is NEVER trimmed, because

     * spaces are valid password characters and trimming would change what

     * the user typed. The password value is also never put in an error

     * message.

     */

    private void validatePassword(String password) {

        if (password == null || password.isBlank()) {

            throw new IllegalArgumentException("Password is required");

        }

        if (password.length() < MIN_PASSWORD_LENGTH) {

            throw new IllegalArgumentException(

                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters");

        }

        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {

            throw new IllegalArgumentException(

                    "Password must be at most " + MAX_PASSWORD_BYTES + " bytes in UTF-8");

        }

    }

}

