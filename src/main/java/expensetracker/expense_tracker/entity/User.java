package expensetracker.expense_tracker.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * User entity: maps to the "users" table in the "expense_tracker" MySQL database.
 *
 * Each field below is one column in the table.
 */
@Entity                  // Tells JPA/Hibernate: "this class is a database table"
@Table(name = "users")   // The name of the table in MySQL
public class User {

    // Primary key. IDENTITY means MySQL assigns the id automatically (AUTO_INCREMENT).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // VARCHAR(100) NOT NULL
    @Column(name = "name", length = 100, nullable = false)
    private String name;

    // VARCHAR(255) NOT NULL UNIQUE - no two users can share the same email
    @Column(name = "email", length = 255, nullable = false, unique = true)
    private String email;

    // VARCHAR(255) NOT NULL - store a HASHED password here, never the plain text
    @Column(name = "password", length = 255, nullable = false)
    private String password;

    // JPA requires a no-argument constructor so it can create User objects when reading from the database.
    public User() {
    }

    // Convenience constructor so we can create a User in one line.
    // The id is not passed in because the database generates it.
    public User(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }

    // ---------- Getters and Setters ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    /*
     * WRITE_ONLY means:
     *  - When Spring converts a User to JSON (for an API response), the password is left out.
     *  - When Spring converts JSON to a User (for example, a signup request), the password is accepted.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public String getPassword() {
        return password;
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public void setPassword(String password) {
        this.password = password;
    }

    // Helpful for debugging. The password is intentionally NOT printed.
    @Override
    public String toString() {
        return "User{id=" + id + ", name='" + name + "', email='" + email + "'}";
    }
}
