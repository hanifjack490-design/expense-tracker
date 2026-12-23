package expensetracker.expense_tracker.repository;

import expensetracker.expense_tracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * UserRepository: the data access layer for the User entity.
 *
 * You do NOT write the implementation for this interface. Spring Data JPA creates it
 * automatically at startup, using the method names below to build the SQL queries.
 */
@Repository   // Marks this interface as a repository bean so Spring can find and manage it
public interface UserRepository extends JpaRepository<User, Long> {
    // JpaRepository<User, Long> means:
    //  - User is the entity this repository works with (the "users" table).
    //  - Long is the type of the primary key (the "id" field).
    //
    // By extending JpaRepository, you automatically get methods such as:
    //  save(user), findById(id), findAll(), deleteById(id), count() and more.

    /**
     * Finds a user by their email address.
     *
     * Spring Data reads the method name "findByEmail" and generates this query:
     *   SELECT * FROM users WHERE email = ?
     *
     * It returns Optional<User> instead of User because no user may match.
     * Optional forces you to handle the "not found" case safely, which avoids NullPointerException.
     *
     * Example usage later in a service:
     *   Optional<User> user = userRepository.findByEmail("hanif@example.com");
     */
    Optional<User> findByEmail(String email);

    /**
     * Checks whether a user with the given email already exists.
     *
     * Spring Data reads the method name "existsByEmail" and generates a query similar to:
     *   SELECT COUNT(*) > 0 FROM users WHERE email = ?
     *
     * It returns true or false. This is handy during registration, where you want to block
     * duplicate emails before trying to save a new user.
     *
     * Example usage later in a service:
     *   if (userRepository.existsByEmail(email)) { ... }
     */
    boolean existsByEmail(String email);
}

